package com.homework;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.homework.entities.Product;
import com.homework.entities.StockMovement;
import com.homework.enums.MovementType;
import com.homework.repositories.ProductRepository;
import com.homework.repositories.StockMovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public class RepositorySerializationTest {
    @TempDir
    public Path tempDir;

    private static ObjectMapper mapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    private static final LocalDateTime TIME = LocalDateTime.of(2026, 12, 20, 10, 30);

    // should throw an exception when another product already has same ID object
    // barcode for Product, id for StockMovement, id for Supplier
    @Test
    public void testProductRepository() {
        ProductRepository repo = new ProductRepository(new ObjectMapper(), tempDir.resolve("repo"));
        for (int i = 0; i < 10; i++) {
            repo.add(new Product(("12345678" + i), "Pencil" + i, 12.5, 5 + i, i));
        }

        assertThrows(IllegalArgumentException.class,
                () -> repo.add(new Product("123456780",
                    "apple", 12.2, 3, 1)));
    }

    @Test
    void isNotWrittenUntilFlush() {
        Path file = tempDir.resolve("products");
        ProductRepository repo = new ProductRepository(new ObjectMapper(), file);

        repo.add(new Product("12345678", "Pencil", 12.5, 10, 3));
        assertTrue(Files.notExists(file)); // no file before flush

        repo.flush();
        assertTrue(Files.exists(file));
        assertEquals(1, new ProductRepository(new ObjectMapper(), file).getAll().size());
    }

    @Test
    void removeDeletesExisting() {
        ProductRepository repo = new ProductRepository(new ObjectMapper(), tempDir.resolve("products"));
        repo.add(new Product("12345678", "Pencil", 12.5, 10, 3));
        repo.add(new Product("45678901", "Eraser", 5.0, 4, 1));

        repo.remove("12345678");

        assertEquals(1, repo.getAll().size());
        assertTrue(repo.getById("12345678").isEmpty());
    }

    @Test
    void removeMissingThrows() {
        ProductRepository repo = new ProductRepository(new ObjectMapper(), tempDir.resolve("products"));

        assertThrows(NoSuchElementException.class, () -> repo.remove("999"));
    }

    @Test
    void removePersistsAfterFlush() {
        Path file = tempDir.resolve("products");
        ProductRepository repo = new ProductRepository(new ObjectMapper(), file);
        repo.add(new Product("12345678", "Pencil", 12.5, 10, 3));
        repo.flush();

        repo.remove("12345678");
        repo.flush();

        assertTrue(new ProductRepository(new ObjectMapper(), file).getAll().isEmpty());
    }

    @Test
    void removedIdCanBeAddedAgain() {
        ProductRepository repo = new ProductRepository(new ObjectMapper(), tempDir.resolve("products"));
        repo.add(new Product("12345678", "Pencil", 12.5, 10, 3));
        repo.remove("12345678");

        repo.add(new Product("12345678", "Eraser", 5.0, 4, 1));

        assertEquals("Eraser", repo.getById("12345678").orElseThrow().getName());
    }


    @Test
    void movementRepo_addAndGetById() {
        StockMovementRepository repo = new StockMovementRepository(mapper(), tempDir.resolve("movements"));

        repo.add(new StockMovement(1, "123", 1, MovementType.IN, 5, TIME));

        assertEquals("123", repo.getById(1).orElseThrow().productBarcode());
    }

    @Test
    void movementRepo_duplicateId_throws() {
        StockMovementRepository repo = new StockMovementRepository(mapper(), tempDir.resolve("movements"));
        repo.add(new StockMovement(1, "123", 1, MovementType.IN, 5, TIME));

        assertThrows(IllegalArgumentException.class,
                () -> repo.add(new StockMovement(1, "456", 1, MovementType.IN, 2, TIME)));
    }

    @Test
    void movementRepo_nullAndNonNullSupplierSurviveReload() {
        Path file = tempDir.resolve("movements");
        StockMovementRepository repo = new StockMovementRepository(mapper(), file);
        repo.add(new StockMovement(1, "123", 7, MovementType.IN, 5, TIME));
        repo.add(new StockMovement(2, "123", null, MovementType.OUT, 2, TIME.plusHours(1)));
        repo.flush();

        StockMovementRepository reopened = new StockMovementRepository(mapper(), file);

        assertEquals(7, reopened.getById(1).orElseThrow().supplierId());
        assertNull(reopened.getById(2).orElseThrow().supplierId());
        assertEquals(MovementType.OUT, reopened.getById(2).orElseThrow().type());
        assertEquals(TIME.plusHours(1), reopened.getById(2).orElseThrow().date());
    }

    @Test
    void movementRepo_nextId_startsAtOneWhenEmpty() {
        StockMovementRepository repo = new StockMovementRepository(mapper(), tempDir.resolve("movements"));

        assertEquals(1, repo.nextId());
        assertEquals(2, repo.nextId());
    }

    @Test
    void movementRepo_nextId_continuesAfterReload() {
        Path file = tempDir.resolve("movements");
        StockMovementRepository repo = new StockMovementRepository(mapper(), file);
        repo.add(new StockMovement(repo.nextId(), "123", 1, MovementType.IN, 5, TIME));
        repo.add(new StockMovement(repo.nextId(), "123", 1, MovementType.IN, 3, TIME));
        repo.flush();

        StockMovementRepository reopened = new StockMovementRepository(mapper(), file);

        assertEquals(3, reopened.nextId());
    }

    @Test
    void movementRepo_nextId_isUniqueAcrossThreads() throws Exception {
        StockMovementRepository repo = new StockMovementRepository(mapper(), tempDir.resolve("movements"));
        Set<Integer> ids = ConcurrentHashMap.newKeySet();
        ExecutorService pool = Executors.newFixedThreadPool(8);

        for (int i = 0; i < 1000; i++) {
            pool.submit(() -> ids.add(repo.nextId()));
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));

        assertEquals(1000, ids.size());
    }


}
