package com.example.osgicontainer.docker;

public final class DockerApiException extends Exception {

    public DockerApiException(String message) {
        super(message);
    }

    public DockerApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
