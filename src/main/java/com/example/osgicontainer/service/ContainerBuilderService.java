package com.example.osgicontainer.service;

import com.example.osgicontainer.config.BuildExecutionOptions;
import com.example.osgicontainer.model.ContainerBuildResult;

import java.util.List;

public interface ContainerBuilderService {

    List<ContainerBuildResult> buildContainers(BuildExecutionOptions options) throws ContainerBuildServiceException;
}
