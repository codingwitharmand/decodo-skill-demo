package com.cwa.freshdocs.cli;

/**
 * Thrown when the command line is invalid.
 */
public class UsageException extends RuntimeException {

    private final String command;

    public UsageException(String message) {
        this(message, null);
    }

    /**
     * @param command the command whose arguments are invalid, or {@code null} if no valid command was given
     */
    public UsageException(String message, String command) {
        super(message);
        this.command = command;
    }

    /**
     * The command whose arguments are invalid, or {@code null} if no valid command was given.
     */
    public String command() {
        return command;
    }
}
