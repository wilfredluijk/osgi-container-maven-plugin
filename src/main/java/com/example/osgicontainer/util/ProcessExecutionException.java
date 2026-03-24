package com.example.osgicontainer.util;

public final class ProcessExecutionException extends Exception {

    public ProcessExecutionException(String message) {
        super(message);
    }

    public ProcessExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
