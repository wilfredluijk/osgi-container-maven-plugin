package com.example.osgicontainer.docker;

public interface DockerClient {

    void buildImage(DockerBuildRequest request) throws DockerApiException;

    String createContainer(DockerCreateRequest request) throws DockerApiException;

    void startContainer(String containerId) throws DockerApiException;
}
