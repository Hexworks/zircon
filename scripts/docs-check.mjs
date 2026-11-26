#!/usr/bin/env node
// Docs check: keeps the documentation linked to the code it describes.
//
// A doc declares the files it describes in frontmatter, with the same glob
// syntax as the guidelines' `paths`:
//
//   covers: "zircon.terminal/src/*Main/**, Makefile"
//
// `covers-ignore` in docs/readme.md lists files no doc has to cover (tests,
// generated or vendored files); they are left out of every check, markdown
// included. Any other non-markdown file must be covered by at least one doc.
//
// Run as a script it checks the whole repo and prints only problems:
//   - every relative link points to an existing file, and every `#anchor` to
//     a heading of the markdown file it targets (GitHub slugs)
//   - every tracked file is covered by a doc or ignored
// Exit code 1 when anything is wrong. The Claude Code hook
// `.claude/hooks/docs.mjs` uses the same functions.

import { execFileSync } from "node:child_process";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

export const INDEX = "docs/readme.md";

/**
 * Tracked and untracked-but-not-ignored files that exist, repo-relative, minus `covers-ignore`; the
 * docs among them with their `covers`.
 */
export function loadProject(root) {
    const ignore = parseFrontmatter(readOrEmpty(path.join(root, INDEX)))["covers-ignore"] ?? [];
    const files = gitFiles(root).filter((f) => !matchesGlobs(ignore, f));
    const docs = files.filter(isDoc).map((f) => ({
        path: f,
        covers: parseFrontmatter(fs.readFileSync(path.join(root, f), "utf8")).covers ?? [],
    }));
    return { root, ignore, files, docs };
}

export function isDoc(file) {
    return file.endsWith(".md");
}

export function isIgnored(project, file) {
    return matchesGlobs(project.ignore, file);
}

/**
 * The docs whose `covers` match [file].
 */
export function coveringDocs(project, file) {
    return project.docs.filter((d) => matchesGlobs(d.covers, file)).map((d) => d.path);
}

/**
 * The non-markdown, non-ignored [files] no doc covers.
 */
export function uncoveredFiles(project, files) {
    return files.filter((f) => !isDoc(f) && !isIgnored(project, f) && coveringDocs(project, f).length === 0);
}

/**
 * Relative links in the markdown [files] whose target file or heading doesn't exist.
 */
export function brokenLinks(root, files) {
    const slugCache = new Map();
    const slugsOf = (file) => {
        if (!slugCache.has(file)) slugCache.set(file, headingSlugs(fs.readFileSync(file, "utf8")));
        return slugCache.get(file);
    };
    const broken = [];
    for (const file of files) {
        const source = path.join(root, file);
        for (const { line, target } of findLinks(fs.readFileSync(source, "utf8"))) {
            const reason = linkProblem(source, target, slugsOf);
            if (reason) broken.push({ file, line, target, reason });
        }
    }
    return broken;
}

function linkProblem(source, target, slugsOf) {
    if (/^[a-z][a-z0-9+.-]*:/i.test(target) || target.startsWith("/")) return null;
    const hash = target.indexOf("#");
    const filePart = decodeURI(hash === -1 ? target : target.slice(0, hash));
    const anchor = hash === -1 ? null : decodeURIComponent(target.slice(hash + 1));
    const resolved = filePart ? path.resolve(path.dirname(source), filePart) : source;
    if (!fs.existsSync(resolved)) return "no such file";
    if (anchor === null || !resolved.endsWith(".md")) return null;
    return slugsOf(resolved).has(anchor.toLowerCase()) ? null : "no such heading";
}

/**
 * Link targets (inline links and images) outside code, with their 1-based line.
 */
export function findLinks(markdown) {
    const links = [];
    proseLines(markdown).forEach(({ number, text }) => {
        const prose = text.replace(/(`+)[\s\S]*?\1/g, "");
        for (const m of prose.matchAll(/\]\(\s*(<[^>]*>|[^)\s]+)(?:\s+(?:"[^"]*"|'[^']*'))?\s*\)/g)) {
            links.push({ line: number, target: m[1].replace(/^<(.*)>$/, "$1") });
        }
    });
    return links;
}

/**
 * The anchors GitHub generates for the headings of [markdown].
 */
export function headingSlugs(markdown) {
    const seen = new Map();
    const slugs = new Set();
    const lines = proseLines(markdown);
    lines.forEach(({ text }, i) => {
        const atx = text.match(/^ {0,3}#{1,6}\s+(.*?)\s*#*\s*$/);
        const next = lines[i + 1];
        const setext = next && next.number === lines[i].number + 1 && /^ {0,3}(=+|-+)\s*$/.test(next.text) && isParagraph(text);
        const heading = atx ? atx[1] : setext ? text.trim() : null;
        if (heading === null) return;
        const base = slug(heading);
        const count = seen.get(base) ?? 0;
        seen.set(base, count + 1);
        slugs.add(count === 0 ? base : `${base}-${count}`);
    });
    for (const m of markdown.matchAll(/<a\s+(?:id|name)="([^"]+)"/g)) slugs.add(m[1].toLowerCase());
    return slugs;
}

function isParagraph(text) {
    return text.trim() !== "" && !/^\s*([-*+>|#]|\d+\.)/.test(text);
}

function slug(heading) {
    const text = heading
        .replace(/!?\[([^\]]*)\]\([^)]*\)/g, "$1")
        .replace(/<[^>]+>/g, "")
        .replace(/[`*]/g, "")
        .replace(/(^|\W)_+|_+(?=\W|$)/g, "$1");
    return text
        .toLowerCase()
        .replace(/[^\p{L}\p{M}\p{N}\p{Pc} -]/gu, "")
        .replace(/ /g, "-");
}

// Lines outside frontmatter and fenced code blocks, with their 1-based numbers.
function proseLines(markdown) {
    const all = markdown.split(/\r?\n/);
    const out = [];
    let fence = null;
    let start = 0;
    if (all[0] === "---") {
        const end = all.indexOf("---", 1);
        if (end !== -1) start = end + 1;
    }
    for (let i = start; i < all.length; i++) {
        const text = all[i];
        const marker = text.match(/^ {0,3}(`{3,}|~{3,})/)?.[1];
        if (fence) {
            if (marker && marker[0] === fence[0] && marker.length >= fence.length) fence = null;
            continue;
        }
        if (marker) {
            fence = marker;
            continue;
        }
        out.push({ number: i + 1, text });
    }
    return out;
}

const FRONTMATTER = /^---\r?\n([\s\S]*?)\r?\n---\r?\n?/;

export function stripFrontmatter(text) {
    return text.replace(FRONTMATTER, "");
}

/**
 * Reads the leading `---` block: `key: a, b` lines and YAML block lists.
 */
export function parseFrontmatter(text) {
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

/**
 * True when [file] matches an include glob and no `!` exclude glob.
 */
export function matchesGlobs(patterns, file) {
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

function unquote(value) {
    return value.trim().replace(/^(["'])(.*)\1$/, "$2");
}

/**
 * Repo-relative paths of tracked and untracked-but-not-ignored files that exist.
 */
export function gitFiles(root) {
    const out = execFileSync("git", ["ls-files", "-z", "--cached", "--others", "--exclude-standard"], {
        cwd: root,
        encoding: "utf8",
        maxBuffer: 64 * 1024 * 1024,
    });
    return [...new Set(out.split("\0").filter(Boolean))].filter((f) => fs.existsSync(path.join(root, f))).sort();
}

function readOrEmpty(file) {
    try {
        return fs.readFileSync(file, "utf8");
    } catch {
        return "";
    }
}

function main() {
    const root = execFileSync("git", ["rev-parse", "--show-toplevel"], { encoding: "utf8" }).trim();
    const project = loadProject(root);
    const problems = [
        ...brokenLinks(root, project.docs.map((d) => d.path)).map(
            (b) => `${b.file}:${b.line}: broken link ${b.target} (${b.reason})`,
        ),
        ...uncoveredFiles(project, project.files).map((f) => `${f}: no doc covers it (add it to a doc's \`covers\` or to \`covers-ignore\` in ${INDEX})`),
    ];
    if (problems.length === 0) return;
    process.stderr.write(`${problems.join("\n")}\n`);
    process.exitCode = 1;
}

if (process.argv[1] && fileURLToPath(import.meta.url) === path.resolve(process.argv[1])) main();
