package com.example.osgicontainer.docker;

import com.example.osgicontainer.logging.PluginLogger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class DockerBuildContextPreparer implements DockerContextPreparer {

    private final PluginLogger logger;

    public DockerBuildContextPreparer(PluginLogger logger) {
        this.logger = logger;
    }

    @Override
    public Path prepare(DockerBuildContextRequest request) throws IOException {
        Files.createDirectories(request.contextDirectory());
        Files.copy(
                request.containerFile(),
                request.contextDirectory().resolve(request.dockerfileName()),
                StandardCopyOption.REPLACE_EXISTING);
        Files.copy(
                request.executableJar(),
                request.contextDirectory().resolve(request.executableJarEntryName()),
                StandardCopyOption.REPLACE_EXISTING);
        logger.debug("Prepared build context directory at " + request.contextDirectory());
        return request.contextDirectory();
    }
}
