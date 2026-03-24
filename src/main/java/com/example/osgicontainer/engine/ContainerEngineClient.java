package com.example.osgicontainer.engine;

import com.example.osgicontainer.docker.DockerBuildRequest;
import com.example.osgicontainer.docker.DockerCreateRequest;

public interface ContainerEngineClient {

    void buildImage(DockerBuildRequest request) throws ContainerEngineException;

    String createContainer(DockerCreateRequest request) throws ContainerEngineException;

    void startContainer(String containerId) throws ContainerEngineException;
}
