package com.homework;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class ApplicationTest {

    @TempDir
    Path tempDir;

    @Test
    void createsMissingDirectory() throws IOException {
        Path dir = tempDir.resolve("save");

        new Application(dir);

        assertTrue(Files.isDirectory(dir));
    }

    @Test
    void createsNestedDirectories() throws IOException {
        Path dir = tempDir.resolve("a").resolve("b").resolve("save");
            new Application(dir);

            assertTrue(Files.isDirectory(dir));
    }

    @Test
    void existingDirectory_doesNotThrow() throws IOException {
        Path dir = tempDir.resolve("save");
        new Application(dir);

        assertDoesNotThrow(() -> new Application(dir));   // ikinci çalıştırma
    }

    @Test
    void pathIsFile_throwsIOException() throws IOException {
        Path file = tempDir.resolve("not-a-dir");
        Files.createFile(file);

        assertThrows(IOException.class, () -> new Application(file));
    }

    @Test
    void getDataDir_returnsGivenPath() throws IOException {
        Path dir = tempDir.resolve("save");

        assertEquals(dir, new Application(dir).getDataDir());
    }

    @Test
    void mapper_writesLocalDateTimeAsIsoString() throws IOException {
        ObjectMapper mapper = new Application(tempDir).getMapper();
        LocalDateTime time = LocalDateTime.of(2026, 12, 20, 10, 30);

        String json = mapper.writeValueAsString(time);

        assertEquals("\"2026-12-20T10:30:00\"", json);
        assertEquals(time, mapper.readValue(json, LocalDateTime.class));
    }
}

