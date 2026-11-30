package io.github.manojshr.testcontainers.conductor;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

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
     * Returns the base URL of the Conductor REST API.
     * <p>
     * For example {@code http://localhost:32768/api}.
     *
     * @return the REST API base URL
     */
    public String getServerUrl() {
        return "http://" + getHost() + ":" + getMappedPort(CONDUCTOR_PORT) + "/api";
    }
}
