# Design Notes

## Purpose

This repository implements a Maven plugin that turns a JSON description of OSGi bundle sets into:

1. A resolved set of Maven artifacts in the build output directory.
2. An executable OSGi jar created with Bnd.
3. A Docker image built from a user-provided `Containerfile` or `Dockerfile`.
4. An optional created and started Docker container.

The implementation favors plain Java, explicit interfaces, and Maven-plugin-friendly logging.

## Requirements

### Functional requirements

The following requirements drove the implementation:

1. The plugin must be a Maven plugin, not a standalone application.
2. The plugin must read an input JSON file containing a list of containers.
3. Each container definition must contain a list of Maven artifacts.
4. The listed artifacts are assumed to be Bnd bundles and OSGi compatible.
5. The plugin must download the Maven artifacts into the build target area.
6. The plugin must create an executable jar from those artifacts.
7. Bnd tooling may be used for packaging, and Bnd is assumed to be available on the system path.
8. The plugin must use a container file to build a Docker image for the executable jar.
9. Docker image creation must use the Docker Engine REST API rather than shelling out to `docker build`.
10. The design should use as much plain Java as possible.
11. Using `ProcessBuilder` for local tooling is acceptable where it simplifies integration.
12. Responsibilities should be separated behind interfaces so individual parts can evolve independently.
13. Logging should use the Maven plugin logger and clearly describe what the plugin is doing.

### Non-functional requirements

The following design constraints also shaped the code:

1. Keep dependencies small and pragmatic.
2. Prefer JDK facilities over large helper libraries where feasible.
3. Make the Mojo thin and keep orchestration logic outside the plugin entry point.
4. Preserve testability by isolating I/O heavy behavior behind interfaces.
5. Make failures actionable by surfacing validation and integration errors clearly.

## Interpreted requirements and assumptions

Several details were not fully specified and had to be made concrete:

1. The JSON format was defined as a top-level `containers` array.
2. Artifact coordinates are accepted as either strings like `groupId:artifactId:version` or structured JSON objects.
3. A single plugin goal, `build-containers`, is used to execute the full workflow.
4. The plugin stages output under `${project.build.directory}/osgi-containers` by default.
5. The generated executable jar is always added to the Docker build context as `application.jar`.
6. The container file is user-supplied and responsible for copying and launching `application.jar`.
7. Apache Felix is used as the default OSGi framework coordinate because an executable jar needs a runtime framework in addition to the listed bundles.
8. Artifact transitive resolution is optional because the input artifacts are assumed to already be meaningful OSGi runtime bundles.
9. Docker container creation and startup are configurable, since some users may only want an image.

## Architecture

## Top-level flow

The implemented flow is:

1. Maven invokes the Mojo.
2. The Mojo builds `BuildExecutionOptions` from plugin configuration.
3. The descriptor JSON is parsed into a `ContainerSpec`.
4. Each container is processed independently.
5. Artifacts are resolved and copied into a container-specific staging directory.
6. A `.bndrun` file is generated using file-based bundle references.
7. `bnd package` is executed via `ProcessBuilder`.
8. A Docker build context tar archive is assembled in Java.
9. The Docker Engine API is called to build an image.
10. The Docker Engine API is optionally called to create and start a container.

## Main components

### Plugin entry point

- `BuildContainersMojo`

Responsibilities:

1. Read Maven parameters.
2. Validate top-level input file presence.
3. Construct service implementations.
4. Hand off execution to the orchestration service.
5. Report success and failure through Maven-friendly exceptions and logger output.

### Descriptor parsing

- `ContainerSpecReader`
- `JacksonContainerSpecReader`
- `ArtifactCoordinateDeserializer`

Responsibilities:

1. Parse the user JSON.
2. Support flexible artifact coordinate formats.
3. Validate required fields early.

### Artifact resolution

- `ArtifactResolver`
- `MavenArtifactResolver`

Responsibilities:

1. Resolve artifacts with Maven Resolver.
2. Copy resolved files into the plugin staging directory.
3. Support direct-only or transitive resolution.
4. Keep output deterministic per container build.

### Bnd packaging

- `ExecutableJarBuilder`
- `BndExecutableJarBuilder`
- `BndRunFileWriter`

Responsibilities:

1. Generate a `.bndrun` file.
2. Reference bundles and framework with `FILE;version=file` syntax.
3. Call `bnd package`.
4. Verify that an executable jar was actually produced.

### Docker integration

- `DockerClient`
- `HttpDockerClient`
- `DockerContextPreparer`
- `DockerBuildContextPreparer`
- `SimpleTarArchiveWriter`

Responsibilities:

1. Package the container file and executable jar into a tar build context.
2. Call Docker Engine endpoints for image build, container creation, and container start.
3. Avoid introducing the Docker CLI as a runtime dependency.

### Orchestration

- `ContainerBuilderService`
- `DefaultContainerBuilderService`

Responsibilities:

1. Coordinate all steps in order.
2. Build one working directory per container.
3. Apply container-level overrides.
4. Turn lower-level failures into contextual build errors.

## Why the design uses interfaces

The user explicitly asked for separation of functionality. The interface boundaries are intentionally placed at integration seams:

1. JSON reading can be replaced without changing orchestration.
2. Artifact resolution can be swapped if repository behavior changes.
3. Bnd execution can later move from CLI invocation to an embedded API if desired.
4. Docker transport can be replaced with another HTTP implementation or mocked in tests.
5. Docker build-context preparation can evolve independently if more files need to be staged later.
6. Process execution is isolated so command invocation can be tested without actually running tools.

## Findings and considerations

## 1. Executable OSGi jars require more than just the user bundles

A set of OSGi bundles alone is not enough to produce a runnable executable jar. A framework and launcher strategy are required. This is why the plugin introduces a configurable `frameworkCoordinate` and generates a `.bndrun` file with:

1. `-runfw`
2. `-runbundles`
3. `-runee`
4. `-runnoreferences`

Without that additional runtime context, packaging would be underspecified.

## 2. File-based Bnd references simplify staging

Using Bnd `FILE;version=file` references is a strong fit for a Maven plugin because the plugin already resolves artifacts to local files. This avoids:

1. Maintaining a separate Bnd workspace.
2. Requiring a Bnd repository configuration from the consuming project.
3. Coupling packaging to the user’s local IDE layout.

The tradeoff is that the plugin must stage files locally and write a generated `.bndrun`.

## 3. Calling the Docker REST API directly changes the shape of the implementation

Building through the Docker Engine API is very different from calling `docker build`. The plugin must:

1. Prepare a tar archive manually.
2. Set the correct content type.
3. Handle streamed JSON build output.
4. Construct request payloads for container creation.
5. Manage API endpoint construction and timeouts itself.

This design is faithful to the requirement, but it is more work than delegating to the Docker CLI.

## 4. Plain Java is practical, but only up to a point

The implementation stays mostly in plain Java, but two pragmatic libraries remain justified:

1. Jackson for JSON parsing.
2. Maven Resolver for artifact resolution.

These are specialized concerns where replacing them with homegrown code would add risk rather than reduce complexity. Everything else leans on:

1. `java.net.http.HttpClient`
2. `ProcessBuilder`
3. direct file I/O
4. a small tar writer

## 5. The `bnd` CLI is the cleanest integration point here

Bnd can package a `.bndrun` into an executable jar from the command line. Since the requirement explicitly allows `ProcessBuilder`, invoking `bnd package` is a good fit because it:

1. keeps the plugin implementation simpler,
2. avoids binding tightly to internal Bnd APIs,
3. matches the assumption that Bnd is installed on the path.

The tradeoff is environmental dependency:

1. `bnd` must actually be installed and reachable,
2. command invocation failures become part of plugin behavior,
3. output parsing is minimal compared with a fully embedded API approach.

## 6. Docker host handling needs explicit boundaries

The JDK HTTP client works naturally with HTTP and HTTPS endpoints. It does not directly handle Docker’s local socket transports such as:

1. `unix://`
2. `npipe://`

To keep the implementation plain Java and predictable, the plugin currently supports:

1. `http://`
2. `https://`
3. `tcp://` mapped to HTTP

This is an important operational limitation and should stay visible in the documentation.

## 7. The container file contract must be simple and explicit

The plugin adds the generated executable jar to the Docker build context as `application.jar`. This keeps the contract easy to understand:

1. the plugin controls the jar name in the build context,
2. the user controls the image layout and runtime command in the container file.

This design avoids trying to rewrite user Dockerfiles dynamically. The tradeoff is that the plugin does not currently inspect or validate whether the container file actually copies `application.jar`.

## 8. Container creation is a separate concern from image build

The original request asked for creating a Docker container, but in practice image build and container lifecycle are different concerns. The implementation separates them by allowing:

1. image build,
2. optional container creation,
3. optional container start.

This makes the plugin usable in more build pipelines and reduces surprising side effects.

## 9. Logging has to be layered

For Maven plugins, good logging is not only about messages but also about where they appear. The design uses:

1. info logs for high-level progress,
2. debug logs for process output and Docker stream output,
3. contextual exception messages for failures.

This keeps normal builds readable while still allowing detail during troubleshooting.

## 10. Container names need filesystem-safe staging

Each logical container gets its own work directory. Since container names can include characters that are awkward in file paths, the design sanitizes them for staging directories while preserving the logical container name for Docker-facing operations.

## 11. Transitive dependency resolution is a meaningful policy decision

OSGi packaging is sensitive to dependency boundaries. Automatically pulling full transitive runtime trees is not always desirable because:

1. it may include jars that are not meant to be runtime bundles,
2. it can blur the intended bundle set,
3. it may hide missing explicit runtime declarations.

This is why transitive resolution is opt-in instead of default.

## 12. Error handling must add context at every boundary

The plugin touches many systems:

1. filesystem,
2. JSON parsing,
3. Maven repositories,
4. external Bnd tooling,
5. Docker HTTP endpoints.

A low-level error message from any one of those layers is usually not enough. The design wraps exceptions with container-specific and phase-specific context so the build output tells the user which step failed.

## 13. The plugin is intentionally conservative about scope

The current implementation solves the requested workflow without expanding into a more general container platform. It does not currently try to:

1. manage image push,
2. stream container logs,
3. support advanced Docker host transports,
4. infer OSGi runtime wiring beyond the provided bundle list and framework,
5. validate bundle metadata deeply.

This keeps the first version understandable and easier to maintain.

## Key tradeoffs

## Chosen tradeoffs

1. Use Bnd CLI instead of embedded Bnd API.
2. Use Docker REST API instead of Docker CLI.
3. Use a generated `.bndrun` with file references instead of requiring a user-managed Bnd workspace.
4. Keep container build logic synchronous and sequential for clarity.
5. Prefer one complete goal over multiple fine-grained goals for the initial version.

## Tradeoffs accepted

1. More environmental requirements at runtime.
2. Less support for Docker local-socket setups.
3. Limited automatic validation of user container files.
4. Limited lifecycle control beyond build, create, and start.
5. Slightly more custom plumbing, such as the tar writer.

## Testing considerations

The test strategy focuses on boundaries that are most likely to regress:

1. JSON parsing and artifact coordinate flexibility.
2. `.bndrun` file generation.
3. Docker build-context tar generation.
4. service orchestration across interfaces.

Most integration-heavy behavior is abstracted behind interfaces so unit tests can verify control flow without needing:

1. live Maven repositories,
2. a real Bnd installation,
3. a running Docker daemon.

## Operational considerations

When using a plugin like this in a real project, the following environment requirements matter:

1. `bnd` must be installed and on `PATH`.
2. Docker Engine must be reachable over HTTP(S) or TCP.
3. The container file must expect `application.jar` in the Docker build context.
4. The listed Maven artifacts should be valid OSGi bundles.
5. The chosen framework coordinate should be compatible with the bundle set and Java execution environment.

## Known limitations of the current implementation

1. Docker `unix://` and `npipe://` transports are not supported.
2. The plugin does not inspect bundle manifests to verify OSGi metadata.
3. The plugin assumes the generated jar name in the build context is always `application.jar`.
4. The plugin does not currently expose advanced Docker build options such as build args, networking, cache controls, or platform selection.
5. The plugin does not currently expose advanced Bnd launch configuration beyond the generated defaults.
6. Local Maven verification could not be executed in this workspace because `mvn` was not installed on the path at implementation time.

## Future enhancements

Reasonable next steps, if the plugin needs to grow, would be:

1. Add support for Docker socket transports through a dedicated transport layer.
2. Allow extra files to be added to the Docker build context.
3. Support custom Bnd properties and richer `.bndrun` customization.
4. Add optional manifest inspection to fail fast on non-OSGi artifacts.
5. Expose Docker build args, labels, and platform controls more fully.
6. Split image build and container lifecycle into additional goals if users need finer pipeline control.
7. Add integration tests that run only when Bnd and Docker are available.

## References

The design was based on the requested behavior and the implementation choices in this repository, with supporting reference material from:

1. Bnd launching and packaging documentation.
2. Bnd instruction reference for file-based bundle and framework references.
3. Docker Engine API documentation.
