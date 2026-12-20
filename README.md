# Inventory and Stock Management

A small management information system for a shop's inventory that runs in the terminal.
It manages **products**, **suppliers** and **stock movements** (stock in from a supplier, stock out
for a sale), warns when a product runs low, and produces reports about low stock, best-selling
products and revenue. All data is stored in files and read back when the program starts.

Built with Java 25 and Maven. The only runtime dependency is Jackson (JSON).

## Requirements

- JDK 25
- Nothing else: Maven is provided by the wrapper (`mvnw` / `mvnw.cmd`).

## Build

```
./mvnw clean package      # Windows: mvnw.cmd clean package
./mvnw test               # runs only the JUnit tests
```

`package` runs the tests and builds one runnable jar in `target/`.

## Run

```
java -jar target/inventory.jar --data-dir "save/"
```

| Option | Meaning |
|---|---|
| `--help` | Show usage and exit |
| `--version` | Show the version and exit |
| `--data-dir <dir>` | Folder where the data files are stored (default: `./save`) |

| Environment variable | Meaning |
|---|---|
| `AUTOSAVE_SECONDS` | Auto-save period in seconds (default: `60`, must be a positive integer) |

Exit codes: `0` success, `2` wrong usage (unknown option, missing value, invalid `AUTOSAVE_SECONDS`),
`1` the data directory cannot be used or the data files cannot be read (for example a corrupt file).
Results are printed to stdout, errors to stderr.

After start-up the program shows an `inventory>` prompt. Type `help` to list all commands and
`exit` to quit.

### Where the data is stored

| File (inside the data folder) | Content | Format |
|---|---|---|
| `Products.csv` | all products | CSV |
| `Suppliers.json` | all suppliers | JSON |
| `StockMovements.csv` | every stock in / stock out | CSV |

- The format of each entity is chosen by our own annotation: `@Save("csv")` or `@Save("json")` on the
  entity class. Changing the value on `Product`, `Supplier` or `StockMovement` switches that entity to
  the other format, no other code changes are needed.
- Files are loaded at start-up (a missing file just means "no data yet").
- Changes are kept in memory and written by a background task every `AUTOSAVE_SECONDS` seconds.
  `exit` stops the task and saves one last time.
- A save writes a temporary file first and then moves it over the real file with `ATOMIC_MOVE`, so a
  crash in the middle of a save cannot leave a half-written file.

## Business rules

- A product has a barcode of **8 to 13 digits** (unique, cannot change), a name, a price (>= 0),
  a stock (>= 0) and a low-stock threshold (>= 0).
- The stock of a product only changes through `stock in` and `stock out`. `product update` cannot change it.
- **Stock in** needs an existing product and an existing supplier, and a positive quantity.
- **Stock out** needs an existing product and a positive quantity that is not more than the current stock.
- A product is **low on stock** when `stock <= threshold`. Every movement that leaves the product in
  that state prints a warning.
- Every movement is recorded with an automatic id and the current date and time.
- A product or supplier that has stock movements **cannot be removed**, so the history always stays valid.
- Supplier phone numbers contain only digits (an optional `+` at the start); e-mail addresses need an `@`
  and a domain with a dot. Names are required.
- Sales reports count only `OUT` movements. Revenue is quantity sold multiplied by the product's
  current price.

## Commands

Values with spaces need double quotes, for example `--name "Acme Ltd"`.

### General

| Command | Description |
|---|---|
| `help` | List all commands |
| `exit` | Save and quit |

### Products (full CRUD)

| Command | Description |
|---|---|
| `product add --barcode <b> --name <n> --price <p> [--stock <s>] [--threshold <t>]` | Add a product (stock and threshold default to 0) |
| `product list` | List all products |
| `product find --barcode <b>` | Show one product |
| `product search [--name <text>] [--low]` | Search by part of the name (case-insensitive) and/or only low-stock products; sorted by name |
| `product update --barcode <b> [--name <n>] [--price <p>] [--threshold <t>]` | Change only the given fields |
| `product remove --barcode <b>` | Remove a product without stock movements |

### Suppliers (full CRUD)

| Command | Description |
|---|---|
| `supplier add --name <n> [--address <a>] [--phone <p>] [--email <e>]` | Add a supplier (id is created automatically) |
| `supplier list` | List all suppliers |
| `supplier find --id <id>` | Show one supplier |
| `supplier update --id <id> [--name <n>] [--address <a>] [--phone <p>] [--email <e>]` | Change only the given fields |
| `supplier remove --id <id>` | Remove a supplier without stock movements |

### Stock

| Command | Description |
|---|---|
| `stock in --barcode <b> --supplier <id> --qty <n>` | Receive goods from a supplier |
| `stock out --barcode <b> --qty <n>` | Sell or take goods out |

### Reports (all built with streams)

| Command | Description |
|---|---|
| `report low-stock [--csv <file>]` | Products with `stock <= threshold`, lowest stock first |
| `report best-selling [--limit <n>] [--csv <file>]` | Products with the most units sold (default limit 10) |
| `report top-revenue [--limit <n>] [--csv <file>]` | Products with the highest revenue (default limit 10) |

With `--csv <file>` the result is also written to a CSV file.

### Example session

```
$ java -jar target/inventory.jar --data-dir ./save
inventory> supplier add --name "Acme Ltd" --address Istanbul --phone +905551234567 --email sales@acme.com
Supplier 1 added.
inventory> supplier list
1 | Acme Ltd | Istanbul | +905551234567 | sales@acme.com
inventory> supplier update --id 1 --phone +905559999999
Supplier updated: 1
inventory> product add --barcode 12345678 --name Pencil --price 12.5 --stock 10 --threshold 3
Product added: 12345678
inventory> product add --barcode 45678901 --name Eraser --price 5 --threshold 2
Product added: 45678901
inventory> product list
12345678 | Pencil | 12.50 | stock 10 (min 3)
45678901 | Eraser | 5.00 | stock 0 (min 2)
inventory> product find --barcode 12345678
12345678 | Pencil | 12.50 | stock 10 (min 3)
inventory> product search --name pen
12345678 | Pencil | 12.50 | stock 10 (min 3)
inventory> product search --low
45678901 | Eraser | 5.00 | stock 0 (min 2)
inventory> product update --barcode 12345678 --price 13
Product updated: 12345678
inventory> stock in --barcode 45678901 --supplier 1 --qty 20
Movement 1 recorded. Stock now: 20
inventory> stock out --barcode 12345678 --qty 8
Movement 2 recorded. Stock now: 2
WARNING: low stock for 12345678
inventory> stock out --barcode 12345678 --qty 5
Error: Insufficient stock for 12345678: available 2, requested 5
inventory> report low-stock
12345678 | Pencil | 13.00 | stock 2 (min 3)
inventory> report best-selling
Best-selling products:
12345678 | Pencil | sold 8 | revenue 104.00
inventory> report top-revenue --limit 3 --csv top.csv
Top revenue products:
12345678 | Pencil | sold 8 | revenue 104.00
Exported to top.csv
inventory> product remove --barcode 12345678
Error: Product has stock movements and cannot be removed
inventory> supplier remove --id 1
Error: Supplier has stock movements and cannot be deleted: 1
inventory> product add --barcode 11112222 --name Notebook --price 30
Product added: 11112222
inventory> product remove --barcode 11112222
Product removed: 11112222
inventory> exit
```

Every mistake produces a clear message on stderr and the program keeps running, for example
`Error: Barcode must be 8-13 digits`, `Error: ID already exists: 12345678`,
`Error: Product not found: 99999999`, `Error: Missing --name`, `Error: --qty must be an integer, got: abc`,
`Error: Unclosed quote` or `Unknown command: ... (type 'help')`.

## Data structure choices

| Structure | Where | Why |
|---|---|---|
| `LinkedHashMap<ID, T>` | cache in `AbstractFileRepository` | Lookup, insert and delete by id in O(1). It keeps insertion order, so lists and saved files always come out in a stable order. `putIfAbsent` detects duplicate ids while a file is loaded. All repository methods are `synchronized` because the CLI thread and the auto-save thread share the map. |
| `List.copyOf(...)` (immutable snapshot) | `getAll()` | Callers get a copy, so they can loop over it while another thread changes the cache, and they cannot modify the cache by accident. |
| `Map<String, Handler>` (`LinkedHashMap`) | `Cli` | Maps a command name such as `"stock in"` to a lambda or method reference. No long if/else chain, and the order matches the help text. |
| `Map<String, String>` | `Cli` option parsing | `--key value` pairs of one command line. |
| `Map<String, Integer>` from `groupingBy(..., summingInt)` | `ReportService` | Total units sold per barcode, computed in one pass over the movements. |
| `Optional<T>` | `getById`, lookups | A missing product, supplier or movement is explicit and turned into a clear error message with `orElseThrow`. |
| `AtomicInteger` | `SupplierRepository`, `StockMovementRepository` | Thread-safe id counter; two ids can never be the same. It starts after the highest id found in the file. |
| `List<String>` | CSV rows | One row of cells, written and parsed by `CsvUtil` and `CsvFileRepository`. |

No `Set` or `Deque` is needed: uniqueness of barcodes and ids is guaranteed by the map keys, and nothing in
this system works like a queue.

**Entities.** `Product` and `Supplier` are classes with validation in their setters; `equals` and `hashCode`
use only the identifier (barcode or id). `StockMovement`, `StockResult` and `SalesRow` are records, which
gives correct `equals`/`hashCode` for free and makes them immutable.

## How the course topics are used

| Topic | In this project |
|---|---|
| Command line | `--help`, `--version`, `--data-dir`, `AUTOSAVE_SECONDS` with a default, exit codes 0/1/2, stdout/stderr |
| Git | one shared repository with several commits |
| Maven | Maven wrapper, Java 25, one runnable jar |
| Data structures | see the table above |
| Files | JSON (Jackson) and CSV, `java.nio.file`, try-with-resources, temp file + `ATOMIC_MOVE`, CSV export of reports |
| Generics | `Repository<T, ID>`, `AbstractFileRepository<T, ID>`, `JsonFileRepository<T, ID>`, `CsvFileRepository<T, ID>` |
| Annotations | `@Override` everywhere it applies; own runtime annotation `@Save("json" \| "csv")` read by reflection to choose the storage format of each entity |
| Functional programming | `Function` and a functional interface `Handler`, lambdas, method references, `Comparator.comparing`, `Optional` |
| Testing | JUnit 5 tests, including failure cases |
| Streams | the three reports and the product search |
| Concurrency | `AutoSaveService`: `ScheduledExecutorService` saves every `AUTOSAVE_SECONDS`; `shutdown` + `awaitTermination`, then a final save on exit |
| Atomic variables | `AtomicInteger` ids, `synchronized` repositories and `InventoryService` for consistent stock changes |

## Project structure

```
src/main/java/com/homework/
  Main.java                  options, start-up, auto-save, exit codes
  Application.java           data directory check, shared ObjectMapper
  Cli.java                   command loop, parsing, output
  annotations/               @Save
  entities/                  Product, Supplier, StockMovement
  enums/                     MovementType (IN, OUT)
  repositories/              Repository<T, ID>, AbstractFileRepository, JsonFileRepository,
                             CsvFileRepository, ProductRepository, SupplierRepository,
                             StockMovementRepository
  services/                  InventoryService (stock rules), ReportService (streams),
                             AutoSaveService (background task), StockResult
  utiliies/                  CsvExportable, CsvUtil
src/test/java/com/homework/  JUnit tests
```

## Tests

`./mvnw test` runs more than 30 JUnit tests:

| Test class | What it checks |
|---|---|
| `InvalidBodyTests` | invalid barcode, price, stock, threshold, movement quantity and missing supplier |
| `EqualsAndHashCodeTest` | `equals`/`hashCode` of `Product`, `Supplier` and `StockMovement` |
| `IndividualSerializationTests` | JSON round trip of `Product` and `Supplier` |
| `RepositorySerializationTest` | add, duplicate ids, remove, write only on flush, reload, null supplier, id generation (also from 8 threads) |
| `ApplicationTest` | data directory creation, a file instead of a directory, date format of the mapper |
| `AutoSaverTest` | final save on close, periodic save, closing twice, a failing repository does not stop the others |

## Team

| Name | Student number | What they did |
|---|---|---|
| _Atabek YELTEKİN_ | _10729924082_ | _project setup, Maven, Git, CLI_ |
| _Bahir Can KOCA_ | _10190495784_ | _entities, repositories, file storage_ |
| _Arda ŞAHİN_ | _10078650434_ | _services, reports, auto-save, tests_ |
