package io.github.manojshr.testcontainers.conductor;

import io.github.manojshr.testcontainers.conductor.support.TestHttpClient;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowRunTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private static final Pattern TASK_ID = Pattern.compile("\"taskId\":\"([^\"]+)\"");

    static final ConductorContainer conductor = new ConductorContainer("conductoross/conductor:3.34.5")
            .withWorkflowDefinitions("workflows/fan-out-workflow.json", "workflows/item-workflow.json");

    @BeforeAll
    static void startConductor() {
        conductor.start();
    }

    @AfterAll
    static void stopConductor() {
        conductor.stop();
    }

    @Test
    void runsAFanOutWorkflowToCompletion() {
        String workflowId = TestHttpClient.post(conductor.getServerUrl() + "/workflow",
                "{\"name\":\"fan-out-workflow\",\"version\":1,\"input\":{}}").body();

        completeTask(waitForTask("prepare_items"), workflowId, "{\"items\":[{\"item\":\"a\"},{\"item\":\"b\"}]}");
        for (int i = 0; i < 2; i++) {
            String taskJson = waitForTask("process_item");
            completeTask(taskJson, workflowIdOf(taskJson), "{}");
        }

        String status = waitFor(() -> {
            String body = TestHttpClient.get(conductor.getServerUrl() + "/workflow/" + workflowId + "?includeTasks=false").body();
            return body.contains("\"status\":\"COMPLETED\"") ? "COMPLETED" : null;
        });
        assertThat(status).isEqualTo("COMPLETED");
    }

    private static String waitForTask(String taskType) {
        return waitFor(() -> {
            HttpResponse<String> response = TestHttpClient.get(conductor.getServerUrl() + "/tasks/poll/" + taskType + "?workerid=test");
            return response.statusCode() == 200 && !response.body().isBlank() ? response.body() : null;
        });
    }

    private static void completeTask(String taskJson, String workflowId, String outputJson) {
        String result = "{\"workflowInstanceId\":\"" + workflowId + "\",\"taskId\":\"" + taskIdOf(taskJson)
                + "\",\"status\":\"COMPLETED\",\"outputData\":" + outputJson + "}";
        assertThat(TestHttpClient.post(conductor.getServerUrl() + "/tasks", result).statusCode()).isEqualTo(200);
    }

    private static String taskIdOf(String taskJson) {
        return field(TASK_ID, taskJson);
    }

    private static String workflowIdOf(String taskJson) {
        return field(Pattern.compile("\"workflowInstanceId\":\"([^\"]+)\""), taskJson);
    }

    private static String field(Pattern pattern, String json) {
        Matcher matcher = pattern.matcher(json);
        assertThat(matcher.find()).as("%s in %s", pattern, json).isTrue();
        return matcher.group(1);
    }

    private static String waitFor(Supplier<String> attempt) {
        Instant deadline = Instant.now().plus(TIMEOUT);
        while (Instant.now().isBefore(deadline)) {
            String result = attempt.get();
            if (result != null) {
                return result;
            }
            sleep(Duration.ofMillis(200));
        }
        throw new AssertionError("Condition not met within " + TIMEOUT);
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
