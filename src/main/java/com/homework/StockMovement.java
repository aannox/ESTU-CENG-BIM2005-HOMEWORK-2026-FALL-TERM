package com.homework;

import com.homework.annotations.CsvExportable;
import com.homework.annotations.save.Save;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@Save("csv")
public record StockMovement(
        int id,
        Product product,
        Supplier supplier,
        MovementType type,
        int quantity,
        LocalDateTime date
) implements CsvExportable {

    public StockMovement {
        Objects.requireNonNull(product, "Product is required");
        Objects.requireNonNull(type, "Movement type is required");
        Objects.requireNonNull(date, "Date is required");

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        if (type == MovementType.IN && supplier == null) {
            throw new IllegalArgumentException("IN movement requires a supplier");
        }
    }

    @Override
    public List<String> csvHeader() {
        return List.of("id", "barcode", "productName", "supplier", "type", "quantity", "date");
    }

    @Override
    public List<String> csvRow() {
        return Arrays.asList(
                String.valueOf(id),
                product.getBarcode(),
                product.getName(),
                supplier == null ? "" : String.valueOf(supplier.getName()),
                type.name(),
                String.valueOf(quantity),
                date.toString()
        );
    }
}

enum MovementType { IN, OUT }
