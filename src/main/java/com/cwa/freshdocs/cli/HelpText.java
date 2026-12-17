package com.cwa.freshdocs.cli;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The help printed by {@code fresh-docs help [<command>]}, {@code fresh-docs <command> --help} and on usage errors.
 */
public final class HelpText {

    /**
     * @param usage   the synopsis, without the {@code fresh-docs} prefix
     * @param summary one line for the command list
     * @param details the rest of the command's help: description, arguments, options, example
     */
    private record Entry(String usage, String summary, String details) {
    }

    private static final Map<String, Entry> COMMANDS = new LinkedHashMap<>();

    static {
        COMMANDS.put("search", new Entry(
                "search \"<query>\" [--limit=5]",
                "Search the web, print rank, title and link of each result",
                """
                Search the web with POST /search and print the rank, title and link of each result.

                Arguments:
                  <query>              Search terms; unquoted words are joined with spaces

                Options:
                  --limit=<n>          Maximum number of results (default: 5)

                Example:
                  fresh-docs search "spring boot 4 migration guide" --limit=3
                """));
        COMMANDS.put("map", new Entry(
                "map <url>",
                "List the URLs found on a site, one per line",
                """
                List the URLs found on a site with POST /map, one per line.

                Arguments:
                  <url>                Site to map

                Example:
                  fresh-docs map https://docs.spring.io
                """));
        COMMANDS.put("crawl", new Entry(
                "crawl <url> --out=<dir> [--select=<regex>,<regex>] [--limit=15]",
                "Crawl a site as Markdown into <dir>/pages/NN-slug.md",
                """
                Crawl a site as Markdown with POST /crawl, wait for the job to finish and write
                each page to <dir>/pages/NN-slug.md (first line: <!-- source: URL -->).
                Page files left by an earlier run in <dir>/pages are replaced.

                Arguments:
                  <url>                Start URL of the crawl

                Options:
                  --out=<dir>          Documentation folder (required)
                  --select=<regexes>   Comma-separated regexes: only the URL paths matching
                                       one of them are crawled (default: every path)
                  --limit=<n>          Maximum number of pages (default: 15)

                Example:
                  fresh-docs crawl https://docs.spring.io --select=^/spring-boot/reference --out=docs/spring
                """));
        COMMANDS.put("scrape", new Entry(
                "scrape <url> --out=<file>",
                "Render one page as Markdown and write it to <file>",
                """
                Render one page in a headless browser with POST /scrape and write it as
                Markdown to <file>. Missing parent folders are created.

                Arguments:
                  <url>                Page to render

                Options:
                  --out=<file>         Output file (required)

                Example:
                  fresh-docs scrape https://docs.spring.io/spring-boot/index.html --out=boot.md
                """));
        COMMANDS.put("pack", new Entry(
                "pack <dir> [--name=<name>]",
                "Write <dir>/llms.txt and <dir>/llms-full.txt from <dir>/pages",
                """
                Build two files from the page files in <dir>/pages. No API call, no API key needed.
                  <dir>/llms.txt       Title, date, one line per page (title, file, source URL),
                                       then <dir>/CHANGELOG.md if present
                  <dir>/llms-full.txt  The content of every page

                Arguments:
                  <dir>                Documentation folder, as written by crawl

                Options:
                  --name=<name>        Title of the documentation (default: the folder name)

                Example:
                  fresh-docs pack docs/spring --name="Spring Boot 4"
                """));
        COMMANDS.put("help", new Entry(
                "help [<command>]",
                "Show this message, or the details of one command",
                """
                Show the list of commands, or the details of one command.
                fresh-docs <command> --help does the same.

                Example:
                  fresh-docs help crawl
                """));
    }

    private static final String FOOTER = """

            Environment:
              DECODO_API_KEY       Decodo Web Data API key (not needed by pack or help)

            Exit codes:
              0  success
              1  usage error, missing API key or file system error
              2  API or network error
            """;

    private HelpText() {
    }

    public static Set<String> commands() {
        return COMMANDS.keySet();
    }

    public static boolean isCommand(String name) {
        return name != null && COMMANDS.containsKey(name);
    }

    /**
     * The list of commands.
     */
    public static String overview() {
        StringBuilder text = new StringBuilder("""
                fresh-docs: fetch up-to-date documentation with the Decodo Web Data API.

                Usage: fresh-docs <command> [arguments] [--option=value ...]

                Commands:
                """);
        COMMANDS.forEach((name, entry) -> text.append("  %-8s %s\n".formatted(name, entry.summary())));
        text.append("""

                Run 'fresh-docs help <command>' or 'fresh-docs <command> --help' for details.
                """);
        return text.append(FOOTER).toString();
    }

    /**
     * The full help of one command.
     *
     * @throws IllegalArgumentException if {@code name} is not a command
     */
    public static String forCommand(String name) {
        return usageLine(name) + "\n\n" + entry(name).details() + FOOTER;
    }

    /**
     * {@code Usage: fresh-docs <synopsis>}, without a trailing new line.
     *
     * @throws IllegalArgumentException if {@code name} is not a command
     */
    public static String usageLine(String name) {
        return "Usage: fresh-docs " + entry(name).usage();
    }

    private static Entry entry(String name) {
        Entry entry = COMMANDS.get(name);
        if (entry == null) {
            throw new IllegalArgumentException("Unknown command '" + name + "'");
        }
        return entry;
    }
}
