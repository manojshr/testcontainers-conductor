package io.github.manojshr.testcontainers.conductor;

import com.github.dockerjava.api.command.InspectContainerResponse;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

import java.util.ArrayList;
import java.util.List;

/**
 * Testcontainers implementation for Conductor OSS.
 * <p>
 * Supported image: {@code conductoross/conductor}
 * <p>
 * Exposed port: 8080 (REST API). The web UI bundled in the image is not served.
 */
public class ConductorContainer extends GenericContainer<ConductorContainer> {

    private static final DockerImageName DEFAULT_IMAGE_NAME = DockerImageName.parse("conductoross/conductor");

    private static final int CONDUCTOR_PORT = 8080;

    private final List<Definition> taskDefinitions = new ArrayList<>();

    private final List<Definition> workflowDefinitions = new ArrayList<>();

    /**
     * Creates a container for the given Conductor image.
     *
     * @param dockerImageName the image name, for example {@code conductoross/conductor:3.34.5}
     * @throws IllegalStateException if the image is not compatible with {@code conductoross/conductor}
     */
    public ConductorContainer(String dockerImageName) {
        this(DockerImageName.parse(dockerImageName));
    }

    /**
     * Creates a container for the given Conductor image.
     *
     * @param dockerImageName the image name
     * @throws IllegalStateException if the image is not compatible with {@code conductoross/conductor}
     */
    public ConductorContainer(DockerImageName dockerImageName) {
        super(dockerImageName);
        dockerImageName.assertCompatibleWith(DEFAULT_IMAGE_NAME);

        addExposedPort(CONDUCTOR_PORT);
        addEnv("SPRING_WEB_RESOURCES_ADD_MAPPINGS", "false");
        setWaitStrategy(Wait.forHttp("/actuator/health").forPort(CONDUCTOR_PORT).forStatusCode(200));
    }

    /**
     * Adds task definitions to register once the server is ready.
     * <p>
     * Task definitions are registered before workflow definitions. Each file may hold a single
     * definition or a JSON array of definitions. Existing definitions with the same name are updated.
     *
     * @param classpathResources paths of JSON files on the classpath
     * @return this container
     * @throws IllegalArgumentException if a file cannot be found on the classpath
     */
    public ConductorContainer withTaskDefinitions(String... classpathResources) {
        for (String resource : classpathResources) {
            taskDefinitions.add(Definition.fromClasspath(resource));
        }
        return self();
    }

    /**
     * Adds workflow definitions to register once the server is ready.
     * <p>
     * Definitions are registered in the order given. Each file may hold a single definition or a
     * JSON array of definitions. Existing definitions with the same name and version are updated.
     *
     * @param classpathResources paths of JSON files on the classpath
     * @return this container
     * @throws IllegalArgumentException if a file cannot be found on the classpath
     */
    public ConductorContainer withWorkflowDefinitions(String... classpathResources) {
        for (String resource : classpathResources) {
            workflowDefinitions.add(Definition.fromClasspath(resource));
        }
        return self();
    }

    /**
     * Returns the base URL of the Conductor REST API.
     * <p>
     * For example {@code http://localhost:32768/api}.
     *
     * @return the REST API base URL
     */
    public String getServerUrl() {
        return "http://" + getHost() + ":" + getMappedPort(CONDUCTOR_PORT) + "/api";
    }

    @Override
    protected void containerIsStarted(InspectContainerResponse containerInfo) {
        ConductorApi api = new ConductorApi(getServerUrl());
        taskDefinitions.forEach(api::registerTasks);
        workflowDefinitions.forEach(api::registerWorkflows);
    }
}
