package com.homework;

import com.homework.entities.Product;
import com.homework.entities.StockMovement;
import com.homework.enums.MovementType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class InvalidBodyTests {

    private static final LocalDateTime TIME = LocalDateTime.of(2026, 12, 20, 10, 30);

    @Test
    void movement_zeroQuantity_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> new StockMovement(1, "123", 1, MovementType.IN, 0, TIME));
    }

    @Test
    void movement_negativeQuantity_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> new StockMovement(1, "123", 1, MovementType.OUT, -5, TIME));
    }

    @Test
    void movement_inWithoutSupplier_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> new StockMovement(1, "123", null, MovementType.IN, 5, TIME));
    }

    @Test
    void movement_outWithoutSupplier_isAllowed() {
        assertDoesNotThrow(() -> new StockMovement(1, "123", null, MovementType.OUT, 5, TIME));
    }

    @Test
    void movement_nullTypeBarcodeOrDate_throws() {
        assertThrows(NullPointerException.class,
                () -> new StockMovement(1, "123", 1, null, 5, TIME));
        assertThrows(NullPointerException.class,
                () -> new StockMovement(1, null, 1, MovementType.IN, 5, TIME));
        assertThrows(NullPointerException.class,
                () -> new StockMovement(1, "123", 1, MovementType.IN, 5, null));
    }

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
}
