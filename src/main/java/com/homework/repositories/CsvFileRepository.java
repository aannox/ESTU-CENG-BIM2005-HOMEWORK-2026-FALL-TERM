package com.homework.repositories;

import com.homework.annotations.save.CsvUtil;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;


public abstract class CsvFileRepository<T, ID> extends AbstractFileRepository<T, ID> {

    private final Path filePath;
    private final Function<T, List<String>> toRow;
    private final Function<List<String>, T> fromRow;
    private final List<String> header;

    protected CsvFileRepository(Path filePath,
                                List<String> header,
                                Function<T, List<String>> toRow,
                                Function<List<String>, T> fromRow,
                                Function<T, ID> idOf) {
        super(idOf);
        this.filePath = filePath;
        this.header = header;
        this.toRow = toRow;
        this.fromRow = fromRow;
    }


    @Override
    protected synchronized List<T> readAll() {
        if (Files.notExists(filePath)) {
            return List.of();
        }

        String data;

        try (var reader = Files.newBufferedReader(filePath);
             var out = new StringWriter()) {
            reader.transferTo(out);
            data = out.toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        return parse(data).stream()
                .skip(1)
                .filter(r -> !(r.size() == 1 && r.getFirst().isEmpty()))
                .map(fromRow)
                .toList();
    }

    @Override
    protected void writeAll(Collection<T> items) {
        try {
            Path dir = filePath.toAbsolutePath().getParent();
            Files.createDirectories(dir);
            Path temp = Files.createTempFile(dir, "save-", ".tmp");
            try {
                try (var writer = Files.newBufferedWriter(temp)) {
                    writer.write(CsvUtil.toLine(header));
                    writer.newLine();
                    for (T item : items) {
                        writer.write(CsvUtil.toLine(toRow.apply(item)));
                        writer.newLine();
                    }
                }
                Files.move(temp, filePath, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException | RuntimeException e) {
                Files.deleteIfExists(temp);
                throw e;
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }


    // Read helpers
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