package com.mergemanor.exception;

/**
 * Thrown when the game state is invalid or inconsistent.
 * Examples: undo with empty history, loading a corrupted save.
 */
public class GameStateException extends Exception {

    public GameStateException(String message) {
        super(message);
    }

    public GameStateException(String message, Throwable cause) {
        super(message, cause);
    }
}
