---
name: fresh-docs
description: Fetch the official, up-to-date documentation of a library or framework before writing or migrating code for a specific version (e.g. "migrate to Spring Boot 4", "use the new API of X 2.0"). Use it whenever the requested version may be newer than your training data.
allowed-tools: Bash("${CLAUDE_SKILL_DIR}/scripts/fresh-docs.sh" *) Read Write
---

# Fresh docs

Your knowledge of library versions can be out of date. Before writing code for a version you are not sure about, build a context pack from the official docs, then code from it.

## Steps

1. Find the official docs:
   `"${CLAUDE_SKILL_DIR}/scripts/fresh-docs.sh" search "<library> <version> migration guide"`
   Keep only official sources (the project's own site or GitHub).
2. List the docs pages:
   `"${CLAUDE_SKILL_DIR}/scripts/fresh-docs.sh" map <docs-root-url>`
   Pick at most 15 pages that matter for this task and turn them into path patterns.
3. Fetch only those pages as Markdown:
   `"${CLAUDE_SKILL_DIR}/scripts/fresh-docs.sh" crawl <docs-root-url> --select=<pattern1>,<pattern2> --limit=15 --out=.context/<library>`
4. Read the migration guide or release notes:
   `"${CLAUDE_SKILL_DIR}/scripts/fresh-docs.sh" scrape <url> --out=.context/<library>/changelog.md`
5. Build the pack:
   `"${CLAUDE_SKILL_DIR}/scripts/fresh-docs.sh" pack .context/<library> --name="<Library> <version>"`
6. Read `.context/<library>/llms.txt`, open the pages that apply, and only then write code. For each breaking change you fix, name the doc page it comes from.

## Rules

- The tool only fetches public pages. Never pass secrets or private code to it.
- If a step fails, say so and continue with what you have.
