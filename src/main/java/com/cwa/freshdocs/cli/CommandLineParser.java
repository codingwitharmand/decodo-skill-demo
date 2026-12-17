package com.cwa.freshdocs.cli;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Parses {@code <command> [arguments] [--option=value ...]} into a {@link Command}.
 */
public final class CommandLineParser {

    private CommandLineParser() {
    }

    /**
     * @throws UsageException if the command line is invalid; its {@link UsageException#command()} names the
     *                        command when the first argument is a known one
     */
    public static Command parse(String... args) {
        String first = Arrays.stream(args).filter(arg -> !arg.startsWith("-")).findFirst().orElse(null);
        String command = HelpText.isCommand(first) ? first : null;

        // --help and -h win over everything else, even invalid arguments.
        if (Arrays.stream(args).anyMatch(arg -> arg.equals("--help") || arg.equals("-h"))) {
            if (first != null && command == null) {
                throw new UsageException("Unknown command '" + first + "'.");
            }
            return new Command.Help(command == null || command.equals("help") ? null : command);
        }

        try {
            return parseCommand(args);
        } catch (UsageException e) {
            throw e.command() != null || command == null ? e : new UsageException(e.getMessage(), command);
        }
    }

    private static Command parseCommand(String... args) {
        List<String> positionals = new ArrayList<>();
        Map<String, String> options = new LinkedHashMap<>();
        for (String arg : args) {
            if (arg.startsWith("--")) {
                int eq = arg.indexOf('=');
                if (eq < 0) {
                    throw new UsageException("Option '" + arg + "' must use the --option=value format.");
                }
                String name = arg.substring(2, eq);
                if (name.isEmpty()) {
                    throw new UsageException("Option '" + arg + "' has no name.");
                }
                options.put(name, arg.substring(eq + 1));
            } else {
                positionals.add(arg);
            }
        }

        if (positionals.isEmpty()) {
            throw new UsageException("Missing command.");
        }
        String name = positionals.removeFirst();
        return switch (name) {
            case "search" -> parseSearch(positionals, options);
            case "map" -> parseMap(positionals, options);
            case "crawl" -> parseCrawl(positionals, options);
            case "scrape" -> parseScrape(positionals, options);
            case "pack" -> parsePack(positionals, options);
            case "help" -> parseHelp(positionals, options);
            default -> throw new UsageException("Unknown command '" + name + "'.");
        };
    }

    private static Command parseHelp(List<String> positionals, Map<String, String> options) {
        checkOptions("help", options, Set.of());
        if (positionals.isEmpty()) {
            return Command.Help.overview();
        }
        String topic = singleArgument("help", "a command", "crawl", positionals);
        if (!HelpText.isCommand(topic)) {
            throw new UsageException("Unknown command '" + topic + "', expected one of "
                    + String.join(", ", HelpText.commands()) + ".");
        }
        return topic.equals("help") ? Command.Help.overview() : new Command.Help(topic);
    }

    private static Command parseSearch(List<String> positionals, Map<String, String> options) {
        checkOptions("search", options, Set.of("limit"));
        String query = String.join(" ", positionals).strip();
        if (query.isEmpty()) {
            throw new UsageException("search needs a query, e.g. fresh-docs search \"spring boot 4\".");
        }
        return new Command.Search(query, parseLimit(options, Command.DEFAULT_SEARCH_LIMIT));
    }

    private static Command parseMap(List<String> positionals, Map<String, String> options) {
        checkOptions("map", options, Set.of());
        return new Command.Map(singleArgument("map", "a URL", "https://docs.spring.io", positionals));
    }

    private static Command parseCrawl(List<String> positionals, Map<String, String> options) {
        checkOptions("crawl", options, Set.of("select", "limit", "out"));
        String url = singleArgument("crawl", "a URL", "https://docs.spring.io --out=docs/spring", positionals);
        List<String> selectPaths = options.containsKey("select")
                ? Arrays.stream(options.get("select").split(",")).map(String::strip).filter(p -> !p.isEmpty()).toList()
                : List.of();
        if (options.containsKey("select") && selectPaths.isEmpty()) {
            throw new UsageException("--select needs at least one path pattern, e.g. --select=^/docs,^/guides.");
        }
        int limit = parseLimit(options, Command.DEFAULT_CRAWL_LIMIT);
        return new Command.Crawl(url, selectPaths, limit, requiredPath("crawl", "out", "<dir>", options));
    }

    private static Command parseScrape(List<String> positionals, Map<String, String> options) {
        checkOptions("scrape", options, Set.of("out"));
        String url = singleArgument("scrape", "a URL", "https://docs.spring.io --out=page.md", positionals);
        return new Command.Scrape(url, requiredPath("scrape", "out", "<file>", options));
    }

    private static Command parsePack(List<String> positionals, Map<String, String> options) {
        checkOptions("pack", options, Set.of("name"));
        Path dir = toPath(singleArgument("pack", "a folder", "docs/spring --name=\"Spring Boot\"", positionals));
        String name = options.get("name");
        if (name == null) {
            Path fileName = dir.toAbsolutePath().normalize().getFileName();
            name = fileName == null ? "Documentation" : fileName.toString();
        } else if (name.isBlank()) {
            throw new UsageException("--name must not be empty.");
        }
        return new Command.Pack(dir, name.strip());
    }

    private static String singleArgument(String command, String what, String example, List<String> positionals) {
        if (positionals.isEmpty()) {
            throw new UsageException(command + " needs " + what + ", e.g. fresh-docs " + command + " " + example + ".");
        }
        if (positionals.size() > 1) {
            throw new UsageException(command + " takes a single " + what.substring(what.indexOf(' ') + 1)
                    + ", got " + positionals.size() + " arguments.");
        }
        return positionals.getFirst();
    }

    private static int parseLimit(Map<String, String> options, int defaultLimit) {
        String rawLimit = options.get("limit");
        if (rawLimit == null) {
            return defaultLimit;
        }
        int limit;
        try {
            limit = Integer.parseInt(rawLimit.strip());
        } catch (NumberFormatException e) {
            throw new UsageException("--limit must be a whole number, got '" + rawLimit + "'.");
        }
        if (limit < 1) {
            throw new UsageException("--limit must be at least 1, got " + limit + ".");
        }
        return limit;
    }

    private static Path requiredPath(String command, String option, String placeholder, Map<String, String> options) {
        String value = options.get(option);
        if (value == null || value.isBlank()) {
            throw new UsageException(command + " needs --" + option + "=" + placeholder + ".");
        }
        return toPath(value);
    }

    private static Path toPath(String value) {
        try {
            return Path.of(value.strip());
        } catch (InvalidPathException e) {
            throw new UsageException("Invalid path '" + value + "'.");
        }
    }

    private static void checkOptions(String command, Map<String, String> options, Set<String> allowed) {
        for (String option : options.keySet()) {
            if (!allowed.contains(option)) {
                throw new UsageException("Unknown option '--" + option + "' for " + command + ".");
            }
        }
    }
}
