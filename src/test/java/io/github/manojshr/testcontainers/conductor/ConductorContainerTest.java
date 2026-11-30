package io.github.manojshr.testcontainers.conductor;

import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
class ConductorContainerTest {

    private static final String IMAGE = "conductoross/conductor:3.34.5";

    @Container
    static final ConductorContainer conductor = new ConductorContainer(IMAGE);

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void serverUrlPointsToTheRestApi() throws Exception {
        HttpResponse<String> response = get(conductor.getServerUrl() + "/metadata/workflow");

        assertThat(conductor.getServerUrl()).endsWith("/api");
        assertThat(response.statusCode()).isEqualTo(200);
    }

    @Test
    void webUiIsNotServed() throws Exception {
        String root = "http://" + conductor.getHost() + ":" + conductor.getMappedPort(8080) + "/";

        HttpResponse<String> response = get(root);

        assertThat(response.statusCode()).isNotEqualTo(200);
        assertThat(response.body()).doesNotContain("Conductor UI");
    }

    @Test
    void defaultsAcceptWhatTheStricterPropertiesReject() {
        ConductorApi api = new ConductorApi(conductor.getServerUrl());

        api.registerWorkflows(new Definition("inline", "{\"name\":\"bad name!\",\"version\":1,"
                + "\"tasks\":[{\"name\":\"t\",\"taskReferenceName\":\"t\",\"type\":\"SIMPLE\"}]}"));
        api.registerTasks(new Definition("inline", "{\"name\":\"no_owner\","
                + "\"timeoutSeconds\":60,\"responseTimeoutSeconds\":30}"));
    }

    @Test
    void rejectsAnUnrelatedImage() {
        assertThatThrownBy(() -> new ConductorContainer("postgres:16"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("conductoross/conductor");
    }

    private HttpResponse<String> get(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
