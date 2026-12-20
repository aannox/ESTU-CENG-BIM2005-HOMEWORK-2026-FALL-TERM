package com.homework.entities;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.homework.annotations.save.CsvExportable;
import com.homework.annotations.save.Save;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@Save("csv")
public class Product implements CsvExportable {

    private final String barcode;
    private String name;
    private double price;
    private int stock;
    private int lowStockThreshold;

    @JsonCreator
    public Product(@JsonProperty("barcode") String barcode,
                   @JsonProperty("name") String name,
                   @JsonProperty("price") double price,
                   @JsonProperty("stock") int stock,
                   @JsonProperty("lowStockThreshold") int lowStockThreshold) {
        this.barcode = validateBarcode(barcode);
        setName(name);
        setPrice(price);
        setStock(stock);
        setLowStockThreshold(lowStockThreshold);
    }


    public String getBarcode() {
        return barcode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        name = normalize(name);
        if (name == null) {
            throw new IllegalArgumentException("Name cannot be empty");
        }
        this.name = name;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        if (Double.isNaN(price) || Double.isInfinite(price) || price < 0) {
            throw new IllegalArgumentException("Price must be a non-negative number");
        }
        this.price = price;
    }

    public int getStock() {
        return stock;
    }

    private void setStock(int stock) {
        if  (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        this.stock = stock;
    }

    public int getLowStockThreshold() {
        return lowStockThreshold;
    }

    public void setLowStockThreshold(int lowStockThreshold) {
        if (lowStockThreshold < 0) {
            throw new IllegalArgumentException("lowStockThreshold cannot be negative");
        }
        this.lowStockThreshold = lowStockThreshold;
    }



    // stock operations

    public void incrementStock(int quantity) {
        if  (quantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
        if (quantity == 0) {
            System.err.println("[WARNING] Increasing stock with 0");
            return;
        }
        this.stock += quantity;
    }

    public void decrementStock(int quantity) {
        if  (quantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
        if (quantity == 0) {
            System.err.println("[WARNING] Decreasing stock with 0");
            return;
        }
        if (this.stock >= quantity) {
            this.stock -= quantity;
        } else  {
            throw new IllegalStateException("Insufficient stock: requested "
                    + quantity + ", available " + stock);
        }
    }



    // private methods

    private static String normalize(String s) {
        if (s == null) {
            return null;
        }
        s = s.trim();
        return s.isEmpty() ? null : s;
    }

    private static String validateBarcode(String barcode) {
        if (barcode == null) {
            throw new IllegalArgumentException("Barcode cannot be null");
        }
        barcode = barcode.trim();
        if (barcode.length() < 8 || barcode.length() > 13
                || !barcode.chars().allMatch(c -> '0' <= c && c <= '9')) {
            throw new IllegalArgumentException("Barcode must be 8-13 digits");
        }

        return barcode;
    }

    @Override
    public List<String> csvHeader() {
        return Arrays.asList("barcode", "name", "price", "stock", "lowStockThreshold");
    }

    @Override
    public List<String> csvRow() {
        return Arrays.asList(
                barcode,
                name,
                Double.toString(price),
                Integer.toString(stock),
                Integer.toString(lowStockThreshold
        ));
    }

    @Override
    public String toString() {
        return barcode + " " + name + " " + price + " " + stock + " " + lowStockThreshold;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof  Product other)) return false;
        return Objects.equals(barcode, other.barcode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(barcode);
    }

}
