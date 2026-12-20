# ESTU-CENG-BIM2005-HOMEWORK-2026-FALL-TERM
Homework project for group members:
- Atabek YELTEKİN 10729924082
- Bahir Can KOCA 10190495784
- Arda ŞAHİN 10078650434

**Topic is Inventory and Stock**

# Building:
To build the program you can use mvnw
~~~
    ./mvnw clean package
~~~
for macOS and Linux and
~~~
    .\mvnw.cmd clean package
~~~
for Windows

After compilation jar file is located on `target` folder named `inventory.jar`

You can run the jar file with

~~~
    java -jar target/inventory.jar
~~~

However you need to specify the save directory by adding
~~~
    --data-dir <d>
~~~
as a command line argument

The command should look like this

~~~
    java -jar target/inventory.jar --data-dir "save/"
~~~


After you ran the program can use
~~~
    help
~~~
command to list possible operations.


Environment `variable AUTOSAVE_SECONDS` stores autosave period and it is defaulted 60

You can also use 
~~~
    --help
~~~
as a program argument, it will display information about program and
~~~
    --version
~~~
to view the version of the program

## Notes:
- CsvFileRepository uses bufferedWriter and bufferedReader and streams for serialization
- JsonFileRepository uses Jackson library

### Data Structure Choices:

- We used LinkedHashMap for store cached data in repositories because we have unique key values for
our entities and linkedHashMap has O(1) acsess for unique key values that entities has and also
preserves putting order. It is faster than arrayList and treeMap, treeMap also doesn't give us
putting order instead it orders by key. ConcurrentHashMap is also unordered and thread-safety is
done by synchronized functions on read and writes which working with concurrentHashMap also need so
it couldn't provide any advantages over LinkedHashMap

- We used HashMap for Cli to access handlers with their names as keys we can add new command with 
a single line and accsess existing command with O(1) time complexity

- We used AtomicInteger for thread-safe id creation on ProductRepository and StockMovementRepository
classed because it is thread safe and does not require locks


