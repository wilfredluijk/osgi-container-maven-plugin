package com.example.osgicontainer.bnd;

import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.util.ProcessExecutionException;
import com.example.osgicontainer.util.ProcessRequest;
import com.example.osgicontainer.util.ProcessRunner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class BndExecutableJarBuilder implements ExecutableJarBuilder {

    private final ProcessRunner processRunner;
    private final BndRunFileWriter bndRunFileWriter;
    private final PluginLogger logger;

    public BndExecutableJarBuilder(
            ProcessRunner processRunner,
            BndRunFileWriter bndRunFileWriter,
            PluginLogger logger) {
        this.processRunner = processRunner;
        this.bndRunFileWriter = bndRunFileWriter;
        this.logger = logger;
    }

    @Override
    public Path buildExecutableJar(BndPackageRequest request) throws ExecutableJarBuildException {
        try {
            Files.createDirectories(request.workingDirectory());
            Path bndrunFile = bndRunFileWriter.write(request);
            logger.info("Packaging executable jar for container '" + request.containerName() + "' with Bnd");

            processRunner.run(new ProcessRequest(
                    List.of(request.bndCommand(), "package", bndrunFile.getFileName().toString()),
                    request.workingDirectory()));

            Path executableJar = request.workingDirectory().resolve(stripJarSuffix(request.executableJarName()) + ".jar");
            if (!Files.exists(executableJar)) {
                throw new ExecutableJarBuildException("Bnd completed but did not produce " + executableJar);
            }
            return executableJar;
        } catch (IOException e) {
            throw new ExecutableJarBuildException("Could not prepare the Bnd working directory", e);
        } catch (ProcessExecutionException e) {
            throw new ExecutableJarBuildException("Bnd packaging failed", e);
        }
    }

    private static String stripJarSuffix(String fileName) {
        if (fileName.endsWith(".jar")) {
            return fileName.substring(0, fileName.length() - 4);
        }
        return fileName;
    }
}
