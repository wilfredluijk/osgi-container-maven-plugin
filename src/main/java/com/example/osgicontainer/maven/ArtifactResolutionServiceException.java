package com.example.osgicontainer.maven;

public final class ArtifactResolutionServiceException extends Exception {

    public ArtifactResolutionServiceException(String message) {
        super(message);
    }

    public ArtifactResolutionServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
