# Testcontainers Conductor

A [Testcontainers](https://testcontainers.com/) module for [Conductor OSS](https://github.com/conductor-oss/conductor).

## Setup

**Maven:**

```xml
<dependency>
    <groupId>io.github.manojshr</groupId>
    <artifactId>testcontainers-conductor</artifactId>
    <version>0.0.1</version>
    <scope>test</scope>
</dependency>
```

**Gradle:**

```groovy
testImplementation "io.github.manojshr:testcontainers-conductor:0.0.1"
```

## Version compatibility

| Module | Java | Testcontainers  | Conductor image |
|--------|------|-----------------|-----------------|
| 0.0.1  | 17+  | 1.18.0 – 2.0.5  | `conductoross/conductor:3.34.5` |

## How to use

### Starting the server

```java
@Testcontainers
class WorkflowTest {

    @Container
    static ConductorContainer conductor = new ConductorContainer("conductoross/conductor:3.34.5");

    @Test
    void test() {
        String serverUrl = conductor.getServerUrl(); // e.g. http://localhost:32768/api
    }
}
```

- `getServerUrl()` returns the REST API base URL, including the `/api` suffix.

### Registering task and workflow definitions

```java
@Container
static ConductorContainer conductor = new ConductorContainer("conductoross/conductor:3.34.5")
        .withTaskDefinitions("conductor/tasks.json")
        .withWorkflowDefinitions("conductor/report-workflow.json", "conductor/cleanup-workflow.json");
```

- Paths are classpath resources, for example files under `src/test/resources`.
- A file can hold a single definition or a JSON array of definitions.
- Definitions are registered after the server is ready: task definitions first, then workflow
  definitions in the order given.
- An existing definition with the same name (and version, for workflows) is updated.
- A missing file throws `IllegalArgumentException` when the container is configured.
- A definition rejected by the server fails the container start. The exception contains the
  server's validation message.

### Server settings

Server properties can be set as environment variables with `withEnv`. Spring Boot naming applies:
dots become underscores, dashes are removed, letters are uppercase.

```java
new ConductorContainer("conductoross/conductor:3.34.5")
        // conductor.app.ownerEmailMandatory=true
        .withEnv("CONDUCTOR_APP_OWNEREMAILMANDATORY", "true")
        // conductor.app.workflow.name-validation.enabled=true
        .withEnv("CONDUCTOR_APP_WORKFLOW_NAMEVALIDATION_ENABLED", "true");
```

### Web UI

Only port 8080 (REST API) is exposed, and the UI the server serves on that port is turned off.
To turn it on:

```java
new ConductorContainer("conductoross/conductor:3.34.5")
        .withEnv("SPRING_WEB_RESOURCES_ADD_MAPPINGS", "true");
```

## Building

```
./mvnw verify
```

## License

Apache License 2.0. See [LICENSE](LICENSE).

Not affiliated with the Conductor OSS project or Orkes.
