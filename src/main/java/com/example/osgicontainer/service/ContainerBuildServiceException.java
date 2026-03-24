package com.example.osgicontainer.service;

public final class ContainerBuildServiceException extends Exception {

    public ContainerBuildServiceException(String message) {
        super(message);
    }

    public ContainerBuildServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
