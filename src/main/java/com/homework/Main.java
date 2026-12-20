package com.homework;

import com.homework.repositories.ProductRepository;
import com.homework.repositories.StockMovementRepository;
import com.homework.repositories.SupplierRepository;
import com.homework.services.AutoSaveService;
import com.homework.services.InventoryService;
import com.homework.services.ReportService;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static java.lang.System.out;
import static java.lang.System.err;
import static java.lang.System.in;


public class Main {

    static Path dataDir;
    static String version = "1.0.0";
    static String help = """
                            Options:
                                --help: shows this page
                                --version: shows version
                                --data-dir <dir>: specifies where the files stored
                            
                            Environment:
                                AUTOSAVE_SECONDS auto-save period in seconds (default: 60)
                            """;

    static void main(String[] args) {

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help" -> {
                    out.print(help);
                    System.exit(0);
                }
                case "--version" -> {
                    out.println(version);
                    System.exit(0);
                }
                case "--data-dir" -> {
                    if (i + 1 >= args.length) {
                        err.println("--data-dir requires a value");
                        err.print(help);
                        System.exit(2);
                    }
                    dataDir = Path.of(args[++i]);
                }
                default -> {
                    err.println("Unknown argument: " + args[i]);
                    err.print(help);
                    System.exit(2);
                }
            }
        }

        String raw = System.getenv().getOrDefault("AUTOSAVE_SECONDS", "60");
        long autoSaveSeconds = 0;
        try {
            autoSaveSeconds = Long.parseLong(raw.trim());
            if (autoSaveSeconds <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            err.println("AUTOSAVE_SECONDS must be a positive integer, got: " + raw);
            System.exit(2);
        }

        Application app = null;
        try {
            app = new Application(dataDir);
        } catch (IOException e) {
            System.err.println("Cannot use data directory: " + e.getMessage());
            System.exit(1);
        }

        try {
            var products = new ProductRepository(app.getMapper(), app.getDataDir());
            var suppliers = new SupplierRepository(app.getMapper(), app.getDataDir());
            var movements = new StockMovementRepository(app.getMapper(), app.getDataDir());
            var inventoryServices = new InventoryService(products, suppliers, movements);
            var reportService = new ReportService(products, movements);

            try (var autoSaver = new AutoSaveService(List.of(products, suppliers, movements), autoSaveSeconds)) {
                new Cli(inventoryServices, reportService, products, suppliers,
                        in, out, err).run();
            }
            System.exit(1);

        } catch (RuntimeException e) {
            System.err.println("Startup failed: " + e.getMessage());
            System.exit(1);
        }
    }
}