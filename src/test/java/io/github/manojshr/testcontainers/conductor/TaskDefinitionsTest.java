package io.github.manojshr.testcontainers.conductor;

import io.github.manojshr.testcontainers.conductor.support.TestHttpClient;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskDefinitionsTest {

    private static final String IMAGE = "conductoross/conductor:3.34.5";

    static final ConductorContainer conductor = new ConductorContainer(IMAGE)
            .withWorkflowDefinitions("workflows/fan-out-workflow.json", "workflows/item-workflow.json")
            .withTaskDefinitions("tasks/fan-out-tasks.json", "tasks/send-email-task.json");

    @BeforeAll
    static void startConductor() {
        conductor.start();
    }

    @AfterAll
    static void stopConductor() {
        conductor.stop();
    }

    @Test
    void registersEveryTaskFromAFileHoldingAList() {
        HttpResponse<String> prepareItems = TestHttpClient.get(taskUrl("prepare_items"));

        assertThat(prepareItems.statusCode()).isEqualTo(200);
        assertThat(prepareItems.body()).contains("\"retryCount\":3");
        assertThat(TestHttpClient.get(taskUrl("process_item")).statusCode()).isEqualTo(200);
    }

    @Test
    void registersATaskFromAFileHoldingOneDefinition() {
        assertThat(TestHttpClient.get(taskUrl("send_email")).statusCode()).isEqualTo(200);
    }

    @Test
    void registersWorkflowsAlongsideTasks() {
        assertThat(TestHttpClient.get(conductor.getServerUrl() + "/metadata/workflow/fan-out-workflow").statusCode())
                .isEqualTo(200);
    }

    @Test
    void registeringTheSameTaskAgainUpdatesIt() {
        ConductorApi api = new ConductorApi(conductor.getServerUrl());

        api.registerTasks(new Definition("inline", "{\"name\":\"send_email\",\"retryCount\":7,"
                + "\"timeoutSeconds\":60,\"responseTimeoutSeconds\":30}"));

        assertThat(TestHttpClient.get(taskUrl("send_email")).body()).contains("\"retryCount\":7");
    }

    @Test
    void invalidTaskDefinitionFailsTheStartup() {
        try (ConductorContainer broken = new ConductorContainer(IMAGE)
                .withTaskDefinitions("tasks/invalid-task.json")) {

            assertThatThrownBy(broken::start)
                    .hasStackTraceContaining("Conductor rejected task definition tasks/invalid-task.json");
        }
    }

    private static String taskUrl(String name) {
        return conductor.getServerUrl() + "/metadata/taskdefs/" + name;
    }
}
