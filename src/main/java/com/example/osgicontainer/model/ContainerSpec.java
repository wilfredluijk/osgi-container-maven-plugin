package com.example.osgicontainer.model;

import java.util.ArrayList;
import java.util.List;

public final class ContainerSpec {

    private List<ContainerDescriptor> containers = new ArrayList<>();

    public void validate() {
        if (containers == null || containers.isEmpty()) {
            throw new IllegalArgumentException("The descriptor must contain at least one container");
        }
        for (ContainerDescriptor container : containers) {
            container.validate();
        }
    }

    public List<ContainerDescriptor> getContainers() {
        return containers == null ? List.of() : List.copyOf(containers);
    }

    public void setContainers(List<ContainerDescriptor> containers) {
        this.containers = containers;
    }
}
