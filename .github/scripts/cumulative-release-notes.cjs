/*
 * Copyright (C) 2026, The ComiXed Project.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

"use strict";

const {execFileSync} = require("node:child_process");

const REPOSITORY_URL = "https://github.com/comixed/variant";

const CATEGORIES = [
    "Breaking Changes",
    "Features",
    "Bug Fixes",
    "Performance Improvements",
    "Improvements",
    "Removals",
    "Documentation",
    "Other Changes",
];

function git(args, cwd) {
    return execFileSync("git", args, {
        cwd,
        encoding: "utf8",
        maxBuffer: 64 * 1024 * 1024,
    }).trim();
}

function parseVersion(version) {
    const match = version.match(/^v?(\d+)\.(\d+)\.(\d+)(?:[-+].*)?$/);

    if (!match) {
        throw new Error(`Cannot determine major version from: ${version}`);
    }

    return {
        major: Number(match[1]),
        minor: Number(match[2]),
        patch: Number(match[3]),
    };
}

function compareVersions(left, right) {
    return (
        left.major - right.major ||
        left.minor - right.minor ||
        left.patch - right.patch
    );
}

function findPreviousMajorTag(version, target, cwd) {
    const targetVersion = parseVersion(version);

    const tags = git(
        ["tag", "--merged", target, "--list", "v[0-9]*"],
        cwd,
    )
        .split("\n")
        .filter(Boolean)
        .map((tag) => {
            const match = tag.match(/^v(\d+)\.(\d+)\.(\d+)$/);

            if (!match) {
                return null;
            }

            return {
                tag,
                version: {
                    major: Number(match[1]),
                    minor: Number(match[2]),
                    patch: Number(match[3]),
                },
            };
        })
        .filter(Boolean)
        .filter(({version: candidate}) =>
            candidate.major < targetVersion.major,
        )
        .sort((left, right) =>
            compareVersions(left.version, right.version),
        );

    return tags.length > 0 ? tags[tags.length - 1].tag : null;
}

function isDevelopmentVersionChange(commit, cwd) {
    if (commit.conventional) {
        return false;
    }

    if (!/\bdevelopment\s+version\b|\bsnapshot\s+version\b|\bversion\s+(?:to|for)\s+\S*SNAPSHOT\b|\bbuildVersion\b/i.test(
        `${commit.subject}\n${commit.body}`,
    )) {
        return false;
    }

    const changedFiles = git(
        [
            "diff-tree",
            "--root",
            "--no-commit-id",
            "--name-only",
            "-r",
            commit.hash,
        ],
        cwd,
    )
        .split("\n")
        .filter(Boolean);

    return changedFiles.includes("gradle.properties");
}

function classifyCommit(commit) {
    const conventional = commit.subject.match(
        /^([a-zA-Z0-9-]+)(?:\(([^)]+)\))?(!)?:\s*(.+)$/,
    );

    if (conventional) {
        const [, rawType, scope, breakingMarker, description] =
            conventional;
        const type = rawType.toLowerCase();

        if (type === "chore" || type === "test") {
            return null;
        }

        const breakingFooter = commit.body.match(
            /^BREAKING[ -]CHANGE:\s*(.+(?:\n(?![A-Za-z-]+:).+)*)/im,
        );

        if (breakingMarker || breakingFooter) {
            return {
                category: "Breaking Changes",
                description,
                scope,
                breakingDetails: breakingFooter?.[1]?.trim(),
            };
        }

        const categories = {
            feat: "Features",
            fix: "Bug Fixes",
            perf: "Performance Improvements",
            refactor: "Improvements",
            style: "Improvements",
            docs: "Documentation",
            build: "Other Changes",
            ci: "Other Changes",
            revert: "Other Changes",
        };

        return {
            category: categories[type] || "Other Changes",
            description,
            scope,
        };
    }

    const subject = commit.subject.replace(
        /^\[(?:FIX|ISSUE\s*#?\d+)\]\s*/i,
        "",
    );

    const legacy = subject.match(
        /^(Added|Add|Created|Create|Fixed|Fix|Changed|Improved|Updated|Refactored|Repackaged|Upgraded|Removed|Deleted)\s+(.+)$/i,
    );

    if (!legacy) {
        return {
            category: "Other Changes",
            description: subject,
        };
    }

    const categories = {
        added: "Features",
        add: "Features",
        created: "Features",
        create: "Features",
        fixed: "Bug Fixes",
        fix: "Bug Fixes",
        changed: "Improvements",
        improved: "Improvements",
        updated: "Improvements",
        refactored: "Improvements",
        repackaged: "Improvements",
        upgraded: "Improvements",
        removed: "Removals",
        deleted: "Removals",
    };

    return {
        category: categories[legacy[1].toLowerCase()],
        description: subject,
    };
}

function readCommits(base, target, cwd) {
    const range = base ? `${base}..${target}` : target;

    const output = git(
        [
            "log",
            "--reverse",
            "--no-merges",
            "--format=%H%x00%s%x00%b%x00%x1e",
            range,
        ],
        cwd,
    );

    return output
        .split("\x1e")
        .map((record) => record.trim())
        .filter(Boolean)
        .map((record) => {
            const [hash, subject, ...bodyParts] = record.split("\x00");
            const body = bodyParts.join("\x00").trim();

            return {
                hash,
                subject,
                body,
                conventional: /^([a-zA-Z0-9-]+)(?:\([^)]+\))?!?:/.test(
                    subject,
                ),
            };
        });
}

function formatEntry(commit, classification) {
    const scope = classification.scope
        ? `**${classification.scope}:** `
        : "";

    const breakingDetails = classification.breakingDetails
        ? ` — ${classification.breakingDetails}`
        : "";

    const shortHash = commit.hash.slice(0, 9);
    const commitUrl = `${REPOSITORY_URL}/commit/${commit.hash}`;

    return (
        `- ${scope}${classification.description}${breakingDetails} ` +
        `([${shortHash}](${commitUrl}))`
    );
}

function generateNotes(version, target = "HEAD", cwd = process.cwd()) {
    parseVersion(version);

    const previousMajorTag = findPreviousMajorTag(version, target, cwd);

    const base = previousMajorTag
        ? git(["merge-base", previousMajorTag, target], cwd)
        : null;

    const commits = readCommits(base, target, cwd);
    const grouped = new Map(
        CATEGORIES.map((category) => [category, []]),
    );

    for (const commit of commits) {
        if (isDevelopmentVersionChange(commit, cwd)) {
            continue;
        }

        const classification = classifyCommit(commit);

        if (classification) {
            grouped.get(classification.category).push(
                formatEntry(commit, classification),
            );
        }
    }

    const sections = CATEGORIES
        .filter((category) => grouped.get(category).length > 0)
        .map(
            (category) =>
                `## ${category}\n\n${grouped.get(category).join("\n")}`,
        );

    const heading = `# Variant ${version}`;

    if (sections.length === 0) {
        return `${heading}\n\nNo user-facing changes in this release line.`;
    }

    return `${heading}\n\n${sections.join("\n\n")}`;
}

// Allow local testing without running the release workflow.
if (require.main === module) {
    const [version, target = "HEAD"] = process.argv.slice(2);

    if (!version) {
        console.error(
            "Usage: node .github/scripts/cumulative-release-notes.cjs <version> [git-ref]",
        );
        process.exit(1);
    }

    try {
        const notes = generateNotes(version, target);
        process.stdout.write(`${notes}\n`);
    } catch (error) {
        console.error(error.message);
        process.exit(1);
    }
}

module.exports = {
    generateNotes,
};
