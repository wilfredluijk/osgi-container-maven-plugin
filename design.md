# Design Notes

## Goal

This plugin turns a JSON description of OSGi bundle sets into:

1. resolved Maven artifacts in the build output,
2. an executable OSGi jar packaged with Bnd,
3. a staged image build context,
4. a built container image,
5. an optional created and started container.

The implementation is now Java 11 compatible and supports multiple container backends:

1. `docker-http`
2. `podman-unix`
3. `buildah`

The default backend is `podman-unix`.

## Requirements

The following requirements drove the implementation:

1. The solution must be a Maven plugin.
2. It must read a JSON file describing containers and their bundle artifacts.
3. The listed Maven artifacts are assumed to be OSGi-compatible Bnd bundles.
4. Artifacts must be resolved into the build target area.
5. The plugin must package those artifacts into an executable jar.
6. Bnd tooling may be invoked from the system path.
7. A user-provided `Containerfile` or `Dockerfile` must be used for image creation.
8. Docker Engine REST support must remain available.
9. Podman should be treated as the preferred engine.
10. Podman Unix-socket transport must be supported.
11. Buildah must be supported as an alternative image builder.
12. The active backend must be configurable.
13. Functionality should be separated behind interfaces.
14. Logging should flow through the Maven plugin logger.
15. The codebase should be Java 11 compatible.

## High-level flow

For each configured container, the plugin does the following:

1. Read and validate the descriptor.
2. Resolve the listed Maven artifacts.
3. Resolve the configured OSGi framework artifact.
4. Generate a `.bndrun` file using file-based bundle references.
5. Run `bnd package` to create the executable jar.
6. Stage a build context directory containing:
   - the chosen container file
   - the generated executable jar as `application.jar`
7. Hand the staged context to the selected container backend.
8. Optionally create and start a container from the built image.

## Main components

### Plugin entry point

- `BuildContainersMojo`

Responsibilities:

1. Read Maven parameters.
2. Build `BuildExecutionOptions`.
3. Select the active backend.
4. Wire services together.
5. Convert failures into Maven-friendly errors.

### Descriptor and model layer

- `ContainerSpecReader`
- `JacksonContainerSpecReader`
- `ArtifactCoordinateDeserializer`
- model classes in `model`

Responsibilities:

1. Parse JSON.
2. Normalize artifact coordinate forms.
3. Validate required fields early.

### Artifact resolution

- `ArtifactResolver`
- `MavenArtifactResolver`

Responsibilities:

1. Resolve bundle artifacts.
2. Copy them into the container-specific working directory.
3. Optionally resolve transitively.

### Bnd packaging

- `ExecutableJarBuilder`
- `BndExecutableJarBuilder`
- `BndRunFileWriter`

Responsibilities:

1. Generate file-based `.bndrun` input.
2. Execute `bnd package`.
3. Verify that the executable jar exists afterward.

### Build-context preparation

- `DockerContextPreparer`
- `DockerBuildContextPreparer`

Responsibilities:

1. Create a backend-neutral context directory.
2. Copy the container file into that directory.
3. Copy the executable jar into that directory as `application.jar`.

### Container backend layer

- `ContainerEngineClient`
- `ContainerEngineType`
- `HttpDockerClient`
- `PodmanUnixSocketDockerClient`
- `BuildahContainerEngineClient`

Responsibilities:

1. Build an image from the staged context.
2. Create a container from the image when requested.
3. Start the container when requested.

## Backend behavior

### `docker-http`

This backend keeps the original Docker-compatible HTTP path.

How it works:

1. The staged context directory is converted to a tar archive.
2. The plugin calls Docker-compatible HTTP endpoints such as `/build`, `/containers/create`, and `/start`.
3. Transport uses `java.net.http.HttpClient`.

Good fit:

1. Docker daemons exposed over `http://`, `https://`, or `tcp://`
2. Podman setups that deliberately expose a TCP HTTP service

### `podman-unix`

This backend targets Podman through its Docker-compatibility API over a Unix socket.

How it works:

1. The staged context directory is converted to a tar archive.
2. Requests are sent to the Podman Docker-compatible API over `unix://...`.
3. Because Java 11 does not provide standard Unix-socket HTTP support, the plugin uses `junixsocket` plus a small internal HTTP/1.1 client.

Why this path exists:

1. Podman commonly exposes a Unix socket rather than a TCP listener.
2. The original Docker-compatible HTTP approach remains useful.
3. Java 11 compatibility and Podman socket support can coexist with a dedicated transport.

### `buildah`

This backend uses CLI tools instead of HTTP.

How it works:

1. The staged context directory is passed directly to `buildah bud`.
2. Container lifecycle operations use `podman create` and `podman start`.

Why this split was chosen:

1. Buildah is an image builder, not the best fit for runtime container lifecycle.
2. Podman and Buildah are commonly installed together and share image storage.
3. This keeps the behavior practical in Podman-first environments.

## Why the code is structured around interfaces

The main seams are interface-based because the task spans several external systems:

1. Maven repositories
2. Bnd tooling
3. filesystem staging
4. HTTP-based container APIs
5. CLI-based container tools

This separation makes it easier to:

1. test orchestration without live infrastructure,
2. add new backends later,
3. replace transport details without rewriting the service layer,
4. keep the Mojo itself thin.

## Findings and considerations

## 1. Java 11 compatibility affects transport design

Java 11 supports `java.net.http.HttpClient`, but it does not provide a standard Unix-domain-socket HTTP client. That means Podman socket support requires one of these approaches:

1. shell out to another tool,
2. add a Unix-socket library,
3. drop Java 11 compatibility.

The chosen design keeps Java 11 and uses `junixsocket` only where the JDK falls short.

## 2. A build context directory is a better internal boundary than an archive

The plugin now stages a directory first and lets each backend consume it in its own way:

1. HTTP backends tar it
2. Buildah uses it directly

This avoids baking Docker-specific archive behavior into the service layer.

## 3. Executable OSGi packaging needs explicit runtime assumptions

A list of bundles is not enough to make a runnable application. The plugin therefore also needs:

1. an OSGi framework coordinate,
2. a generated `.bndrun`,
3. a chosen execution environment such as `JavaSE-11`.

## 4. Buildah is best treated as a build backend, not a full runtime backend

Buildah is excellent for image creation, but container lifecycle is more naturally handled by Podman. Using Buildah for the build step and Podman for `create/start` keeps each tool in the role it is best suited for.

## 5. Docker-compatible HTTP remains valuable

Even with Podman preferred, the HTTP path is still useful because:

1. some environments still use Docker,
2. some Podman setups expose TCP HTTP endpoints,
3. the original requirement explicitly asked for Docker Engine API support.

## 6. Clear logging matters more with multi-backend behavior

The plugin now has several execution modes, so logs need to tell the user:

1. which backend is active,
2. which external command or API step is running,
3. which container definition failed.

## 7. Container build and container runtime are related but distinct

The plugin treats them as a single workflow for convenience, but internally they remain separate concerns:

1. build an image,
2. optionally create a container,
3. optionally start it.

That separation is important for future extensibility.

## Tradeoffs

Chosen tradeoffs:

1. Prefer Java 11 compatibility over using newer JDK transport features.
2. Keep Docker-compatible HTTP support even though Podman is preferred.
3. Use a small extra dependency for Unix sockets instead of forcing all socket work through external commands.
4. Use Buildah only for image build and Podman for lifecycle when `buildah` is selected.
5. Keep the plugin synchronous and per-container for clarity.

Accepted limitations:

1. `npipe://` is still unsupported.
2. Advanced Docker/Buildah build options are not fully exposed.
3. The plugin always stages the generated jar as `application.jar`.
4. Bundle metadata is not deeply inspected beyond normal artifact resolution assumptions.

## Operational notes

Real-world use depends on the selected backend:

### For `docker-http`

1. A Docker-compatible service must be reachable over HTTP(S) or TCP.

### For `podman-unix`

1. Podman must expose a Unix socket.
2. The configured `dockerHost` should be `unix://...`.
3. The Docker-compatible API version should usually be `v1.40`.

### For `buildah`

1. `buildah` must be on `PATH`.
2. `podman` must also be on `PATH` if container creation or startup is enabled.

### For all modes

1. `bnd` must be on `PATH`.
2. The container file must copy `application.jar`.
3. The listed artifacts should be valid OSGi runtime bundles.

## Testing strategy

The current tests focus on:

1. descriptor parsing,
2. `.bndrun` generation,
3. build-context staging,
4. service orchestration through interfaces.

This keeps unit tests useful even without:

1. Maven available locally,
2. a running Docker daemon,
3. a Podman socket,
4. Buildah installed.

## Known limitations

1. Local Maven verification could not be run in this workspace because `mvn` was not available on the path during implementation.
2. Windows named-pipe transport is not implemented.
3. The plugin does not yet expose richer backend-specific build options.
4. Full integration coverage still requires environments that provide Bnd and the chosen container backend.

## References

The design and implementation were guided by:

1. Bnd launching and packaging documentation
2. Bnd instruction reference for file-based bundle references
3. Docker Engine API documentation
4. Podman system service and Docker-compatibility documentation
5. Buildah build documentation
