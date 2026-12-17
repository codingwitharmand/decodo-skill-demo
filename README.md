# fresh-docs

A command-line tool that fetches up-to-date documentation with the [Decodo Web Data API](https://help.decodo.com) and turns it into a context pack (`llms.txt`, `llms-full.txt`) for coding agents.

Coding agents often know an older version of a library than the one you use. fresh-docs finds the official docs, crawls only the pages that matter, saves them as Markdown, and packs them into files an agent can read before it writes code. `SKILL.md` wraps this workflow as an agent skill.

## Requirements

- Java 25
- A Decodo Web Data API key, in the `DECODO_API_KEY` environment variable (`pack` and `help` work without one)

## Build

```bash
./mvnw package
java -jar target/fresh-docs.jar help
```

Run the tests with `./mvnw test`. They make no network calls.

## Commands

| Command | What it does |
| --- | --- |
| `search "<query>" [--limit=5]` | Searches the web and prints the rank, title and link of each result. |
| `map <url>` | Lists the URLs found on a site, one per line. |
| `crawl <url> --out=<dir> [--select=<regex>,<regex>] [--limit=15]` | Crawls a site as Markdown and writes each page to `<dir>/pages/NN-slug.md`. |
| `scrape <url> --out=<file>` | Renders one page in a headless browser and writes it as Markdown. |
| `pack <dir> [--name=<name>]` | Builds `<dir>/llms.txt` (index) and `<dir>/llms-full.txt` (all content) from `<dir>/pages`. No API call. |
| `help [<command>]` | Shows the list of commands, or the details of one command (`<command> --help` does the same). |

Options use the `--option=value` format.

### Exit codes

- `0`: success
- `1`: usage error, missing API key or file system error
- `2`: API or network error

## Example: a context pack for Spring Boot 4

```bash
export DECODO_API_KEY=...   # your key

# 1. Find the official docs
java -jar target/fresh-docs.jar search "spring boot 4 migration guide" --limit=3

# 2. List the pages of the docs site
java -jar target/fresh-docs.jar map https://docs.spring.io

# 3. Crawl only the pages you need
java -jar target/fresh-docs.jar crawl https://docs.spring.io \
  --select=^/spring-boot/reference --limit=15 --out=.context/spring-boot

# 4. Add the migration guide or release notes
java -jar target/fresh-docs.jar scrape https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide \
  --out=.context/spring-boot/CHANGELOG.md

# 5. Build the pack
java -jar target/fresh-docs.jar pack .context/spring-boot --name="Spring Boot 4"
```

The result:

```
.context/spring-boot/
├── CHANGELOG.md
├── llms.txt          # title, date, one line per page (title, file, source URL), then CHANGELOG.md
├── llms-full.txt     # the content of every page
└── pages/
    ├── 01-....md     # first line: <!-- source: URL -->
    └── ...
```

## Project layout

```
src/main/java/com/cwa/freshdocs/
├── config/   Decodo properties and RestClient setup
├── client/   DecodoClient (one method per endpoint), Crawler, request/response records
├── docs/     PageFiles and LlmsPacker (no network)
└── cli/      argument parsing, command runner, help text
```

Built with Spring Boot 4.2, RestClient and Jackson 3.
