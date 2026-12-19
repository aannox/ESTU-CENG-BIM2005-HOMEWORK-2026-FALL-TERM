package com.homework.repositories;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

public abstract class JsonFileRepository<T, ID> implements Repository<T, ID> {

    private final ObjectMapper mapper;
    private final Path filePath;
    private final Class<T> type;
    private final Function<T, ID> idOf;

    protected JsonFileRepository(ObjectMapper mapper,
                                 Path filePath,
                                 Class<T> type,
                                 Function<T, ID> idOf) {
        this.mapper = mapper;
        this.filePath = filePath;
        this.type = type;
        this.idOf = idOf;
    }

    @Override
    public synchronized void save(T t) {
        ID id = idOf.apply(t);
        List<T> all = getAll();

        boolean exists = all.stream().anyMatch(x -> idOf.apply(x).equals(id));

        List<T> updated = exists
                ? all.stream().map(x -> idOf.apply(x).equals(id) ? t : x).toList()
                : Stream.concat(all.stream(), Stream.of(t)).toList();

        write(updated);
    }

    @Override
    public synchronized Optional<T> getById(ID id) {
        return getAll().stream()
                .filter(x -> idOf.apply(x).equals(id))
                .findFirst();
    }

    @Override
    public synchronized List<T> getAll() {
        if (Files.notExists(filePath) || isEmpty()) {
            return List.of();
        }
        try {
            return mapper.readValue(filePath.toFile(),
                    mapper.getTypeFactory().constructCollectionType(List.class, type));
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

    private void write(List<T> items) {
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
}