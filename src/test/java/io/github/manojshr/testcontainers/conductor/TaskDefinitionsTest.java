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
class TaskDefinitionsTest {

    private static final String IMAGE = "conductoross/conductor:3.34.5";

    @Container
    static final ConductorContainer conductor = new ConductorContainer(IMAGE)
            .withWorkflowDefinitions("workflows/fan-out-workflow.json", "workflows/item-workflow.json")
            .withTaskDefinitions("tasks/fan-out-tasks.json", "tasks/send-email-task.json");

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void registersEveryTaskFromAFileHoldingAList() throws Exception {
        HttpResponse<String> prepareItems = get("/metadata/taskdefs/prepare_items");

        assertThat(prepareItems.statusCode()).isEqualTo(200);
        assertThat(prepareItems.body()).contains("\"retryCount\":3");
        assertThat(get("/metadata/taskdefs/process_item").statusCode()).isEqualTo(200);
    }

    @Test
    void registersATaskFromAFileHoldingOneDefinition() throws Exception {
        assertThat(get("/metadata/taskdefs/send_email").statusCode()).isEqualTo(200);
    }

    @Test
    void registersWorkflowsAlongsideTasks() throws Exception {
        assertThat(get("/metadata/workflow/fan-out-workflow").statusCode()).isEqualTo(200);
    }

    @Test
    void registeringTheSameTaskAgainUpdatesIt() throws Exception {
        ConductorApi api = new ConductorApi(conductor.getServerUrl());

        api.registerTasks(new Definition("inline", "{\"name\":\"send_email\",\"retryCount\":7,"
                + "\"timeoutSeconds\":60,\"responseTimeoutSeconds\":30}"));

        assertThat(get("/metadata/taskdefs/send_email").body()).contains("\"retryCount\":7");
    }

    @Test
    void invalidTaskDefinitionFailsTheStartup() {
        try (ConductorContainer broken = new ConductorContainer(IMAGE)
                .withTaskDefinitions("tasks/invalid-task.json")) {

            assertThatThrownBy(broken::start)
                    .hasStackTraceContaining("Conductor rejected task definition tasks/invalid-task.json");
        }
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(conductor.getServerUrl() + path)).GET().build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
