package io.github.manojshr.testcontainers.conductor;

import org.testcontainers.utility.MountableFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * JSON content of one or more Conductor definitions, together with where it was loaded from.
 *
 * @param source a description of where the JSON came from, used in error messages
 * @param json   a single definition or a JSON array of definitions
 */
record Definition(String source, String json) {

    /**
     * Loads a definition file from the classpath.
     *
     * @param resourcePath the path of the file on the classpath, for example {@code workflows/my-workflow.json}
     * @return the loaded definition
     * @throws IllegalArgumentException if the file cannot be found on the classpath
     * @throws UncheckedIOException     if the file cannot be read
     */
    static Definition fromClasspath(String resourcePath) {
        Path path = Path.of(MountableFile.forClasspathResource(resourcePath).getResolvedPath());
        try {
            return new Definition(resourcePath, Files.readString(path));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + resourcePath, e);
        }
    }

    /**
     * Returns the JSON as an array, wrapping a single definition if needed.
     *
     * @return the JSON array of definitions
     */
    String asJsonArray() {
        String content = json.strip();
        if (content.startsWith("[")) {
            return content;
        }
        return "[" + content + "]";
    }
}
