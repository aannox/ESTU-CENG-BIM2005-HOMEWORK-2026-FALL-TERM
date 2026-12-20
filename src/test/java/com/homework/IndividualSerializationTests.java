package com.homework;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.homework.entities.Product;
import com.homework.entities.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;


import static org.junit.jupiter.api.Assertions.*;

public class IndividualSerializationTests {
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @TempDir
    private Path tempDir;


    // unit test for jackson compatibility of Supplier class
    @Test
    void supplierSerializationTest() throws Exception {
        Supplier ctorObj = new Supplier(1, "ABC Ltd", null ,"+905551234567", null);

        Supplier jsonObj = mapper.readValue(mapper.writeValueAsString(ctorObj), Supplier.class);

        assertEquals(1, jsonObj.getId());
        assertEquals("ABC Ltd", jsonObj.getName());
        assertEquals("+905551234567", jsonObj.getPhone());
    }

    // unit test for jackson compatibility of Product class
    @Test
    void productSerializationTest() throws Exception {
        Product ctorObj = new Product("1234567890", "apple",
                3.50, 20, 5);

        Product jsonObj = mapper.readValue(mapper.writeValueAsString(ctorObj), Product.class);

        assertEquals("1234567890", jsonObj.getBarcode());
        assertEquals("apple", jsonObj.getName());
        assertEquals(3.50, jsonObj.getPrice());
        assertEquals(20, jsonObj.getStock());
        assertEquals(5, jsonObj.getLowStockThreshold());
    }
}
