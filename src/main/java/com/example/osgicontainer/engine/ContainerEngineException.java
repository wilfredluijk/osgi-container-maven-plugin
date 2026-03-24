package com.example.osgicontainer.engine;

public final class ContainerEngineException extends Exception {

    public ContainerEngineException(String message) {
        super(message);
    }

    public ContainerEngineException(String message, Throwable cause) {
        super(message, cause);
    }
}
