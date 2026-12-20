package com.homework.entities;

import com.homework.enums.MovementType;
import com.homework.annotations.save.CsvExportable;
import com.homework.annotations.save.Save;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@Save("csv")
public record StockMovement(
        int id,
        String productBarcode,
        Integer supplierId,
        MovementType type,
        int quantity,
        LocalDateTime date
) implements CsvExportable {

    public StockMovement {
        Objects.requireNonNull(productBarcode, "Product Barcode is required");
        Objects.requireNonNull(type, "Movement type is required");
        Objects.requireNonNull(date, "Date is required");

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        if (type == MovementType.IN && supplierId == null) {
            throw new IllegalArgumentException("IN movement requires a supplier");
        }
    }

    @Override
    public List<String> csvHeader() {
        return List.of("id", "productBarcode", "supplierId", "type", "quantity", "date");
    }

    @Override
    public List<String> csvRow() {
        return Arrays.asList(
                String.valueOf(id),
                productBarcode,
                supplierId == null ? "" : String.valueOf(supplierId),
                type.name(),
                String.valueOf(quantity),
                date.toString()
        );
    }
}