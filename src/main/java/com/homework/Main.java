package com.homework;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.homework.repositories.ProductRepository;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    public static Map<Integer, StockMovement> movements = new ConcurrentHashMap<>();

    public static final AtomicInteger counter = new AtomicInteger(0);

    public static ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule()) // for LocalDateTime
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS) // for serialization readability
            .enable(SerializationFeature.INDENT_OUTPUT); // for serialization readability

    public static ProductRepository productRepository = new ProductRepository(mapper, Path.of("save/products"));


    public static int createUniqueMovementID() {
        return counter.incrementAndGet();
    }


    static void main() throws Exception {

    }
}