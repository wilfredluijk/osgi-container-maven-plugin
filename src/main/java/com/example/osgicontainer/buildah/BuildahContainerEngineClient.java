package com.example.osgicontainer.buildah;

import com.example.osgicontainer.docker.DockerBuildRequest;
import com.example.osgicontainer.docker.DockerCreateRequest;
import com.example.osgicontainer.engine.ContainerEngineClient;
import com.example.osgicontainer.engine.ContainerEngineException;
import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.util.ProcessExecutionException;
import com.example.osgicontainer.util.ProcessRequest;
import com.example.osgicontainer.util.ProcessResult;
import com.example.osgicontainer.util.ProcessRunner;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BuildahContainerEngineClient implements ContainerEngineClient {

    private final ProcessRunner processRunner;
    private final PluginLogger logger;
    private final String buildahCommand;
    private final String podmanCommand;

    public BuildahContainerEngineClient(
            ProcessRunner processRunner,
            PluginLogger logger,
            String buildahCommand,
            String podmanCommand) {
        this.processRunner = processRunner;
        this.logger = logger;
        this.buildahCommand = buildahCommand;
        this.podmanCommand = podmanCommand;
    }

    @Override
    public void buildImage(DockerBuildRequest request) throws ContainerEngineException {
        List<String> command = new ArrayList<String>();
        command.add(buildahCommand);
        command.add("bud");
        command.add("--tag");
        command.add(request.imageTag());
        command.add("--file");
        command.add(request.dockerfileName());
        command.add(request.contextDirectory().toString());

        run(command, request.contextDirectory(), "Buildah image build failed");
    }

    @Override
    public String createContainer(DockerCreateRequest request) throws ContainerEngineException {
        List<String> command = new ArrayList<String>();
        command.add(podmanCommand);
        command.add("create");
        command.add("--name");
        command.add(request.containerName());
        addMapOptions(command, "--env", request.environment());
        addMapOptions(command, "--label", request.labels());
        command.add(request.imageTag());
        command.addAll(request.command());

        ProcessResult result = run(command, Path.of("."), "Podman container creation failed");
        for (int index = result.outputLines().size() - 1; index >= 0; index--) {
            String line = result.outputLines().get(index);
            if (line != null && !line.isBlank()) {
                return line.trim();
            }
        }
        throw new ContainerEngineException("Podman did not return a container id after creation");
    }

    @Override
    public void startContainer(String containerId) throws ContainerEngineException {
        run(List.of(podmanCommand, "start", containerId), Path.of("."), "Podman container start failed");
    }

    private ProcessResult run(List<String> command, Path workingDirectory, String message) throws ContainerEngineException {
        logger.info("Executing backend command: " + String.join(" ", command));
        try {
            return processRunner.run(new ProcessRequest(command, workingDirectory));
        } catch (ProcessExecutionException e) {
            throw new ContainerEngineException(message, e);
        }
    }

    private static void addMapOptions(List<String> command, String optionName, Map<String, String> values) {
        for (Map.Entry<String, String> entry : values.entrySet()) {
            command.add(optionName);
            command.add(entry.getKey() + "=" + entry.getValue());
        }
    }
}
