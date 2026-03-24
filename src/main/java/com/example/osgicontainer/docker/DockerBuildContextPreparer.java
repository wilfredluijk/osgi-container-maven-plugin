package com.example.osgicontainer.docker;

import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.util.SimpleTarArchiveWriter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class DockerBuildContextPreparer implements DockerContextPreparer {

    private final SimpleTarArchiveWriter tarArchiveWriter;
    private final PluginLogger logger;

    public DockerBuildContextPreparer(SimpleTarArchiveWriter tarArchiveWriter, PluginLogger logger) {
        this.tarArchiveWriter = tarArchiveWriter;
        this.logger = logger;
    }

    @Override
    public Path prepare(DockerBuildContextRequest request) throws DockerApiException {
        Map<String, Path> entries = new LinkedHashMap<>();
        entries.put(request.dockerfileName(), request.containerFile());
        entries.put(request.executableJarEntryName(), request.executableJar());

        try {
            Path parent = request.archiveFile().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            tarArchiveWriter.write(request.archiveFile(), entries);
            logger.debug("Prepared Docker build context at " + request.archiveFile());
            return request.archiveFile();
        } catch (IOException e) {
            throw new DockerApiException("Could not prepare the Docker build context archive", e);
        }
    }
}
