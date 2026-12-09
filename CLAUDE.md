# fresh-docs

Java command-line tool that calls the Decodo Web Data API (base URL `https://data.decodo.com/v1`).

- Java 25, Spring Boot 4.2 (Spring Framework 7.1).
- HTTP: RestClient (starter spring-boot-starter-restclient). No RestTemplate, no WebClient.
- JSON: Jackson 3, packages `tools.jackson.*`. Annotations stay in `com.fasterxml.jackson.annotation.*`.
- No web server: `spring.main.web-application-type=none`. Clean console output: no banner, WARN-level logs.
- Options use the `--option=value` format.
- Tests: JUnit Jupiter (version managed by Spring Boot), no network calls, built from the files in `samples/`.
- API key: environment variable `DECODO_API_KEY`. Never hard-code it or print it.
- Write all code, comments, test names and commit messages in English.

## Layout (`com.cwa.freshdocs`)

- `config/`: `DecodoProperties` (`decodo.base-url`, `decodo.api-key`) and `DecodoConfig` (builds the `RestClient`).
- `client/`: `DecodoClient`, one method per endpoint. `client/model/`: request and response records, modeled on `samples/*.json`; only the fields in use are mapped (`@JsonIgnoreProperties(ignoreUnknown = true)`).
- `cli/`: `CommandLineParser` turns the arguments into a sealed `Command`; `FreshDocsRunner` runs it and prints the result.
- To add a command: a record in `Command`, a branch in `CommandLineParser`, a method in `DecodoClient`, a case in `FreshDocsRunner`, and tests.

## Commands

- `search "<query>" [--limit=5]`: `POST /search`. Prints the rank, title and link of each result.
- `map <url>`: `POST /map`. Prints one URL per line.
- Exit codes: 0 = success, 1 = usage error or missing API key, 2 = API or network error.

## Build and run

- `./mvnw test`
- `./mvnw package`, then `java -jar target/fresh-docs.jar <command> ...`
