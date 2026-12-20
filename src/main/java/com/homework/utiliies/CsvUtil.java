package com.homework.utiliies;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

public final class CsvUtil {

    private CsvUtil() {}

    public static String escape(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }

    public static String toLine(List<String> cells) {
        return cells.stream().map(CsvUtil::escape).collect(Collectors.joining(","));
    }

    public static void write(Path file, List<? extends CsvExportable> rows) {
        if (rows.isEmpty()) {
            throw new IllegalStateException("Nothing to export");
        }
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
            try (BufferedWriter out = Files.newBufferedWriter(file)) {
                out.write(toLine(rows.getFirst().csvHeader()));
                out.newLine();
                for (CsvExportable row : rows) {
                    out.write(toLine(row.csvRow()));
                    out.newLine();
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}