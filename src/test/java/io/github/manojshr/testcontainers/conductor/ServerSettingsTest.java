package io.github.manojshr.testcontainers.conductor;

import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers
class ServerSettingsTest {

    @Container
    static final ConductorContainer conductor = new ConductorContainer("conductoross/conductor:3.34.5")
            .withEnv("CONDUCTOR_APP_WORKFLOW_NAMEVALIDATION_ENABLED", "true")
            .withEnv("CONDUCTOR_APP_OWNEREMAILMANDATORY", "true");

    private final ConductorApi api = new ConductorApi(conductor.getServerUrl());

    @Test
    void workflowNameValidationCanBeTurnedOn() {
        Definition badName = new Definition("inline", "{\"name\":\"bad name!\",\"version\":1,"
                + "\"tasks\":[{\"name\":\"t\",\"taskReferenceName\":\"t\",\"type\":\"SIMPLE\"}]}");

        assertThatThrownBy(() -> api.registerWorkflows(badName)).hasMessageContaining("HTTP 400");
    }

    @Test
    void ownerEmailCanBeMadeMandatory() {
        Definition noOwner = new Definition("inline", "{\"name\":\"no_owner\","
                + "\"timeoutSeconds\":60,\"responseTimeoutSeconds\":30}");

        assertThatThrownBy(() -> api.registerTasks(noOwner)).hasMessageContaining("HTTP 400");
    }
}
