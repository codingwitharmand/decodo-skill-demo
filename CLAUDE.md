# fresh-docs

Java command-line tool that calls the Decodo Web Data API (base URL `https://data.decodo.com/v1`).

- Java 25, Spring Boot 4.2 (Spring Framework 7.1).
- HTTP: RestClient (starter spring-boot-starter-restclient). No RestTemplate, no WebClient.
- JSON: Jackson 3, packages `tools.jackson.*`. Annotations stay in `com.fasterxml.jackson.annotation.*`.
- No web server: `spring.main.web-application-type=none`. Clean console output: no banner, WARN-level logs.
- Options use the `--option=value` format.
- Tests: JUnit Jupiter (version managed by Spring Boot), no network calls, built from the files in `samples/`. HTTP calls are tested with `MockRestServiceServer`; `ApiFixtures` wraps `samples/crawl-content.md` and `samples/scrape.md` in the documented response JSON.
- API key: environment variable `DECODO_API_KEY`. Never hard-code it or print it.
- Write all code, comments, test names and commit messages in English.

## Layout (`com.cwa.freshdocs`)

- `config/`: `DecodoProperties` (`decodo.base-url`, `decodo.api-key`) and `DecodoConfig` (builds the `RestClient`).
- `client/`: `DecodoClient`, one method per endpoint; `Crawler` runs a whole crawl (start, poll the status every 5 s while `pending`, read every content page by following `next`). `client/model/`: request and response records, modeled on `samples/*.json` and the Decodo docs (help.decodo.com); only the fields in use are mapped (`@JsonIgnoreProperties(ignoreUnknown = true)`).
- `docs/`: no network. `PageFiles` writes and reads `<dir>/pages/NN-slug.md` (first line `<!-- source: URL -->`); `LlmsPacker` builds `llms.txt` and `llms-full.txt`.
- `cli/`: `CommandLineParser` turns the arguments into a sealed `Command`; `FreshDocsRunner` runs it and prints the result; `HelpText` holds the help of every command.
- To add a command: a record in `Command`, a branch in `CommandLineParser`, an entry in `HelpText`, a method in `DecodoClient`, a case in `FreshDocsRunner`, and tests.

## Commands

- `search "<query>" [--limit=5]`: `POST /search`. Prints the rank, title and link of each result.
- `map <url>`: `POST /map`. Prints one URL per line.
- `crawl <url> --out=<dir> [--select=re1,re2] [--limit=15]`: `POST /crawl` with `select_paths`, `JS_retry: true`, `output: "markdown"`; then `GET /crawl/{id}/status` and `GET /crawl/{id}?type=content` (pages in the `url` field). Writes `<dir>/pages/NN-slug.md`, replacing page files of an earlier run. Status `faulted` is an API error; `truncated`/`cancelled` print a warning.
- `scrape <url> --out=<file>`: `POST /scrape` with `markdown: true`, `headless: "html"`; writes `results[0].content`.
- `pack <dir> [--name=<name>]`: no API call, no API key needed. Writes `<dir>/llms.txt` (title, date, one line per page: title from its first `# ` heading, file, source URL; then `<dir>/CHANGELOG.md` if present) and `<dir>/llms-full.txt` (all content). `--name` defaults to the folder name.
- `help [<command>]` (also `<command> --help` or `-h`): prints the list of commands or one command's help to stdout, exit 0. A usage error prints the error, then the command's synopsis (or the command list) to stderr.
- Exit codes: 0 = success, 1 = usage error, missing API key or file system error, 2 = API or network error.

## Build and run

- `./mvnw test`
- `./mvnw package`, then `java -jar target/fresh-docs.jar <command> ...`
