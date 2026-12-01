package io.github.manojshr.testcontainers.conductor;

import io.github.manojshr.testcontainers.conductor.support.TestHttpClient;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkflowDefinitionsTest {

    private static final String IMAGE = "conductoross/conductor:3.34.5";

    static final ConductorContainer conductor = new ConductorContainer(IMAGE)
            .withWorkflowDefinitions("workflows/fan-out-workflow.json")
            .withWorkflowDefinitions("workflows/item-workflow.json", "workflows/notification-workflows.json");

    @BeforeAll
    static void startConductor() {
        conductor.start();
    }

    @AfterAll
    static void stopConductor() {
        conductor.stop();
    }

    @Test
    void registersDefinitionsOnStartup() {
        assertThat(TestHttpClient.get(workflowUrl("fan-out-workflow")).statusCode()).isEqualTo(200);
        assertThat(TestHttpClient.get(workflowUrl("item-workflow")).statusCode()).isEqualTo(200);
    }

    @Test
    void registersEveryWorkflowFromAFileHoldingAList() {
        assertThat(TestHttpClient.get(workflowUrl("email-workflow")).statusCode()).isEqualTo(200);
        assertThat(TestHttpClient.get(workflowUrl("sms-workflow")).statusCode()).isEqualTo(200);
    }

    @Test
    void registeringTheSameDefinitionAgainIsHarmless() {
        ConductorApi api = new ConductorApi(conductor.getServerUrl());

        assertThatCode(() -> api.registerWorkflows(Definition.fromClasspath("workflows/fan-out-workflow.json")))
                .doesNotThrowAnyException();
    }

    @Test
    void registeringTheSameNameAndVersionAgainUpdatesIt() {
        ConductorApi api = new ConductorApi(conductor.getServerUrl());

        api.registerWorkflows(workflowWithDescription("first"));
        api.registerWorkflows(workflowWithDescription("second"));

        assertThat(TestHttpClient.get(workflowUrl("updatable-workflow")).body()).contains("\"description\":\"second\"");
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

    private static String workflowUrl(String name) {
        return conductor.getServerUrl() + "/metadata/workflow/" + name;
    }

    private static Definition workflowWithDescription(String description) {
        return new Definition("inline", "{\"name\":\"updatable-workflow\",\"version\":1,\"description\":\""
                + description + "\",\"tasks\":[{\"name\":\"t\",\"taskReferenceName\":\"t\",\"type\":\"SIMPLE\"}]}");
    }
}
