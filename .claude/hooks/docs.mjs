#!/usr/bin/env node
// Docs hook for Claude Code: a turn that changed code can't end until the docs
// covering that code were read again and every link resolves. The rules, the
// `covers` frontmatter and the checks themselves are in docs/readme.md and
// scripts/docs-check.mjs.
//
// PreToolUse (Bash): snapshot file modification times.
// PostToolUse: Bash records files whose mtime moved; Edit/Write/MultiEdit/
//   NotebookEdit record the edited file (an edited doc also counts as read);
//   Read records a doc read in full.
// SessionStart (compact): forget reads, since the text may be summarized away.
// Stop: block with what's left to do.
//
// State is an append-only log per session in the temp dir, so parallel tool
// calls never overwrite each other. Only the user can skip a blocked turn:
// DOCS_CHECK=off, or a `build/docs-check-skip` file (deleted after one use).
// On any error the hook stays silent rather than trap the agent.

import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import {
    brokenLinks,
    coveringDocs,
    gitFiles,
    INDEX,
    isDoc,
    isIgnored,
    loadProject,
    uncoveredFiles,
} from "../../scripts/docs-check.mjs";

const EDIT_TOOLS = new Set(["Edit", "Write", "MultiEdit", "NotebookEdit"]);
const SKIP_FILE = "build/docs-check-skip";

function main() {
    const input = JSON.parse(fs.readFileSync(0, "utf8"));
    const root = process.env.CLAUDE_PROJECT_DIR || input.cwd || process.cwd();
    const state = new SessionState(input.session_id);

    switch (input.hook_event_name) {
        case "SessionStart":
            if (input.source === "compact") state.append({ kind: "forget-reads" });
            return;
        case "PreToolUse":
            if (input.tool_name === "Bash") state.saveSnapshot(input.tool_use_id, modificationTimes(root));
            return;
        case "PostToolUse":
            recordToolUse(input, root, state);
            return;
        case "Stop":
            stop(root, state);
    }
}

function recordToolUse(input, root, state) {
    const tool = input.tool_name;
    if (tool === "Bash") {
        const before = state.takeSnapshot(input.tool_use_id);
        if (before) for (const file of movedFiles(before, modificationTimes(root))) state.append({ kind: "change", file });
        return;
    }
    const file = relativePath(root, input.tool_input?.file_path ?? input.tool_input?.notebook_path);
    if (!file) return;
    if (EDIT_TOOLS.has(tool)) {
        state.append({ kind: "change", file });
        if (isDoc(file)) state.append({ kind: "read", file });
    } else if (tool === "Read" && isDoc(file) && readInFull(root, file, input.tool_input)) {
        state.append({ kind: "read", file });
    }
}

function stop(root, state) {
    if (process.env.DOCS_CHECK === "off") return;
    const skip = path.join(root, SKIP_FILE);
    if (fs.existsSync(skip)) {
        fs.rmSync(skip);
        return;
    }

    const { changes, reads } = state.load();
    const project = loadProject(root);
    const changed = [...changes.keys()].filter((f) => !isDoc(f) && !isIgnored(project, f));

    const unread = new Map();
    for (const file of changed) {
        for (const doc of coveringDocs(project, file)) {
            if ((reads.get(doc) ?? 0) >= changes.get(file)) continue;
            if (!unread.has(doc)) unread.set(doc, []);
            unread.get(doc).push(file);
        }
    }
    // A deleted file still sends its covering docs to be read again, but there is nothing left to cover.
    const uncovered = uncoveredFiles(
        project,
        changed.filter((f) => fs.existsSync(path.join(root, f))),
    );
    const broken = brokenLinks(root, project.docs.map((d) => d.path));
    if (unread.size === 0 && uncovered.length === 0 && broken.length === 0) return;

    const lines = ["Docs check: the docs aren't verified against this session's changes yet."];
    if (unread.size > 0) {
        lines.push("Read each of these in full (Read tool, no offset/limit) and fix whatever no longer matches the code, links included:");
        for (const [doc, files] of unread) lines.push(`- ${doc} (covers ${files.join(", ")})`);
    }
    if (uncovered.length > 0) {
        lines.push(`No doc covers these; add them to the right doc's \`covers\`, or to \`covers-ignore\` in ${INDEX} if no doc should describe them:`);
        for (const file of uncovered) lines.push(`- ${file}`);
    }
    if (broken.length > 0) {
        lines.push("Fix these broken links:");
        for (const b of broken) lines.push(`- ${b.file}:${b.line} ${b.target} (${b.reason})`);
    }
    lines.push(`Never create ${SKIP_FILE} or set DOCS_CHECK yourself; only the user may skip this check.`);
    process.stdout.write(JSON.stringify({ decision: "block", reason: lines.join("\n") }));
}

function readInFull(root, file, toolInput) {
    if ((toolInput.offset ?? 1) > 1) return false;
    if (toolInput.limit === undefined) return true;
    const lineCount = fs.readFileSync(path.join(root, file), "utf8").split("\n").length;
    return toolInput.limit >= lineCount;
}

function modificationTimes(root) {
    const times = {};
    for (const file of gitFiles(root)) {
        try {
            times[file] = fs.statSync(path.join(root, file)).mtimeMs;
        } catch {
            // Deleted between listing and stat: counts as missing.
        }
    }
    return times;
}

// Files created, modified or deleted between the two snapshots.
function movedFiles(before, after) {
    const moved = Object.keys(after).filter((f) => before[f] !== after[f]);
    const deleted = Object.keys(before).filter((f) => !(f in after));
    return [...moved, ...deleted];
}

function relativePath(root, file) {
    if (!file) return null;
    const relative = path.relative(root, path.resolve(root, file)).split(path.sep).join("/");
    return relative.startsWith("../") ? null : relative;
}

class SessionState {
    constructor(sessionId) {
        this.dir = path.join(os.tmpdir(), "claude-docs");
        this.id = String(sessionId ?? "default").replace(/[^\w-]/g, "_");
        this.log = path.join(this.dir, `${this.id}.jsonl`);
    }

    append(entry) {
        fs.mkdirSync(this.dir, { recursive: true });
        fs.appendFileSync(this.log, `${JSON.stringify({ ...entry, at: Date.now() })}\n`);
    }

    // Last change time per file and last read time per doc, reads before a compaction dropped.
    load() {
        const changes = new Map();
        const reads = new Map();
        let text = "";
        try {
            text = fs.readFileSync(this.log, "utf8");
        } catch {
            // Nothing recorded yet.
        }
        for (const line of text.split("\n").filter(Boolean)) {
            const entry = JSON.parse(line);
            if (entry.kind === "change") changes.set(entry.file, entry.at);
            if (entry.kind === "read") reads.set(entry.file, entry.at);
            if (entry.kind === "forget-reads") reads.clear();
        }
        return { changes, reads };
    }

    saveSnapshot(toolUseId, times) {
        fs.mkdirSync(this.dir, { recursive: true });
        fs.writeFileSync(this.snapshotFile(toolUseId), JSON.stringify(times));
    }

    takeSnapshot(toolUseId) {
        const file = this.snapshotFile(toolUseId);
        try {
            return JSON.parse(fs.readFileSync(file, "utf8"));
        } catch {
            return null;
        } finally {
            fs.rmSync(file, { force: true });
        }
    }

    snapshotFile(toolUseId) {
        return path.join(this.dir, `${this.id}-${String(toolUseId).replace(/[^\w-]/g, "_")}.json`);
    }
}

try {
    main();
} catch {
    // A broken doc or unexpected input must never trap the agent.
}
