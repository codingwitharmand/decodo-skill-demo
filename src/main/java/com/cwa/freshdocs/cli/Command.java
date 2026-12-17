package com.cwa.freshdocs.cli;

import java.nio.file.Path;
import java.util.List;

/**
 * A parsed, validated command.
 */
public sealed interface Command {

    int DEFAULT_SEARCH_LIMIT = 5;
    int DEFAULT_CRAWL_LIMIT = 15;

    record Search(String query, int limit) implements Command {
    }

    record Map(String url) implements Command {
    }

    /**
     * @param selectPaths regexes a URL path must match to be crawled; empty to crawl every path
     * @param out         the documentation folder; pages go to {@code <out>/pages}
     */
    record Crawl(String url, List<String> selectPaths, int limit, Path out) implements Command {

        public Crawl {
            selectPaths = List.copyOf(selectPaths);
        }
    }

    record Scrape(String url, Path out) implements Command {
    }

    record Pack(Path dir, String name) implements Command {
    }

    /**
     * @param command the command to describe, or {@code null} for the list of commands
     */
    record Help(String command) implements Command {

        public static Help overview() {
            return new Help(null);
        }
    }
}
