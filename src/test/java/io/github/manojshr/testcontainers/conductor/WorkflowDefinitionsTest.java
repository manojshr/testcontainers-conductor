package io.github.manojshr.testcontainers.conductor;

import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
class WorkflowDefinitionsTest {

    private static final String IMAGE = "conductoross/conductor:3.34.5";

    @Container
    static final ConductorContainer conductor = new ConductorContainer(IMAGE)
            .withWorkflowDefinitions("workflows/fan-out-workflow.json")
            .withWorkflowDefinitions("workflows/item-workflow.json", "workflows/notification-workflows.json");

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void registersDefinitionsOnStartup() throws Exception {
        assertThat(statusOf("/metadata/workflow/fan-out-workflow")).isEqualTo(200);
        assertThat(statusOf("/metadata/workflow/item-workflow")).isEqualTo(200);
    }

    @Test
    void registersEveryWorkflowFromAFileHoldingAList() throws Exception {
        assertThat(statusOf("/metadata/workflow/email-workflow")).isEqualTo(200);
        assertThat(statusOf("/metadata/workflow/sms-workflow")).isEqualTo(200);
    }

    @Test
    void registeringTheSameDefinitionAgainIsHarmless() throws Exception {
        ConductorApi api = new ConductorApi(conductor.getServerUrl());

        assertThatCode(() -> api.registerWorkflows(Definition.fromClasspath("workflows/fan-out-workflow.json")))
                .doesNotThrowAnyException();
        assertThat(statusOf("/metadata/workflow/fan-out-workflow")).isEqualTo(200);
    }

    @Test
    void registeringTheSameNameAndVersionAgainUpdatesIt() throws Exception {
        ConductorApi api = new ConductorApi(conductor.getServerUrl());

        api.registerWorkflows(workflowWithDescription("first"));
        api.registerWorkflows(workflowWithDescription("second"));

        assertThat(bodyOf("/metadata/workflow/updatable-workflow?version=1")).contains("\"description\":\"second\"");
    }

    @Test
    void missingFileFailsBeforeAnythingStarts() {
        assertThatThrownBy(() -> new ConductorContainer(IMAGE).withWorkflowDefinitions("workflows/missing.json"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("workflows/missing.json");
    }

    @Test
    void invalidDefinitionFailsTheStartup() {
        try (ConductorContainer broken = new ConductorContainer(IMAGE)
                .withWorkflowDefinitions("workflows/invalid-workflow.json")) {

            assertThatThrownBy(broken::start)
                    .hasStackTraceContaining("Conductor rejected workflow definition workflows/invalid-workflow.json");
        }
    }

    private static Definition workflowWithDescription(String description) {
        return new Definition("inline", "{\"name\":\"updatable-workflow\",\"version\":1,\"description\":\""
                + description + "\",\"tasks\":[{\"name\":\"t\",\"taskReferenceName\":\"t\",\"type\":\"SIMPLE\"}]}");
    }

    private int statusOf(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(conductor.getServerUrl() + path)).GET().build();
        return http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private String bodyOf(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(conductor.getServerUrl() + path)).GET().build();
        return http.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }
}
