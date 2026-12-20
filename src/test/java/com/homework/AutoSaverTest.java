package com.homework;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homework.entities.Product;
import com.homework.repositories.ProductRepository;
import com.homework.repositories.Repository;
import com.homework.services.AutoSaveService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

public final class AutoSaverTest {
    @TempDir
    private Path tempDir;

    private static boolean waitUntil(BooleanSupplier condition, long timeoutMs) throws InterruptedException {
        long deadline = System.nanoTime() + timeoutMs * 1_000_000;
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) return true;
            Thread.sleep(20);
        }
        return condition.getAsBoolean();
    }

    @Test
    void close_flushesPendingChanges() {
        Path file = tempDir.resolve("products");
        ProductRepository repo = new ProductRepository(new ObjectMapper(), file);

        try (AutoSaveService saver = new AutoSaveService(List.of(repo), Duration.ofSeconds(60).toSeconds())) {
            repo.add(new Product("12345678", "Pencil", 12.5, 10, 3));
            assertTrue(Files.notExists(file));
        }

        assertEquals(1, new ProductRepository(new ObjectMapper(), file).getAll().size());
    }

    @Test
    void periodicFlush_writesWithoutClose() throws Exception {
        Path file = tempDir.resolve("products");
        ProductRepository repo = new ProductRepository(new ObjectMapper(), file);
        repo.add(new Product("12345678", "Pencil", 12.5, 10, 3));

        try (AutoSaveService saver = new AutoSaveService(List.of(repo), Duration.ofSeconds(1).toSeconds())) {
            assertTrue(waitUntil(() -> Files.exists(file), 3000));
        }
    }

    @Test
    void close_twice_doesNotThrow() {
        ProductRepository repo = new ProductRepository(new ObjectMapper(), tempDir.resolve("products"));
        AutoSaveService saver = new AutoSaveService(List.of(repo), Duration.ofSeconds(60).toSeconds());

        saver.close();

        assertDoesNotThrow(saver::close);
    }

    @Test
    void failingFlush_doesNotStopOthersOrFutureRuns() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        Repository<Product, String> failing = new Repository<>() {
            @Override public void flush() {
                calls.incrementAndGet();
                throw new RuntimeException("boom");
            }
            @Override public void save(Product p) { throw new UnsupportedOperationException(); }
            @Override public void add(Product p) { throw new UnsupportedOperationException(); }
            @Override public void update(Product p) { throw new UnsupportedOperationException(); }
            @Override public void remove(String id) { throw new UnsupportedOperationException(); }
            @Override public Optional<Product> getById(String id) { throw new UnsupportedOperationException(); }
            @Override public List<Product> getAll() { throw new UnsupportedOperationException(); }
        };

        Path goodFile = tempDir.resolve("b");
        ProductRepository good = new ProductRepository(new ObjectMapper(), goodFile);
        good.add(new Product("12345678", "Pencil", 12.5, 10, 3));

        try (AutoSaveService saver = new AutoSaveService(List.of(failing, good), Duration.ofSeconds(1).toSeconds())) {
            assertTrue(waitUntil(() -> calls.get() >= 2, 3000));
        }

        assertTrue(Files.exists(goodFile));
    }
}
