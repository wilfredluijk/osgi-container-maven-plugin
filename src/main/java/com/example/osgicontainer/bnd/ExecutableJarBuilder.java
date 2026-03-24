package com.example.osgicontainer.bnd;

import java.nio.file.Path;

public interface ExecutableJarBuilder {

    Path buildExecutableJar(BndPackageRequest request) throws ExecutableJarBuildException;
}
