import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { test } from "node:test";
import {
    brokenLinks,
    coveringDocs,
    findLinks,
    headingSlugs,
    loadProject,
    matchesGlobs,
    parseFrontmatter,
    stripFrontmatter,
    uncoveredFiles,
} from "./docs-check.mjs";

function repo(files) {
    const root = fs.mkdtempSync(path.join(os.tmpdir(), "docs-check-"));
    for (const [name, text] of Object.entries(files)) {
        fs.mkdirSync(path.dirname(path.join(root, name)), { recursive: true });
        fs.writeFileSync(path.join(root, name), text);
    }
    execFileSync("git", ["init", "-q"], { cwd: root });
    return root;
}

test("heading slugs follow GitHub: lowercase, punctuation dropped, spaces to hyphens", () => {
    const slugs = headingSlugs("# Get Swell\n## `GET /api/v1/tasks`\n### Sync.lua (written by the uploader)\n");

    assert.deepEqual([...slugs], ["get-swell", "get-apiv1tasks", "synclua-written-by-the-uploader"]);
});

test("repeated headings get -1, -2 suffixes", () => {
    const slugs = headingSlugs("## Errors\n## Errors\n## Errors\n");

    assert.deepEqual([...slugs], ["errors", "errors-1", "errors-2"]);
});

test("headings inside code fences are not anchors", () => {
    const slugs = headingSlugs("```sh\n# make setup\n```\n## Real\n");

    assert.deepEqual([...slugs], ["real"]);
});

test("links in code fences and inline code are ignored", () => {
    const links = findLinks("[a](./a.md)\n```\n[b](./b.md)\n```\n`[c](./c.md)` and [d](./d.md#x \"title\")\n");

    assert.deepEqual(links, [
        { line: 1, target: "./a.md" },
        { line: 5, target: "./d.md#x" },
    ]);
});

test("a link to a missing file or a missing heading is broken", () => {
    const root = repo({
        "README.md": "[ok](./docs/a.md#intro) [dir](./docs/) [gone](./docs/b.md) [bad](./docs/a.md#nope) [self](#top)\n# Top\n",
        "docs/a.md": "# Intro\n",
    });

    const broken = brokenLinks(root, ["README.md"]);

    assert.deepEqual(
        broken.map((b) => `${b.file}:${b.line} ${b.target}`),
        ["README.md:1 ./docs/b.md", "README.md:1 ./docs/a.md#nope"],
    );
});

test("external links, app routes and anchors into non-markdown files are not checked", () => {
    const root = repo({
        "docs/a.md": "[w](https://example.com/x) [m](mailto:a@b.c) [r](/privacy) [k](../Main.kt#L10)\n",
        "Main.kt": "",
    });

    assert.deepEqual(brokenLinks(root, ["docs/a.md"]), []);
});

test("frontmatter lists are comma-separated or YAML block lists", () => {
    const meta = parseFrontmatter("---\ncovers: \"app/**/*.{kt,kts}, Makefile\"\ncovers-ignore:\n  - \"**/src/test/**\"\n---\n# T\n");

    assert.deepEqual(meta, { covers: ["app/**/*.{kt,kts}", "Makefile"], "covers-ignore": ["**/src/test/**"] });
});

test("stripping frontmatter keeps the body", () => {
    assert.equal(stripFrontmatter("---\ncovers: a\n---\n# T\n"), "# T\n");
    assert.equal(stripFrontmatter("# T\n---\nx\n"), "# T\n---\nx\n");
});

test("globs anchor at the root when they contain a slash, else match file names", () => {
    assert.equal(matchesGlobs(["app/**/*.kt"], "app/src/main/A.kt"), true);
    assert.equal(matchesGlobs(["app/**/*.kt"], "x/app/A.kt"), false);
    assert.equal(matchesGlobs(["Makefile"], "sub/Makefile"), true);
    assert.equal(matchesGlobs(["**/*.kt", "!**/src/test/**"], "app/src/test/A.kt"), false);
});

test("a changed file is covered by every doc whose covers match it", () => {
    const root = repo({
        "docs/readme.md": "---\ncovers-ignore: \"**/src/test/**\"\n---\n# Docs\n",
        "docs/a.md": "---\ncovers: \"app/**\"\n---\n# A\n",
        "docs/b.md": "---\ncovers: \"app/src/main/Ops.kt\"\n---\n# B\n",
        "app/src/main/Ops.kt": "",
        "app/src/test/OpsTest.kt": "",
        "Makefile": "",
    });

    const project = loadProject(root);

    assert.deepEqual(coveringDocs(project, "app/src/main/Ops.kt"), ["docs/a.md", "docs/b.md"]);
    assert.deepEqual(uncoveredFiles(project, ["app/src/main/Ops.kt", "app/src/test/OpsTest.kt", "Makefile", "docs/a.md"]), [
        "Makefile",
    ]);
});

test("ignored paths are neither code nor docs", () => {
    const root = repo({
        "docs/readme.md": "---\ncovers-ignore: \".trail/**\"\n---\n# Docs\n",
        ".trail/note.md": "[gone](./nope.md)\n",
    });

    const project = loadProject(root);

    assert.deepEqual(project.docs.map((d) => d.path), ["docs/readme.md"]);
});
