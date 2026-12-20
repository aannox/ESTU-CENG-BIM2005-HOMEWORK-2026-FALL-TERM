package com.homework;

import com.homework.annotations.save.CsvExportable;
import com.homework.annotations.save.CsvUtil;
import com.homework.entities.Product;
import com.homework.entities.Supplier;
import com.homework.repositories.ProductRepository;
import com.homework.repositories.SupplierRepository;
import com.homework.services.InventoryService;
import com.homework.services.ReportService;
import com.homework.services.StockResult;

import java.io.*;
import java.nio.file.Path;
import java.util.*;

public final class Cli {

    @FunctionalInterface
    private interface Handler {
        void run(Map<String, String> options);
    }

    private static final String HELP = """
            Commands:
              product add --barcode <b> --name <n> --price <p> [--stock <s>] [--threshold <t>]
              product list
              product find --barcode <b>
              product search [--name <text>] [--low]
              product update --barcode <b> [--name <n>] [--price <p>] [--threshold <t>]
              product remove --barcode <b>
              supplier add --name <n> [--address <a>] [--phone <p>] [--email <e>]
              supplier list
              supplier find --id <id>
              supplier update --id <id> [--name <n>] [--address <a>] [--phone <p>] [--email <e>]
              supplier remove --id <id>
              stock in --barcode <b> --supplier <id> --qty <n>
              stock out --barcode <b> --qty <n>
              report low-stock
              report best-selling [--limit <n>] [--csv <file>]
              report top-revenue [--limit <n>] [--csv <file>]
              help
              exit
            """;

    private final InventoryService service;
    private final ReportService reports;
    private final ProductRepository products;
    private final SupplierRepository suppliers;
    private final BufferedReader in;
    private final PrintStream out;
    private final PrintStream err;
    private final Map<String, Handler> handlers = new LinkedHashMap<>();

    public Cli(InventoryService service, ReportService reports,
               ProductRepository products, SupplierRepository suppliers,
               InputStream in, PrintStream out, PrintStream err) {
        this.service = service;
        this.reports = reports;
        this.products = products;
        this.suppliers = suppliers;
        this.in = new BufferedReader(new InputStreamReader(in));
        this.out = out;
        this.err = err;

        handlers.put("product add", this::productAdd);
        handlers.put("product list", o -> printProducts(products.getAll()));
        handlers.put("product find", this::productFind);
        handlers.put("product search", this::productSearch);
        handlers.put("product update", this::productUpdate);
        handlers.put("product remove", this::productRemove);
        handlers.put("supplier add", this::supplierAdd);
        handlers.put("supplier list", o -> printSuppliers(suppliers.getAll()));
        handlers.put("supplier find", this::supplierFind);
        handlers.put("supplier update", this::supplierUpdate);
        handlers.put("supplier remove", this::supplierRemove);
        handlers.put("stock in", this::stockIn);
        handlers.put("stock out", this::stockOut);
        handlers.put("help", o -> out.print(HELP));
        handlers.put("report low-stock", this::lowStockReport);
        handlers.put("report best-selling", o -> salesReport("Best-selling products", reports.bestSelling(limit(o)), o));
        handlers.put("report top-revenue", o -> salesReport("Top revenue products", reports.topRevenue(limit(o)), o));
    }

    public void run() {
        prompt();
        try {
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.equals("exit")) return;
                if (!line.isEmpty()) execute(line);
                prompt();
            }
        } catch (IOException e) {
            err.println("Cannot read input: " + e.getMessage());
        }
    }

    private void prompt() {
        out.print("inventory> ");
        out.flush();
    }

    private void execute(String line) {
        try {
            List<String> tokens = tokenize(line);
            if (tokens.isEmpty()) return;

            Handler handler;
            int used;
            String two = tokens.size() >= 2 ? tokens.get(0) + " " + tokens.get(1) : null;
            if (two != null && handlers.containsKey(two)) {
                handler = handlers.get(two);
                used = 2;
            } else if (handlers.containsKey(tokens.get(0))) {
                handler = handlers.get(tokens.get(0));
                used = 1;
            } else {
                err.println("Unknown command: " + line + " (type 'help')");
                return;
            }
            handler.run(parseOptions(tokens.subList(used, tokens.size())));
        } catch (NoSuchElementException | IllegalStateException | IllegalArgumentException e) {
            err.println("Error: " + e.getMessage());
        } catch (UncheckedIOException e) {
            err.println("Storage error: " + e.getMessage());
        } catch (RuntimeException e) {
            err.println("Unexpected error: " + e);
        }
    }



    // Product commands
    private void productAdd(Map<String, String> o) {
        String barcode = require(o, "barcode");
        products.add(new Product(barcode, require(o, "name"), requireDouble(o, "price"),
                optInt(o, "stock", 0), optInt(o, "threshold", 0)));
        out.println("Product added: " + barcode);
    }

    private void productFind(Map<String, String> o) {
        out.println(format(findProduct(require(o, "barcode"))));
    }

    private void productSearch(Map<String, String> o) {
        String name = o.get("name");
        boolean low = o.containsKey("low");
        List<Product> found = products.getAll().stream()
                .filter(p -> name == null
                        || p.getName().toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT)))
                .filter(p -> !low || p.getStock() <= p.getLowStockThreshold())
                .sorted(Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        printProducts(found);
    }

    private void productUpdate(Map<String, String> o) {
        String barcode = require(o, "barcode");
        if (!o.containsKey("name") && !o.containsKey("price") && !o.containsKey("threshold")) {
            throw new IllegalArgumentException("Nothing to update: give --name, --price or --threshold");
        }
        Product old = findProduct(barcode);
        products.update(new Product(barcode,
                o.containsKey("name") ? require(o, "name") : old.getName(),
                o.containsKey("price") ? requireDouble(o, "price") : old.getPrice(),
                old.getStock(),
                o.containsKey("threshold") ? requireInt(o, "threshold") : old.getLowStockThreshold()));
        out.println("Product updated: " + barcode);
    }

    private void productRemove(Map<String, String> o) {
        String barcode = require(o, "barcode");
        service.removeProduct(barcode);
        out.println("Product removed: " + barcode);
    }



    // Supplier commands
    private void supplierAdd(Map<String, String> o) {
        Supplier s = new Supplier(suppliers.nextId(), require(o, "name"),
                o.get("address"), o.get("phone"), o.get("email"));
        suppliers.add(s);
        out.println("Supplier " + s.getId() + " added.");
    }

    private void supplierFind(Map<String, String> o) {
        out.println(format(findSupplier(requireInt(o, "id"))));
    }

    private void supplierUpdate(Map<String, String> o) {
        int id = requireInt(o, "id");
        if (!o.containsKey("name") && !o.containsKey("address")
                && !o.containsKey("phone") && !o.containsKey("email")) {
            throw new IllegalArgumentException("Nothing to update: give --name, --address, --phone or --email");
        }
        Supplier old = findSupplier(id);
        suppliers.update(new Supplier(id,
                o.containsKey("name") ? require(o, "name") : old.getName(),
                o.containsKey("address") ? o.get("address") : old.getAddress(),
                o.containsKey("phone") ? o.get("phone") : old.getPhone(),
                o.containsKey("email") ? o.get("email") : old.getEmail()));
        out.println("Supplier updated: " + id);
    }

    private void supplierRemove(Map<String, String> o) {
        int id = requireInt(o, "id");
        service.removeSupplier(id);
        out.println("Supplier removed: " + id);
    }



    // Stock commands
    private void stockIn(Map<String, String> o) {
        printResult(service.stockIn(require(o, "barcode"), requireInt(o, "supplier"), requireInt(o, "qty")));
    }

    private void stockOut(Map<String, String> o) {
        printResult(service.stockOut(require(o, "barcode"), requireInt(o, "qty")));
    }

    private void printResult(StockResult r) {
        out.println("Movement " + r.movement().id() + " recorded. Stock now: " + r.newStock());
        if (r.lowStock()) {
            out.println("WARNING: low stock for " + r.movement().productBarcode());
        }
    }



    // Lookups and printing
    private Product findProduct(String barcode) {
        return products.getById(barcode)
                .orElseThrow(() -> new NoSuchElementException("Product not found: " + barcode));
    }

    private Supplier findSupplier(int id) {
        return suppliers.getById(id)
                .orElseThrow(() -> new NoSuchElementException("Supplier not found: " + id));
    }

    private void printProducts(List<Product> list) {
        if (list.isEmpty()) {
            out.println("No products.");
        } else {
            list.forEach(p -> out.println(format(p)));
        }
    }

    private void printSuppliers(List<Supplier> list) {
        if (list.isEmpty()) {
            out.println("No suppliers.");
        } else {
            list.forEach(s -> out.println(format(s)));
        }
    }

    private static String format(Product p) {
        return String.format(Locale.ROOT, "%s | %s | %.2f | stock %d (min %d)",
                p.getBarcode(), p.getName(), p.getPrice(), p.getStock(), p.getLowStockThreshold());
    }

    private static String format(Supplier s) {
        return s.getId() + " | " + s.getName() + " | " + Objects.toString(s.getAddress(), "-")
                + " | " + Objects.toString(s.getPhone(), "-") + " | " + Objects.toString(s.getEmail(), "-");
    }



    // Parsing
    static List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        boolean has = false;

        for (char c : line.toCharArray()) {
            if (c == '"') {
                quoted = !quoted;
                has = true;
            } else if (Character.isWhitespace(c) && !quoted) {
                if (has) {
                    tokens.add(current.toString());
                    current.setLength(0);
                    has = false;
                }
            } else {
                current.append(c);
                has = true;
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Unclosed quote");
        }
        if (has) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private static Map<String, String> parseOptions(List<String> tokens) {
        Map<String, String> options = new HashMap<>();
        for (int i = 0; i < tokens.size(); i++) {
            String key = tokens.get(i);
            if (!key.startsWith("--") || key.length() == 2) {
                throw new IllegalArgumentException("Unexpected argument: " + key);
            }
            boolean hasValue = i + 1 < tokens.size() && !tokens.get(i + 1).startsWith("--");
            options.put(key.substring(2), hasValue ? tokens.get(++i) : "");
        }
        return options;
    }

    private static String require(Map<String, String> o, String key) {
        String v = o.get(key);
        if (v == null || v.isBlank()) throw new IllegalArgumentException("Missing --" + key);
        return v;
    }

    private static int requireInt(Map<String, String> o, String key) {
        String v = require(o, key);
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + key + " must be an integer, got: " + v);
        }
    }

    private static int optInt(Map<String, String> o, String key, int fallback) {
        return o.containsKey(key) ? requireInt(o, key) : fallback;
    }

    private static double requireDouble(Map<String, String> o, String key) {
        String v = require(o, key);
        try {
            double d = Double.parseDouble(v.trim());
            if (!Double.isFinite(d)) throw new NumberFormatException();
            return d;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + key + " must be a number, got: " + v);
        }
    }

    // Reports

    private void lowStockReport(Map<String, String> o) {
        List<Product> low = reports.lowStock();
        printProducts(low);
        exportIfRequested(o, low);
    }

    private int limit(Map<String, String> o) {
        int n = optInt(o, "limit", 10);
        if (n <= 0) throw new IllegalArgumentException("--limit must be positive");
        return n;
    }

    private void salesReport(String title, List<ReportService.SalesRow> rows, Map<String, String> o) {
        if (rows.isEmpty()) {
            out.println("No sales yet.");
        } else {
            out.println(title + ":");
            rows.forEach(r -> out.println(String.format(Locale.ROOT, "%s | %s | sold %d | revenue %.2f",
                    r.product().getBarcode(), r.product().getName(), r.quantity(), r.revenue())));
        }
        exportIfRequested(o, rows);
    }

    private void exportIfRequested(Map<String, String> o, List<? extends CsvExportable> rows) {
        if (!o.containsKey("csv")) return;
        Path file = Path.of(require(o, "csv"));
        CsvUtil.write(file, rows);
        out.println("Exported to " + file);
    }
}