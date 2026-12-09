package com.cwa.freshdocs.cli;

/**
 * A parsed, validated command.
 */
public sealed interface Command {

    int DEFAULT_SEARCH_LIMIT = 5;

    record Search(String query, int limit) implements Command {
    }

    record Map(String url) implements Command {
    }

    record Help() implements Command {
    }
}
