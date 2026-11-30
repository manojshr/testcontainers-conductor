package io.github.manojshr.testcontainers.conductor;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DefinitionTest {

    @Test
    void wrapsASingleDefinitionInAList() {
        Definition definition = new Definition("one.json", "{\"name\":\"a\"}");

        assertThat(definition.asJsonArray()).isEqualTo("[{\"name\":\"a\"}]");
    }

    @Test
    void keepsAListAsItIs() {
        Definition definition = new Definition("many.json", "[{\"name\":\"a\"},{\"name\":\"b\"}]");

        assertThat(definition.asJsonArray()).isEqualTo("[{\"name\":\"a\"},{\"name\":\"b\"}]");
    }

    @Test
    void ignoresSurroundingWhitespace() {
        Definition definition = new Definition("spaced.json", "\n  [{\"name\":\"a\"}]\n");

        assertThat(definition.asJsonArray()).isEqualTo("[{\"name\":\"a\"}]");
    }
}
