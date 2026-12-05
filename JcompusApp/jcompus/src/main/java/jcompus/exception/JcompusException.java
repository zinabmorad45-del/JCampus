package jcompus.exception;

public class JcompusException extends Exception {
    public JcompusException(String message) {
        super(message);
    }

    public JcompusException(String message, Throwable cause) {
        super(message, cause);
    }
}