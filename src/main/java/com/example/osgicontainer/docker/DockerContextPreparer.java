package com.example.osgicontainer.docker;

import java.io.IOException;
import java.nio.file.Path;

public interface DockerContextPreparer {

    Path prepare(DockerBuildContextRequest request) throws IOException;
}
