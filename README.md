# OSGi Container Maven Plugin

This repository contains a Maven plugin that:

1. Reads a JSON descriptor listing containers and their Maven bundle coordinates.
2. Resolves those artifacts into the Maven `target` directory.
3. Generates a `.bndrun` file and shells out to `bnd package` to create an executable jar.
4. Stages a build context directory containing the generated executable jar.
5. Builds an image from a `Containerfile`/`Dockerfile` using one of three backends:
   - `docker-http`
   - `podman-unix`
   - `buildah`
6. Creates a container from the built image, with optional startup.

The implementation stays close to plain Java:

- Maven Resolver is used only for artifact resolution inside the plugin.
- Jackson is used for JSON parsing.
- `ProcessBuilder` executes the `bnd` CLI from the machine path.
- `java.net.http.HttpClient` talks to Docker-compatible HTTP endpoints for the `docker-http` backend.
- A small Unix-socket HTTP client is used for Podman socket access on Java 11.
- `ProcessBuilder` is also used for the `buildah` backend and Podman container lifecycle commands in that mode.
- The HTTP backends write the Docker-compatible build context tarball with a small in-repo tar writer instead of another archive library.

## Expected JSON

```json
{
  "containers": [
    {
      "name": "orders",
      "artifacts": [
        "com.acme:orders-app:1.0.0",
        "com.acme:orders-api:1.0.0"
      ],
      "imageTag": "acme/orders:latest",
      "containerName": "orders",
      "environment": {
        "JAVA_OPTS": "-Xms256m -Xmx512m"
      },
      "startContainer": false
    }
  ]
}
```

Artifact entries can be either:

- A string coordinate such as `groupId:artifactId:version`
- An object with `groupId`, `artifactId`, `version`, and optional `classifier` / `extension`

## Containerfile expectation

The plugin always copies the generated executable jar into the Docker build context as `application.jar`. Your container file should therefore copy that file, for example:

```dockerfile
FROM eclipse-temurin:11-jre
WORKDIR /opt/app
COPY application.jar /opt/app/application.jar
ENTRYPOINT ["java", "-jar", "/opt/app/application.jar"]
```

## Example plugin configuration

```xml
<plugin>
    <groupId>com.example</groupId>
    <artifactId>osgi-container-maven-plugin</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <executions>
        <execution>
            <goals>
                <goal>build-containers</goal>
            </goals>
        </execution>
    </executions>
    <configuration>
        <descriptorFile>${project.basedir}/containers.json</descriptorFile>
        <containerFile>${project.basedir}/src/main/docker/Containerfile</containerFile>
        <containerEngine>podman-unix</containerEngine>
        <dockerHost>unix:///run/user/1000/podman/podman.sock</dockerHost>
        <dockerApiVersion>v1.40</dockerApiVersion>
        <frameworkCoordinate>org.apache.felix:org.apache.felix.framework:7.0.5</frameworkCoordinate>
        <runtimeExecutionEnvironment>JavaSE-11</runtimeExecutionEnvironment>
        <startContainers>false</startContainers>
    </configuration>
</plugin>
```

## Notes

- The project source is Java 11 compatible.
- The default backend is `podman-unix`.
- `bnd` must be available on the machine path.
- `containerEngine=docker-http` expects Docker-compatible HTTP over `http://`, `https://`, or `tcp://`.
- `containerEngine=podman-unix` expects a Podman-compatible `unix://` socket and defaults to Podman's Docker-compatibility API version `v1.40`.
- `containerEngine=buildah` uses `buildah bud` for image builds and `podman create/start` for container lifecycle.
- By default the plugin resolves only the artifacts explicitly listed in the JSON. Set `resolveTransitively=true` if you want Maven runtime dependency resolution as well.

## Reference material

- [Bnd launching and packaging](https://bnd.bndtools.org/chapters/300-launching.html)
- [Bnd instruction reference for `FILE;version=file`](https://bnd.bndtools.org/chapters/820-instructions.html)
- [Docker Engine API](https://docs.docker.com/reference/api/engine/)
