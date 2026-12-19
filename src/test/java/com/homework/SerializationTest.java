package com.homework;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;


public class SerializationTest {
    private final ObjectMapper mapper = new ObjectMapper();


    @Test
    void supplierSerializationTest() throws Exception {
        Supplier ctorObj = Supplier.withPhone(1, "ABC Ltd", "+905551234567");

        Supplier jsonObj = mapper.readValue(mapper.writeValueAsString(ctorObj), Supplier.class);

        assertEquals(1, jsonObj.getId());
        assertEquals("ABC Ltd", jsonObj.getName());
        assertEquals("+905551234567", jsonObj.getPhone());
    }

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

    @Test
    void testBrokenJson() {
        String bad = """
                    {
                        "barcode": "123",
                        "name": "apricot",
                        "price": 1.0,
                        "stock": "10",
                        "lowStockThreshold": 1
                    }
                    """;
        try {
            mapper.readValue(bad, Product.class);
        } catch (Exception e) {
            assertNotEquals("Barcode must be 8-13 digits", e.getMessage());
        }
    }
}
