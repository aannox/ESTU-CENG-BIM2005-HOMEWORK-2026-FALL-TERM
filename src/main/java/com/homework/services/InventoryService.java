package com.homework.services;

import com.homework.enums.MovementType;
import com.homework.entities.Product;
import com.homework.entities.StockMovement;
import com.homework.entities.Supplier;
import com.homework.repositories.ProductRepository;
import com.homework.repositories.StockMovementRepository;
import com.homework.repositories.SupplierRepository;

import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.Objects;

import static com.homework.Main.*;

public class InventoryService {

    private final ProductRepository products;
    private final SupplierRepository suppliers;
    private final StockMovementRepository movements;


    public InventoryService(ProductRepository products,
                            SupplierRepository suppliers,
                            StockMovementRepository movements) {
        this.products = products;
        this.suppliers = suppliers;
        this.movements = movements;
    }


    public synchronized StockResult stockIn(String barcode, int supplierId, int quantity) {
        Product product = findProduct(barcode);
        suppliers.getById(supplierId).orElseThrow(
                () -> new NoSuchElementException("Supplier not found: " + supplierId));

        var movement = new StockMovement(movements.nextId(), barcode, supplierId,
                MovementType.IN, quantity, LocalDateTime.now());

        movements.add(movement);
        product.incrementStock(quantity);
        products.update(product);

        return new StockResult(movement, product.getStock(), isLow(product));
    }

    public synchronized StockResult stockOut(String barcode, int quantity) {
        Product product = findProduct(barcode);
        if (quantity > product.getStock()) {
            throw new IllegalStateException("Insufficient stock for " + barcode
                    + ": available " + product.getStock() + ", requested " + quantity);
        }

        var movement = new StockMovement(movements.nextId(), barcode, null,
                MovementType.OUT, quantity, LocalDateTime.now());

        movements.add(movement);
        product.decrementStock(quantity);
        products.update(product);

        return new StockResult(movement, product.getStock(), isLow(product));
    }

    private Product findProduct(String barcode) {
        return products.getById(barcode).orElseThrow(
                () -> new NoSuchElementException("Product not found: " + barcode));
    }

    private static boolean isLow(Product p) {
        return p.getStock() <= p.getLowStockThreshold();
    }

    public synchronized void removeProduct(String barcode) {
        boolean used = movements.getAll().stream()
                .anyMatch(m -> Objects.equals(m.productBarcode(), barcode));

        if (used) {
            throw new IllegalStateException("Product has stock movements and cannot be removed");
        }
        products.remove(barcode);
    }

    public synchronized void removeSupplier(int id) {
        boolean used = movements.getAll().stream()
                .anyMatch(m -> Objects.equals(m.supplierId(), id));
        if (used) {
            throw new IllegalStateException(
                    "Supplier has stock movements and cannot be deleted: " + id);
        }
        suppliers.remove(id);
    }

}

