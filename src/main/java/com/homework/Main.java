package com.homework;

import com.homework.repositories.ProductRepository;
import com.homework.repositories.StockMovementRepository;
import com.homework.repositories.SupplierRepository;

import java.io.IOException;
import java.nio.file.Path;


public class Main {
    public static ProductRepository products;
    public static SupplierRepository suppliers;
    public static StockMovementRepository movements;

    static void main(String[] args) {
        Application app;
        try {
            app = new Application(Path.of("save"));   // --data-dir ile değişecek
        } catch (IOException e) {
            System.err.println("Cannot use data directory: " + e.getMessage());
            System.exit(1);
            return;
        }

        try {
            products = new ProductRepository(app.getMapper(), app.getDataDir());
            suppliers = new SupplierRepository(app.getMapper(), app.getDataDir());
            movements = new StockMovementRepository(app.getMapper(), app.getDataDir());
            // AutoSaver + komut döngüsü
        } catch (RuntimeException e) {
            System.err.println("Startup failed: " + e.getMessage());
            System.exit(1);
        }
    }
}