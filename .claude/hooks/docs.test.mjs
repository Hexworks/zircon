import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { test } from "node:test";

const HOOK = path.join(import.meta.dirname, "docs.mjs");

function project() {
    const root = fs.mkdtempSync(path.join(os.tmpdir(), "docs-hook-"));
    const files = {
        "docs/readme.md": "---\ncovers-ignore: \"**/src/test/**\"\n---\n# Docs\n",
        "docs/ops.md": "---\ncovers: \"src/main/**\"\n---\n# Ops\n\nline\nline\nline\n",
        "src/main/Ops.kt": "class Ops\n",
        "src/test/OpsTest.kt": "class OpsTest\n",
        "Makefile": "all:\n",
    };
    for (const [name, text] of Object.entries(files)) {
        fs.mkdirSync(path.dirname(path.join(root, name)), { recursive: true });
        fs.writeFileSync(path.join(root, name), text);
    }
    execFileSync("git", ["init", "-q"], { cwd: root });
    const tmp = fs.mkdtempSync(path.join(os.tmpdir(), "docs-hook-state-"));
    let calls = 0;
    const hook = (input, env = {}) => {
        const out = execFileSync("node", [HOOK], {
            input: JSON.stringify({ session_id: "s", tool_use_id: `t${++calls}`, ...input }),
            env: { ...process.env, CLAUDE_PROJECT_DIR: root, TMPDIR: tmp, DOCS_CHECK: "", ...env },
            encoding: "utf8",
        });
        return out ? JSON.parse(out) : null;
    };
    return {
        root,
        edit: (file) => hook({ hook_event_name: "PostToolUse", tool_name: "Edit", tool_input: { file_path: path.join(root, file) } }),
        read: (file, extra = {}) =>
            hook({ hook_event_name: "PostToolUse", tool_name: "Read", tool_input: { file_path: path.join(root, file), ...extra } }),
        bash: (effect) => {
            const id = `bash${++calls}`;
            hook({ hook_event_name: "PreToolUse", tool_name: "Bash", tool_use_id: id, tool_input: { command: "x" } });
            effect();
            hook({ hook_event_name: "PostToolUse", tool_name: "Bash", tool_use_id: id, tool_input: { command: "x" } });
        },
        compact: () => hook({ hook_event_name: "SessionStart", source: "compact" }),
        stop: (env) => hook({ hook_event_name: "Stop", stop_hook_active: false }, env),
    };
}

test("a turn that changed covered code is blocked until the covering doc is read in full", () => {
    const p = project();

    p.edit("src/main/Ops.kt");
    const blocked = p.stop();
    p.read("docs/ops.md");

    assert.equal(blocked.decision, "block");
    assert.match(blocked.reason, /- docs\/ops\.md \(covers src\/main\/Ops\.kt\)/);
    assert.equal(p.stop(), null);
});

test("a partial read does not count", () => {
    const p = project();

    p.edit("src/main/Ops.kt");
    p.read("docs/ops.md", { offset: 1, limit: 3 });

    assert.equal(p.stop().decision, "block");
});

test("editing the covering doc counts as checking it", () => {
    const p = project();

    p.edit("src/main/Ops.kt");
    p.edit("docs/ops.md");

    assert.equal(p.stop(), null);
});

test("a read from before the change does not count", () => {
    const p = project();

    p.read("docs/ops.md");
    p.edit("src/main/Ops.kt");

    assert.equal(p.stop().decision, "block");
});

test("a file changed by a shell command is tracked like an edit", () => {
    const p = project();

    p.bash(() => fs.appendFileSync(path.join(p.root, "src/main/Ops.kt"), "// more\n"));

    assert.match(p.stop().reason, /docs\/ops\.md/);
});

test("a file the agent did not touch does not block", () => {
    const p = project();

    fs.appendFileSync(path.join(p.root, "src/main/Ops.kt"), "// the user's edit\n");

    assert.equal(p.stop(), null);
});

test("a changed file no doc covers blocks; an ignored one does not", () => {
    const p = project();

    p.edit("Makefile");
    p.edit("src/test/OpsTest.kt");
    const reason = p.stop().reason;

    assert.match(reason, /No doc covers these[^\n]*\n- Makefile/);
    assert.doesNotMatch(reason, /OpsTest/);
});

test("a deleted file needs no doc to cover it, but its covering doc is still read again", () => {
    const p = project();

    p.bash(() => {
        fs.rmSync(path.join(p.root, "Makefile"));
        fs.rmSync(path.join(p.root, "src/main/Ops.kt"));
    });
    const reason = p.stop().reason;

    assert.doesNotMatch(reason, /No doc covers these/);
    assert.match(reason, /- docs\/ops\.md \(covers src\/main\/Ops\.kt\)/);
});

test("compaction forgets reads", () => {
    const p = project();

    p.edit("src/main/Ops.kt");
    p.read("docs/ops.md");
    p.compact();

    assert.equal(p.stop().decision, "block");
});

test("a broken link blocks the turn", () => {
    const p = project();

    fs.appendFileSync(path.join(p.root, "docs/ops.md"), "[gone](./gone.md)\n");

    assert.match(p.stop().reason, /docs\/ops\.md:\d+ \.\/gone\.md \(no such file\)/);
});

test("only the user can skip: DOCS_CHECK=off, or a skip file used once", () => {
    const p = project();
    p.edit("src/main/Ops.kt");
    fs.mkdirSync(path.join(p.root, "build"));
    fs.writeFileSync(path.join(p.root, "build/docs-check-skip"), "");

    assert.equal(p.stop({ DOCS_CHECK: "off" }), null);
    assert.equal(p.stop(), null);
    assert.equal(fs.existsSync(path.join(p.root, "build/docs-check-skip")), false);
    assert.equal(p.stop().decision, "block");
});
