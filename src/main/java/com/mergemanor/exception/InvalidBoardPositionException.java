package com.mergemanor.exception;

/**
 * Thrown when an operation targets an invalid board position (out of bounds or null).
 */
public class InvalidBoardPositionException extends RuntimeException {

    public InvalidBoardPositionException(String message) {
        super(message);
    }
}
