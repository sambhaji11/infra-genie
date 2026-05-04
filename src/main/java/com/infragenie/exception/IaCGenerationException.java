package com.infragenie.exception;

public class IaCGenerationException extends RuntimeException {
    public IaCGenerationException(String message) {
        super(message);
    }

    public IaCGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}

