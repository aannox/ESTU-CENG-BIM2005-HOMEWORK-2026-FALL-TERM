package com.homework.repositories;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homework.Product;
import com.homework.annotations.save.Save;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ProductRepository implements Repository<Product, String> {

    private final Repository<Product, String> repository;
    private final Map<String, Product> productMap = new ConcurrentHashMap<>();

    public ProductRepository(ObjectMapper mapper, Path savePath)  {
        Save save = Product.class.getAnnotation(Save.class);

        if (save == null) {
            throw new RuntimeException("Save annotation is null");
        }

        if (Objects.equals(save.value(),"json")) {
            repository = new JsonFileRepository<>(
                    mapper, savePath, Product.class, Product::getBarcode) {};
        } else if (Objects.equals(save.value(),"csv")) {

            repository = new CsvFileRepository<>(
                    savePath,
                    List.of("barcode", "name", "price", "stock", "lowStockThreshold"),
                    p -> List.of(p.getBarcode(), p.getName(),
                                "" + p.getPrice(), "" + p.getStock(), "" + p.getLowStockThreshold()),

                    list -> new Product(list.get(0), list.get(1), Double.parseDouble(list.get(2)),
                                    Integer.parseInt(list.get(3)), Integer.parseInt(list.get(4))),

                    Product::getBarcode) {};
        } else {
            throw new IllegalStateException("Invalid save annotation value");
        }
    }

    public Optional<Product> getByBarcode(String barcode) {
        return repository.getById(barcode);
    }




    @Override
    public List<Product> getAll() {
        return repository.getAll();
    }

    @Override
    public void flush() {
        repository.flush();
    }

    @Override
    public Optional<Product> getById(String barcode) {
        return getByBarcode(barcode);
    }

    @Override
    public void add(Product product) {
        repository.add(product);
    }

    @Override
    public void update(Product product) {
        repository.update(product);
    }

    @Override
    public void save(Product product) {
        repository.save(product);
    }

    @Override
    public void remove(String barcode) {
        repository.remove(barcode);
    }
}
