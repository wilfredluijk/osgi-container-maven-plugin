package com.example.osgicontainer.bnd;

public final class ExecutableJarBuildException extends Exception {

    public ExecutableJarBuildException(String message) {
        super(message);
    }

    public ExecutableJarBuildException(String message, Throwable cause) {
        super(message, cause);
    }
}
