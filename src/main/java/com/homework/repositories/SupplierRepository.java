package com.homework.repositories;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.homework.entities.Supplier;
import com.homework.annotations.save.Save;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public final class SupplierRepository implements Repository<Supplier, Integer> {
    private final Repository<Supplier, Integer> repository;
    private final AtomicInteger lastId;

    public SupplierRepository(ObjectMapper mapper, Path dataDir) {
        Save save = Supplier.class.getAnnotation(Save.class);

        if (save == null) {
            throw new RuntimeException("Save annotation is null");
        }

        var savePath = dataDir.resolve("StockMovements." + save.value());

        if (Objects.equals(save.value(), "json")) {
            repository = new JsonFileRepository<>(
                    mapper, savePath, Supplier.class, Supplier::getId) {};
        } else if (Objects.equals(save.value(), "csv")) {

            repository = new CsvFileRepository<>(
                    savePath,
                    List.of("id", "name", "address", "phone", "email"),
                    s -> List.of(s.getId() + "", s.getName(), s.getAddress(), s.getPhone(), s.getEmail()),
                    list -> new Supplier(Integer.parseInt(list.get(0)), list.get(1), list.get(2), list.get(3), list.get(4)),
                    Supplier::getId
            ) {};
        } else {
            throw new IllegalStateException("Invalid save annotation value");
        }
        lastId = new AtomicInteger(repository.getAll().stream()
                .mapToInt(Supplier::getId)
                .max()
                .orElse(0));
    }

    public int nextId() {
        return lastId.incrementAndGet();
    }

    @Override
    public List<Supplier> getAll() {
        return repository.getAll();
    }

    @Override
    public void flush() {
        repository.flush();
    }

    @Override
    public Optional<Supplier> getById(Integer id) {
        return repository.getById(id);
    }

    @Override
    public void add(Supplier supplier) {
        repository.add(supplier);
    }

    @Override
    public void update(Supplier supplier) {
        repository.update(supplier);
    }

    @Override
    public void save(Supplier supplier) {
        repository.save(supplier);
    }

    @Override
    public void remove(Integer id) {
        repository.remove(id);
    }
}
