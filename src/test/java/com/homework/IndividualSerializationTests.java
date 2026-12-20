package com.homework;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.homework.annotations.AnnotationEvaluator;
import com.homework.annotations.save.Save;
import com.homework.annotations.save.SaveHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class IndividualSerializationTests {
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @TempDir
    @SuppressWarnings("unused")
    private Path tempDir;


    // unit test for jackson compatibility of Supplier class
    @Test
    void supplierSerializationTest() throws Exception {
        Supplier ctorObj = Supplier.withPhone(1, "ABC Ltd", "+905551234567");

        Supplier jsonObj = mapper.readValue(mapper.writeValueAsString(ctorObj), Supplier.class);

        assertEquals(1, jsonObj.getId());
        assertEquals("ABC Ltd", jsonObj.getName());
        assertEquals("+905551234567", jsonObj.getPhone());
    }

    // unit test for jackson compatibility of Product class
    @Test
    void productSerializationTest() throws Exception {
        Product ctorObj = new Product("1234567890", "apple",
                3.50, 20, 5);

        Product jsonObj = mapper.readValue(mapper.writeValueAsString(ctorObj), Product.class);

        assertEquals("1234567890", jsonObj.getBarcode());
        assertEquals("apple", jsonObj.getName());
        assertEquals(3.50, jsonObj.getPrice());
        assertEquals(20, jsonObj.getStock());
        assertEquals(5, jsonObj.getLowStockThreshold());
    }


    // boundary check for setters
    @Test
    void constructorRejectsShortBarcode() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new Product("12345", "ali", 4.0, 12, 5));
        assertEquals("Barcode must be 8-13 digits", ex.getMessage());
    }

    @Test
    void constructorRejectsNegativePrice() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new Product("1234567890", "ali", -4.0, 12, 5));
        assertEquals("Price must be a non-negative number", ex.getMessage());
    }

    @Test
    void constructorRejectsNegativeStock() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new Product("1234567890", "ali", 4.0, -1, 5));
        assertEquals("Stock cannot be negative", ex.getMessage());
    }

    @Test
    void constructorRejectsNegativeThreshold() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new Product("1234567890", "ali", 4.0, 12, -1));
        assertEquals("lowStockThreshold cannot be negative", ex.getMessage());
    }


    // NOTE: if used without tempDir directory should be clean before tests
    // it checks number of objects saved in file

    // @Save test for Product class
    @Test
    void saveAnnotationTestOnClass() throws Exception {

        Save save = requireSave(Product.class);

        var dir = tempDir;

        var evaluator = new AnnotationEvaluator();
        evaluator.register(new SaveHandler(mapper, dir));

        for (int i = 1; i <= 5; i++) {
            Product ctorObj = new Product(String.format("12345678%02d", i), "apple" + i,
                    3.50 + i, 20 + i, 5);

            List<String> errors = evaluator.evaluate(ctorObj);
            assertTrue(errors.isEmpty(), () -> "errors: " + errors);
        }

        Path file = dir.resolve("Product." + save.value());
        assertTrue(Files.exists(file));

        switch (save.value()) {
            case "json" -> {
                List<Product> loaded = mapper.readValue(file.toFile(),
                        new TypeReference<>() {});

                assertEquals(5, loaded.size());
                for (int i = 1; i <= 5; i++) {
                    Product p = loaded.get(i - 1);
                    assertEquals(String.format("12345678%02d", i), p.getBarcode());
                    assertEquals("apple" + i, p.getName());
                    assertEquals(3.50 + i, p.getPrice(), 1e-9);
                    assertEquals(20 + i, p.getStock());
                    assertEquals(5, p.getLowStockThreshold());
                }
            }
            case "csv" -> {
                List<String> lines = Files.readAllLines(file);
                assertEquals(6, lines.size());
                assertEquals("barcode,name,price,stock,lowStockThreshold", lines.getFirst());
                for (int i = 1; i <= 5; i++) {
                    assertEquals(String.format("12345678%02d", i) + ",apple" + i + ","
                            + (3.50 + i) + "," + (20 + i) + ",5", lines.get(i));
                }
            }
            default -> fail("unexpected format: " + save.value());
        }
    }

    // @Save test for record StockMovement
    @Test
    void saveAnnotationTestOnRecords() throws Exception {

        Save save = requireSave(StockMovement.class);

        var dir = tempDir;

        var evaluator = new AnnotationEvaluator();
        evaluator.register(new SaveHandler(mapper, tempDir));

        var date = LocalDateTime.of(2026, 12, 20, 10, 30);

        for (int i = 1; i <= 5; i++) {
            var product = new Product(String.format("12345678%02d", i), "apricot" + i, 5.0, 20, 5);
            var movement = new StockMovement(i, product, null, MovementType.OUT, 3, date);

            List<String> errors = evaluator.evaluate(movement);
            assertTrue(errors.isEmpty(), () -> "errors: " + errors);
        }


        Path file = dir.resolve("StockMovement." + save.value());
        assertTrue(Files.exists(file));


        switch (save.value()) {
            case "json" -> {
                List<StockMovement> loaded = mapper.readValue(file.toFile(),
                        new TypeReference<>() {});
                assertEquals(5, loaded.size());
                for (int i = 1; i <= 5; i++) {
                    StockMovement m = loaded.get(i - 1);
                    assertEquals(i, m.id());
                    assertEquals(MovementType.OUT, m.type());
                    assertEquals(3, m.quantity());
                    assertEquals(date, m.date());
                    assertEquals(String.format("12345678%02d", i), m.product().getBarcode());
                    assertNull(m.supplier());
                }
            }
            case "csv" -> {
                List<String> lines = Files.readAllLines(file);
                assertEquals(6, lines.size());
                assertEquals("id,barcode,productName,supplier,type,quantity,date", lines.getFirst());
                for (int i = 1; i <= 5; i++) {
                    assertEquals(i + "," + String.format("12345678%02d", i)
                            + ",apricot" + i + ",,OUT,3," + date, lines.get(i));
                }
            }
            default -> fail("unexpected format: " + save.value());
        }
    }

    private static Save requireSave(Class<?> type) {
        Save save = type.getAnnotation(Save.class);
        assertNotNull(save, type.getSimpleName() + " is missing @Save");
        return save;
    }


}
