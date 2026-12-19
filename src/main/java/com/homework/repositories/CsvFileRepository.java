package com.homework.repositories;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public abstract class CsvFileRepository<T, ID> implements Repository<T, ID> {

    private final Path filePath;
    private final Function<T, List<String>> toRow;
    private final Function<List<String>, T> fromRow;
    private final List<String> header;
    private final Function<T, ID> idOf;

    protected CsvFileRepository(Path filePath,
                                List<String> header,
                                Function<T, List<String>> toRow,
                                Function<List<String>, T> fromRow,
                                Function<T, ID> idOf) {
        this.filePath = filePath;
        this.header = header;
        this.toRow = toRow;
        this.fromRow = fromRow;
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
        if (Files.notExists(filePath)) {
            return List.of();
        }
        try {
            return parse(Files.readString(filePath)).stream()
                    .skip(1)
                    .filter(r -> !(r.size() == 1 && r.getFirst().isEmpty()))
                    .map(fromRow)
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Write

    private void write(List<T> items) {
        String content = Stream.concat(Stream.of(header), items.stream().map(toRow))
                .map(CsvFileRepository::toLine)
                .collect(Collectors.joining("\r\n", "", "\r\n"));
        try {
            Path dir = filePath.toAbsolutePath().getParent();
            Files.createDirectories(dir);
            Path temp = Files.createTempFile(dir, "save-", ".tmp");
            try {
                Files.writeString(temp, content);
                Files.move(temp, filePath, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException | RuntimeException e) {
                Files.deleteIfExists(temp);
                throw e;
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String toLine(List<String> cells) {
        return cells.stream().map(CsvFileRepository::escape).collect(Collectors.joining(","));
    }

    private static String escape(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }

    // Read

    private static List<List<String>> parse(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    cell.append(c);
                }
            } else {
                switch (c) {
                    case '"' -> quoted = true;
                    case ',' -> { row.add(cell.toString()); cell.setLength(0); }
                    case '\r' -> { }
                    case '\n' -> {
                        row.add(cell.toString());
                        cell.setLength(0);
                        rows.add(row);
                        row = new ArrayList<>();
                    }
                    default -> cell.append(c);
                }
            }
        }
        if (!cell.isEmpty() || !row.isEmpty()) {
            row.add(cell.toString());
            rows.add(row);
        }
        return rows;
    }
}