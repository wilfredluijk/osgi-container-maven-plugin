package com.example.osgicontainer.bnd;

import com.example.osgicontainer.model.ResolvedArtifact;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class BndRunFileWriter {

    public Path write(BndPackageRequest request) throws IOException {
        String baseName = stripJarSuffix(request.executableJarName());
        Path bndrunFile = request.workingDirectory().resolve(baseName + ".bndrun");

        List<String> lines = new ArrayList<>();
        lines.add("-runfw: " + relativePath(request.workingDirectory(), request.framework().file()) + ";version=file");
        lines.add("-runee: " + request.runtimeExecutionEnvironment());
        lines.add("-runnoreferences: true");
        lines.add("-runproperties: org.osgi.framework.storage.clean=onFirstInit");
        lines.add("-runbundles: \\");

        List<ResolvedArtifact> bundles = request.bundles();
        for (int index = 0; index < bundles.size(); index++) {
            ResolvedArtifact bundle = bundles.get(index);
            String suffix = index + 1 == bundles.size() ? "" : ",\\";
            lines.add("    " + relativePath(request.workingDirectory(), bundle.file()) + ";version=file" + suffix);
        }

        Files.writeString(bndrunFile, String.join(System.lineSeparator(), lines) + System.lineSeparator());
        return bndrunFile;
    }

    private static String relativePath(Path workingDirectory, Path artifactPath) {
        return workingDirectory.relativize(artifactPath).toString().replace('\\', '/');
    }

    private static String stripJarSuffix(String fileName) {
        if (fileName.endsWith(".jar")) {
            return fileName.substring(0, fileName.length() - 4);
        }
        return fileName;
    }
}
