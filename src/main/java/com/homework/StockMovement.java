package com.homework;

import com.homework.annotations.CsvExportable;
import com.homework.annotations.save.Save;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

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
