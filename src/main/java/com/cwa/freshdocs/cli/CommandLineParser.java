package com.cwa.freshdocs.cli;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Parses {@code <command> [arguments] [--option=value ...]} into a {@link Command}.
 */
public final class CommandLineParser {

    public static final String USAGE = """
            Usage: fresh-docs <command> [arguments] [--option=value ...]

            Commands:
              search "<query>" [--limit=5]   Search the web, print rank, title and link
              map <url>                      List the URLs found on a site, one per line
              help                           Show this message

            Environment:
              DECODO_API_KEY                 Decodo Web Data API key (required)
            """;

    private CommandLineParser() {
    }

    public static Command parse(String... args) {
        List<String> positionals = new ArrayList<>();
        Map<String, String> options = new LinkedHashMap<>();
        for (String arg : args) {
            if (arg.equals("--help") || arg.equals("-h")) {
                return new Command.Help();
            }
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
            case "help" -> new Command.Help();
            default -> throw new UsageException("Unknown command '" + name + "'.");
        };
    }

    private static Command parseSearch(List<String> positionals, Map<String, String> options) {
        checkOptions("search", options, Set.of("limit"));
        String query = String.join(" ", positionals).strip();
        if (query.isEmpty()) {
            throw new UsageException("search needs a query, e.g. fresh-docs search \"spring boot 4\".");
        }
        int limit = Command.DEFAULT_SEARCH_LIMIT;
        String rawLimit = options.get("limit");
        if (rawLimit != null) {
            try {
                limit = Integer.parseInt(rawLimit.strip());
            } catch (NumberFormatException e) {
                throw new UsageException("--limit must be a whole number, got '" + rawLimit + "'.");
            }
            if (limit < 1) {
                throw new UsageException("--limit must be at least 1, got " + limit + ".");
            }
        }
        return new Command.Search(query, limit);
    }

    private static Command parseMap(List<String> positionals, Map<String, String> options) {
        checkOptions("map", options, Set.of());
        if (positionals.isEmpty()) {
            throw new UsageException("map needs a URL, e.g. fresh-docs map https://docs.spring.io.");
        }
        if (positionals.size() > 1) {
            throw new UsageException("map takes a single URL, got " + positionals.size() + " arguments.");
        }
        return new Command.Map(positionals.getFirst());
    }

    private static void checkOptions(String command, Map<String, String> options, Set<String> allowed) {
        for (String option : options.keySet()) {
            if (!allowed.contains(option)) {
                throw new UsageException("Unknown option '--" + option + "' for " + command + ".");
            }
        }
    }
}
