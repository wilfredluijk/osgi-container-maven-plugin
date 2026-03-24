# OSGi Container Maven Plugin

This repository contains a Maven plugin that:

1. Reads a JSON descriptor listing containers and their Maven bundle coordinates.
2. Resolves those artifacts into the Maven `target` directory.
3. Generates a `.bndrun` file and shells out to `bnd package` to create an executable jar.
4. Builds a Docker image from a `Containerfile`/`Dockerfile` by calling the Docker Engine HTTP API directly.
5. Creates a Docker container from the built image, with optional startup.

The implementation stays close to plain Java:

- Maven Resolver is used only for artifact resolution inside the plugin.
- Jackson is used for JSON parsing.
- `ProcessBuilder` executes the `bnd` CLI from the machine path.
- `java.net.http.HttpClient` talks to the Docker Engine API.
- The Docker build context tarball is written with a small in-repo tar writer instead of another archive library.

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
FROM eclipse-temurin:17-jre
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
        <dockerHost>http://localhost:2375</dockerHost>
        <dockerApiVersion>v1.43</dockerApiVersion>
        <frameworkCoordinate>org.apache.felix:org.apache.felix.framework:7.0.5</frameworkCoordinate>
        <runtimeExecutionEnvironment>JavaSE-17</runtimeExecutionEnvironment>
        <startContainers>false</startContainers>
    </configuration>
</plugin>
```

## Notes

- `bnd` must be available on the machine path.
- The Docker daemon must be reachable over HTTP(S) or `tcp://...`. This plain-Java implementation intentionally does not add special socket transports for `unix://` or `npipe://`.
- By default the plugin resolves only the artifacts explicitly listed in the JSON. Set `resolveTransitively=true` if you want Maven runtime dependency resolution as well.

## Reference material

- [Bnd launching and packaging](https://bnd.bndtools.org/chapters/300-launching.html)
- [Bnd instruction reference for `FILE;version=file`](https://bnd.bndtools.org/chapters/820-instructions.html)
- [Docker Engine API](https://docs.docker.com/reference/api/engine/)
