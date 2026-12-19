package com.homework;

import java.time.LocalDateTime;

import static com.homework.Main.*;

public class InventoryService {

    public synchronized void increaseStock(Product product, Supplier supplier, int quantity) {
        int id = createUniqueMovementID();
        product.incrementStock(quantity);
        var movement =  new StockMovement(id, product, supplier,
                MovementType.IN, quantity, LocalDateTime.now());


        movements.put(id, movement);
    }

    public synchronized void decreaseStock(Product product, Supplier supplier, int quantity) {
        int id = createUniqueMovementID();
        product.decrementStock(quantity);
        var movement = new StockMovement(id, product, supplier,
                MovementType.OUT, quantity, LocalDateTime.now());

        movements.put(id, movement);
    }
}
