#!/usr/bin/env node
// Guidelines hook for Claude Code.
//
// PreToolUse: before an agent edits a file or runs a shell command, tell it
// which guidelines apply. Guidelines declare their own triggers in frontmatter:
//
//   paths:    globs matched against the repo-relative path of an edited file
//   commands: prefixes of a simple command within a Bash command line
//
// Values are comma-separated (`paths: **/*.kt, !**/build/**`) or a YAML block
// list. Globs support `*`, `**`, `?` and `{a,b}`; a glob without `/` matches
// the file name at any depth; a leading `!` excludes. Each guideline is
// announced once per session.
//
// SessionStart (compact): forget what was announced, since the reminder may
// have been summarized away.
//
// Config: GUIDELINES_DIR (default `docs/guidelines`), relative to the project.
// The hook never blocks a tool call; on any error it stays silent.

import fs from "node:fs";
import os from "node:os";
import path from "node:path";

const INDEX_FILES = new Set(["readme.md"]);
const FILE_PATH_KEYS = ["file_path", "notebook_path"];

function main() {
    const input = JSON.parse(fs.readFileSync(0, "utf8"));
    const projectDir = process.env.CLAUDE_PROJECT_DIR || input.cwd || process.cwd();
    const stateFile = path.join(os.tmpdir(), "claude-guidelines", `${sanitize(input.session_id)}.json`);

    if (input.hook_event_name === "SessionStart") {
        fs.rmSync(stateFile, { force: true });
        return;
    }

    const target = describeTarget(input.tool_input ?? {}, projectDir);
    if (!target) return;

    const guidelinesDir = path.resolve(projectDir, process.env.GUIDELINES_DIR || "docs/guidelines");
    const announced = new Set(readJson(stateFile, []));
    const matching = loadGuidelines(guidelinesDir)
        .filter((g) => target.matches(g))
        .filter((g) => !announced.has(g.file));
    if (matching.length === 0) return;

    for (const g of matching) announced.add(g.file);
    fs.mkdirSync(path.dirname(stateFile), { recursive: true });
    fs.writeFileSync(stateFile, JSON.stringify([...announced]));

    const lines = matching.map((g) => `- ${path.relative(projectDir, g.file)} (${g.title})`);
    const message = [
        `Guidelines apply to ${target.label}. Read them before making the change and follow them:`,
        ...lines,
        "Use the `guidelines` skill for how to apply them, including their `related` files.",
    ].join("\n");

    process.stdout.write(JSON.stringify({
        hookSpecificOutput: { hookEventName: "PreToolUse", additionalContext: message },
    }));
}

function describeTarget(toolInput, projectDir) {
    const filePath = FILE_PATH_KEYS.map((k) => toolInput[k]).find(Boolean);
    if (filePath) {
        const relative = path.relative(projectDir, path.resolve(projectDir, filePath)).split(path.sep).join("/");
        if (relative.startsWith("../")) return null;
        return { label: `\`${relative}\``, matches: (g) => matchesPaths(g.paths, relative) };
    }
    if (typeof toolInput.command === "string") {
        const segments = commandSegments(toolInput.command);
        return {
            label: "this command",
            matches: (g) => g.commands.some((c) => segments.some((s) => s === c || s.startsWith(`${c} `))),
        };
    }
    return null;
}

// Splits a shell command into simple commands and drops env assignments and
// wrapper programs, so `FOO=1 sudo git commit -m x && ls` yields `git commit -m x`
// and `ls`. Text inside heredocs or quotes may produce extra segments; they
// only match when they also start with a trigger.
function commandSegments(command) {
    return command
        .split(/&&|\|\||[;|\n(){}]/)
        .map((s) => s.trim().replace(/^(?:\w+=\S*\s+|(?:sudo|rtk|time|nohup|exec|command|env)\s+)*/, ""))
        .filter(Boolean);
}

function loadGuidelines(dir) {
    if (!fs.existsSync(dir)) return [];
    return fs.readdirSync(dir)
        .filter((name) => name.endsWith(".md") && !INDEX_FILES.has(name.toLowerCase()))
        .map((name) => {
            const file = path.join(dir, name);
            const text = fs.readFileSync(file, "utf8");
            const meta = parseFrontmatter(text);
            return {
                file,
                title: stripFrontmatter(text).match(/^#\s+(.+)$/m)?.[1].trim() ?? name,
                paths: meta.paths ?? [],
                commands: meta.commands ?? [],
            };
        })
        .filter((g) => g.paths.length > 0 || g.commands.length > 0);
}

const FRONTMATTER = /^---\r?\n([\s\S]*?)\r?\n---/;

function stripFrontmatter(text) {
    return text.replace(FRONTMATTER, "");
}

// Reads the leading `---` block: `key: a, b` lines and YAML block lists.
function parseFrontmatter(text) {
    const block = text.match(FRONTMATTER)?.[1];
    if (!block) return {};
    const meta = {};
    let listKey = null;
    for (const line of block.split(/\r?\n/)) {
        if (/^\s*(#|$)/.test(line)) continue;
        const item = line.match(/^\s+-\s+(.*)$/);
        if (item && listKey) {
            meta[listKey].push(unquote(item[1]));
            continue;
        }
        const entry = line.match(/^([\w-]+):\s*(.*)$/);
        if (!entry) continue;
        const [, key, value] = entry;
        meta[key] = value ? splitTopLevel(unquote(value)).map(unquote).filter(Boolean) : [];
        listKey = value ? null : key;
    }
    return meta;
}

// Splits on commas that are not inside `{...}`, so `*.{kt,kts}` stays whole.
function splitTopLevel(value) {
    const parts = [];
    let depth = 0;
    let current = "";
    for (const ch of value) {
        if (ch === "{") depth++;
        if (ch === "}") depth--;
        if (ch === "," && depth === 0) {
            parts.push(current.trim());
            current = "";
        } else {
            current += ch;
        }
    }
    parts.push(current.trim());
    return parts;
}

function matchesPaths(patterns, file) {
    const includes = patterns.filter((p) => !p.startsWith("!"));
    const excludes = patterns.filter((p) => p.startsWith("!")).map((p) => p.slice(1));
    return includes.some((p) => globToRegExp(p).test(file)) && !excludes.some((p) => globToRegExp(p).test(file));
}

function globToRegExp(glob) {
    const anchored = glob.includes("/") ? glob.replace(/^\.?\//, "") : `**/${glob}`;
    return new RegExp(`^${globBody(anchored)}$`);
}

function globBody(glob) {
    let out = "";
    for (let i = 0; i < glob.length; i++) {
        const ch = glob[i];
        if (glob.startsWith("**/", i)) {
            out += "(?:.*/)?";
            i += 2;
        } else if (glob.startsWith("**", i)) {
            out += ".*";
            i += 1;
        } else if (ch === "*") {
            out += "[^/]*";
        } else if (ch === "?") {
            out += "[^/]";
        } else if (ch === "{") {
            const end = glob.indexOf("}", i);
            if (end === -1) {
                out += "\\{";
                continue;
            }
            out += `(?:${splitTopLevel(glob.slice(i + 1, end)).map(globBody).join("|")})`;
            i = end;
        } else {
            out += ch.replace(/[.+^${}()|[\]\\]/g, "\\$&");
        }
    }
    return out;
}

function unquote(value) {
    return value.trim().replace(/^(["'])(.*)\1$/, "$2");
}

function sanitize(id) {
    return String(id ?? "default").replace(/[^\w-]/g, "_");
}

function readJson(file, fallback) {
    try {
        return JSON.parse(fs.readFileSync(file, "utf8"));
    } catch {
        return fallback;
    }
}

try {
    main();
} catch {
    // A broken guideline or unexpected input must never block the agent.
}
