package com.homework.repositories;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homework.enums.MovementType;
import com.homework.entities.StockMovement;
import com.homework.annotations.save.Save;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public class StockMovementRepository implements Repository<StockMovement, Integer> {
    private final Repository<StockMovement, Integer> repository;
    private final AtomicInteger lastId;


    public StockMovementRepository(ObjectMapper mapper, Path dataDir) {
        Save save = StockMovement.class.getAnnotation(Save.class);

        if (save == null) {
            throw new NullPointerException("Save annotation isn' exist");
        }

        var savePath = dataDir.resolve("StockMovements." + save.value());

        if (Objects.equals(save.value(), "json")) {
            repository = new JsonFileRepository<>(
                    mapper, savePath, StockMovement.class, StockMovement::id) {};
        } else if  (Objects.equals(save.value(), "csv")) {

            repository = new CsvFileRepository<>(
                    savePath,
                    List.of("id", "productBarcode", "supplierId", "type", "quantity", "date"),
                    sm -> Arrays.asList(
                            String.valueOf(sm.id()),
                            sm.productBarcode(),
                            sm.supplierId() == null ? null : String.valueOf(sm.supplierId()),
                            sm.type().name(),
                            String.valueOf(sm.quantity()),
                            sm.date().toString()),
                    r -> new StockMovement(
                            Integer.parseInt(r.get(0)),
                            r.get(1),
                            r.get(2).isEmpty() ? null : Integer.valueOf(r.get(2)),
                            MovementType.valueOf(r.get(3)),
                            Integer.parseInt(r.get(4)),
                            LocalDateTime.parse(r.get(5))),
                    StockMovement::id
            ) {};
        } else {
            throw new IllegalArgumentException("Invalid save annotation value");
        }
        int max = repository.getAll().stream()
                .mapToInt(StockMovement::id)
                .max()
                .orElse(0);
        lastId = new AtomicInteger(max);
    }

    public int nextId() {
        return lastId.incrementAndGet();
    }


    @Override
    public List<StockMovement> getAll() {
        return repository.getAll();
    }

    @Override
    public void flush() {
        repository.flush();
    }

    @Override
    public Optional<StockMovement> getById(Integer id) {
        return repository.getById(id);
    }

    @Override
    public void add(StockMovement stockMovement) {
        repository.add(stockMovement);
    }

    @Override
    public void update(StockMovement stockMovement) {
        repository.update(stockMovement);
    }

    @Override
    public void save(StockMovement stockMovement) {
        repository.save(stockMovement);
    }

    @Override
    public void remove(Integer id) {
        repository.remove(id);
    }
}
