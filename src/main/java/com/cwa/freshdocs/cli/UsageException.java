package com.cwa.freshdocs.cli;

/**
 * Thrown when the command line is invalid.
 */
public class UsageException extends RuntimeException {

    public UsageException(String message) {
        super(message);
    }
}
