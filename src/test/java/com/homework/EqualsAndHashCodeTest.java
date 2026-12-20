package com.homework;

import com.homework.entities.Product;
import com.homework.entities.StockMovement;
import com.homework.entities.Supplier;
import com.homework.enums.MovementType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class EqualsAndHashCodeTest {


    @Test
    void equalsAndHashCodeProduct() {
        Product a = new Product("12345678", "Pencil", 12.5, 10, 3);
        Product b = new Product("12345678", "Eraser", 5.0, 1, 0);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(new Product("4567890123", "Pencil", 12.5, 10, 3), a);
    }

    @Test
    void equalsAndHashCodeSupplier() {
        Supplier a = new Supplier(12, "Ali Yahya");
        Supplier b = new Supplier(12, "Not Ali Yahya");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());

        assertNotEquals(new Supplier(23, "Ali Yahya"), a);
    }



    // this is a record object so equals() and hashCode() aren't overridden
    @Test
    void stockMovementControl() {
        Product pencil = new Product("12345678", "Pencil", 12.5, 10, 3);
        Supplier acme = new Supplier(1, "Acme");
        LocalDateTime day = LocalDateTime.of(2026, 12, 20, 10, 30);

        StockMovement a = new StockMovement(1, pencil.getBarcode(), acme.getId(), MovementType.IN, 5, day);
        StockMovement same = new StockMovement(1, pencil.getBarcode(), acme.getId(), MovementType.IN, 5, day);

        assertEquals(a, same);
        assertEquals(a.hashCode(), same.hashCode());

        assertNotEquals(a, new StockMovement(2, pencil.getBarcode(), acme.getId(), MovementType.IN, 5, day));
        assertNotEquals(a, new StockMovement(1, pencil.getBarcode(), acme.getId(), MovementType.IN, 6, day));
        assertNotEquals(a, new StockMovement(1, pencil.getBarcode(), acme.getId(), MovementType.IN, 5, day.plusDays(1)));
        assertNotEquals(a, new StockMovement(1, pencil.getBarcode(), null, MovementType.OUT, 5, day));
    }
}
