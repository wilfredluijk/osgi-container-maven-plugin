package com.example.osgicontainer.json;

import com.example.osgicontainer.model.ContainerSpec;

import java.io.IOException;
import java.nio.file.Path;

public interface ContainerSpecReader {

    ContainerSpec read(Path descriptorFile) throws IOException;
}
