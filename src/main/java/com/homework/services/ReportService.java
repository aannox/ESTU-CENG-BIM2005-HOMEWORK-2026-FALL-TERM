package com.homework.services;

import com.homework.annotations.save.CsvExportable;
import com.homework.entities.Product;
import com.homework.entities.StockMovement;
import com.homework.enums.MovementType;
import com.homework.repositories.ProductRepository;
import com.homework.repositories.StockMovementRepository;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public final class ReportService {

    public record SalesRow(Product product, int quantity, double revenue) implements CsvExportable {

        @Override
        public List<String> csvHeader() {
            return List.of("barcode", "name", "quantity", "revenue");
        }

        @Override
        public List<String> csvRow() {
            return Arrays.asList(product.getBarcode(), product.getName(), String.valueOf(quantity),
                    String.format(Locale.ROOT, "%.2f", revenue));
        }
    }

    private final ProductRepository products;
    private final StockMovementRepository movements;

    public ReportService(ProductRepository products, StockMovementRepository movements) {
        this.products = products;
        this.movements = movements;
    }

    public List<Product> lowStock() {
        return products.getAll().stream()
                .filter(p -> p.getStock() <= p.getLowStockThreshold())
                .sorted(Comparator.comparingInt(Product::getStock)
                        .thenComparing(Product::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public List<SalesRow> bestSelling(int limit) {
        return sales().stream()
                .sorted(Comparator.comparingInt(SalesRow::quantity).reversed()
                        .thenComparing(r -> r.product().getName()))
                .limit(limit)
                .toList();
    }

    public List<SalesRow> topRevenue(int limit) {
        return sales().stream()
                .sorted(Comparator.comparingDouble(SalesRow::revenue).reversed()
                        .thenComparing(r -> r.product().getName()))
                .limit(limit)
                .toList();
    }

    private List<SalesRow> sales() {
        Map<String, Integer> soldByBarcode = movements.getAll().stream()
                .filter(m -> m.type() == MovementType.OUT)
                .collect(Collectors.groupingBy(
                        StockMovement::productBarcode,
                        Collectors.summingInt(StockMovement::quantity)));

        return soldByBarcode.entrySet().stream()
                .flatMap(e -> products.getById(e.getKey()).stream()
                        .map(p -> new SalesRow(p, e.getValue(), e.getValue() * p.getPrice())))
                .toList();
    }
}