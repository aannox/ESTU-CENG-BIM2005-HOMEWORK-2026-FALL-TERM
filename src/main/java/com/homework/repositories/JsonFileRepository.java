package com.homework.repositories;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

public abstract class JsonFileRepository<T, ID> extends AbstractFileRepository<T, ID> {

    private final ObjectMapper mapper;
    private final Path filePath;
    private final Class<T> type;

    protected JsonFileRepository(ObjectMapper mapper,
                                 Path filePath,
                                 Class<T> type,
                                 Function<T, ID> idOf) {
        super(idOf);
        this.mapper = mapper;
        this.filePath = filePath;
        this.type = type;
    }

    @Override
    protected synchronized List<T> readAll() {
        if (Files.notExists(filePath) || isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return mapper.readValue(filePath.toFile(),
                    mapper.getTypeFactory().constructCollectionType(List.class, type));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    protected synchronized void writeAll(Collection<T> items) {
        try {
            Path dir = filePath.toAbsolutePath().getParent();
            Files.createDirectories(dir);
            Path temp = Files.createTempFile(dir, "save-", ".tmp");
            try {
                mapper.writeValue(temp.toFile(), items);
                Files.move(temp, filePath, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException | RuntimeException e) {
                Files.deleteIfExists(temp);
                throw e;
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }





    private boolean isEmpty() {
        try {
            return Files.size(filePath) == 0;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}