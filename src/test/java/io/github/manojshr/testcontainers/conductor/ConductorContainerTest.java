package io.github.manojshr.testcontainers.conductor;

import io.github.manojshr.testcontainers.conductor.support.TestHttpClient;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConductorContainerTest {

    static final ConductorContainer conductor = new ConductorContainer("conductoross/conductor:3.34.5");

    @BeforeAll
    static void startConductor() {
        conductor.start();
    }

    @AfterAll
    static void stopConductor() {
        conductor.stop();
    }

    @Test
    void serverUrlPointsToTheRestApi() {
        HttpResponse<String> response = TestHttpClient.get(conductor.getServerUrl() + "/metadata/workflow");

        assertThat(conductor.getServerUrl()).endsWith("/api");
        assertThat(response.statusCode()).isEqualTo(200);
    }

    @Test
    void webUiIsNotServed() {
        HttpResponse<String> response = TestHttpClient.get("http://" + conductor.getHost() + ":" + conductor.getMappedPort(8080) + "/");

        assertThat(response.statusCode()).isNotEqualTo(200);
        assertThat(response.body()).doesNotContain("Conductor UI");
    }

    @Test
    void rejectsAnUnrelatedImage() {
        assertThatThrownBy(() -> new ConductorContainer("postgres:16"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("conductoross/conductor");
    }
}
