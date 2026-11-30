package io.github.manojshr.testcontainers.conductor;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Client for the Conductor metadata endpoints used by {@link ConductorContainer}.
 */
class ConductorApi {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final String serverUrl;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    /**
     * Creates a client for the given server.
     *
     * @param serverUrl the REST API base URL, for example {@code http://localhost:32768/api}
     */
    ConductorApi(String serverUrl) {
        this.serverUrl = serverUrl;
    }

    /**
     * Creates or updates the task definitions held by the given definition.
     * <p>
     * Uses {@code POST /metadata/taskdefs}.
     *
     * @param definition one task definition or a JSON array of them
     * @throws IllegalStateException if Conductor rejects the definition or cannot be reached
     */
    void registerTasks(Definition definition) {
        register("POST", "/metadata/taskdefs", "task", definition);
    }

    /**
     * Creates or updates the workflow definitions held by the given definition.
     * <p>
     * Uses {@code PUT /metadata/workflow}.
     *
     * @param definition one workflow definition or a JSON array of them
     * @throws IllegalStateException if Conductor rejects the definition or cannot be reached
     */
    void registerWorkflows(Definition definition) {
        register("PUT", "/metadata/workflow", "workflow", definition);
    }

    private void register(String method, String path, String kind, Definition definition) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(serverUrl + path))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(definition.asJsonArray()))
                .build();

        HttpResponse<String> response = send(request);
        if (!isSuccessful(response.statusCode())) {
            throw new IllegalStateException("Conductor rejected " + kind + " definition " + definition.source()
                    + " (HTTP " + response.statusCode() + "): " + response.body());
        }
    }

    private static boolean isSuccessful(int status) {
        return status >= 200 && status < 300;
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException("Could not reach Conductor at " + serverUrl, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while calling Conductor at " + serverUrl, e);
        }
    }
}
