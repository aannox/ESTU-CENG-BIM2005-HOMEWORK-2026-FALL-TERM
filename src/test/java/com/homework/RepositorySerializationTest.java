package com.homework;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homework.repositories.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

public class RepositorySerializationTest {
    @TempDir
    public Path tempDir;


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



}
