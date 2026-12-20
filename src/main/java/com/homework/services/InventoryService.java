package com.homework.services;

import com.homework.enums.MovementType;
import com.homework.entities.Product;
import com.homework.entities.StockMovement;
import com.homework.entities.Supplier;

import java.time.LocalDateTime;

import static com.homework.Main.*;

public class InventoryService {

    public synchronized void increaseStock(Product product, Supplier supplier, int quantity) {
        int id = movements.nextId();
        product.incrementStock(quantity);
        var movement = new StockMovement(id, product.getBarcode(), supplier.getId(),
                MovementType.IN, quantity, LocalDateTime.now());


        movements.add(movement);
    }

    public synchronized void decreaseStock(Product product, Supplier supplier, int quantity) {
        int id = movements.nextId();
        product.decrementStock(quantity);
        var movement = new StockMovement(id, product.getBarcode(), supplier.getId(),
                MovementType.OUT, quantity, LocalDateTime.now());

        movements.add(movement);
    }
}
