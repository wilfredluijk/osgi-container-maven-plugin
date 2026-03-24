package com.example.osgicontainer.docker;

import java.nio.file.Path;

public interface DockerContextPreparer {

    Path prepare(DockerBuildContextRequest request) throws DockerApiException;
}
