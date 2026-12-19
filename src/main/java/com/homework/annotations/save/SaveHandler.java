package com.homework.annotations.save;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.homework.annotations.AnnotationHandler;
import com.homework.annotations.CsvExportable;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Collectors;

public class SaveHandler implements AnnotationHandler<Save> {
    private final ObjectMapper mapper;

    private final Path dir;

    // unnecessary, its sole purpose is simplifying try-catch block to enhance code readability
    @FunctionalInterface
    private interface IOConsumer<T> {
        void accept(T t) throws IOException;
    }


    public SaveHandler(ObjectMapper mapper, Path dir) {
        this.mapper = mapper;
        this.dir = dir;
    }

    @Override
    public Class<Save> annotationType() {
        return Save.class;
    }

    @Override
    public void handle(Save save, Object value, Object owner, String name, List<String> errors) {

        String fileName = owner.getClass().getSimpleName();

        try {
            switch (save.value()) {
                case "json" -> appendJson(dir.resolve(fileName + ".json"), owner);

                case "csv" -> {
                    if (! (owner instanceof  CsvExportable exportable)) {
                        errors.add(name + ": " + owner.getClass().getSimpleName() + " is not a CsvExportable");
                        return;
                    }
                    appendCsv(dir.resolve(fileName + ".csv"), exportable);
                }
                default -> {
                    errors.add(name + ": unknown save format '" + save.value() + "'");
                }
            }
        } catch (IOException | RuntimeException e) {
            errors.add(name + ": couldn't be saved (" + e.getMessage() + ")");
        }
    }

    private static String toCsvLine(List<String> cell) {
        return cell.stream().map(SaveHandler::escape)
                .collect(Collectors.joining(","));
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }

        if (s.contains(",")  || s.contains("\"")
         || s.contains("\n") || s.contains("\r")) {

            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }

    private void atomicWrite(Path target, IOConsumer<Path> writer) throws IOException {
        Files.createDirectories(dir);
        Path temp = Files.createTempFile(dir, "save-", ".tmp");

        try {
            writer.accept(temp);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(temp);
            throw e;
        }
    }

    private synchronized void appendJson(Path target, Object item) throws IOException {
        ArrayNode array;
        if (Files.exists(target) && Files.size(target) > 0) {
            JsonNode root = mapper.readTree(target.toFile());
            if (!(root instanceof ArrayNode existing)) {
                throw new IOException(target.getFileName() + " is not a JSON array");
            }
            array = existing;
        } else {
            array = mapper.createArrayNode();
        }
        array.add(mapper.valueToTree(item));
        atomicWrite(target, temp -> mapper.writeValue(temp.toFile(), array));
    }

    private synchronized void appendCsv(Path target, CsvExportable item) throws IOException {
        List<String> existing = Files.exists(target) ? Files.readAllLines(target) : List.of();

        String header = toCsvLine(item.csvHeader());
        String row = toCsvLine(item.csvRow());

        atomicWrite(target, temp -> {
            try (BufferedWriter w = Files.newBufferedWriter(temp)) {
                w.write(header);
                w.newLine();
                for (int i = 1; i < existing.size(); i++) { // start on index 1, 0 is header
                    w.write(existing.get(i));
                    w.newLine();
                }
                w.write(row);
                w.newLine();
            }
        });
    }
}


