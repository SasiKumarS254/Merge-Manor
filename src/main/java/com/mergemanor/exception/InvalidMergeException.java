package com.mergemanor.exception;

/**
 * Thrown when a merge is attempted between incompatible items.
 * Examples: different families, different tiers, or max-tier items.
 */
public class InvalidMergeException extends Exception {

    public InvalidMergeException(String message) {
        super(message);
    }

    public InvalidMergeException(String message, Throwable cause) {
        super(message, cause);
    }
}
