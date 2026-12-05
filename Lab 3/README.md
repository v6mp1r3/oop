# Lab 3 – The Car Station (Track 1)

Plain Java 17+, no external libraries.

```sh
javac -d out *.java

java -cp out Demo                                   # hard-coded: 3 queues, sinks/formatters, stations
java -cp out Main stations-good.conf stats.json     # stats must MATCH the generator
java -cp out Main stations-broken.conf stats.json   # no crash, numbers differ (see below)
java -cp out Main stations-json.conf stats.json     # cars.json + JSON logs in a file + AsyncSink
```

Put `cars.txt` / `cars.json` / `stats.json` from the course generator next to the config
(`python3 generator.py --seed 42 --format lines --chaos 5`). The second argument (`stats.json`)
is optional: when given, `Main` compares every number and prints `MATCH` or each `DIFF`.

## Interfaces and implementations

| Interface | Implementations | Chosen in |
|---|---|---|
| `Sink` | `ConsoleSink`, `FileSink`, `MultiSink`, `AsyncSink` (bonus) | `LoggerFactory` |
| `Formatter` | `PatternFormatter`, `JsonFormatter` | `LoggerFactory` |
| `CarReader` | `LinesCarReader`, `JsonCarReader` | `CarReaderFactory` (by file extension) |
| `Queue<T>` | `CircularQueue<T>`, `LinkedQueue<T>`, `ArrayQueue<T>` (grows, config word `array`) | `StationFactory` |
| `Refuelable` | `ElectricStation`, `GasStation` | `StationFactory` |
| `Dineable` | `PeopleDinner`, `RobotDinner`, `NoDining` (Null Object) | `StationFactory` |

`Logger`, `CarStation`, `Dispatcher` and `Main` only use the interfaces.

## Config (`key = value`, `#` comments)

| Key | Default if missing | Notes |
|---|---|---|
| `log.level` | `INFO` (WARN) | unknown level -> `ConfigException`, program stops |
| `log.sinks` | `console` (WARN) | unknown sink -> `ConfigException`, program stops |
| `log.file` | `app.log` (WARN) | only read if `file` is a sink |
| `log.format` | `pattern` (WARN) | `pattern`, `json` (`structured` = `json`) |
| `log.pattern` | `[%t] [%l] %n: %m` (WARN) | only read if format is `pattern` |
| `log.async` | `false` | bonus: wraps the sink in an `AsyncSink` |
| `input` | – (fatal) | `.txt` -> `LinesCarReader`, `.json` -> `JsonCarReader` |
| `serve.every` | `5` (WARN) | |
| `station.<name>` | – | `FUEL RESTAURANT QUEUE [CAPACITY]`, kept in file order |

`log.sinks` has `file` but no `log.file`: this program uses `app.log` and logs a WARN.
It's a small problem, and losing the logs would be worse than using a default name.

## Exceptions

| Exception | Thrown in | Caught in | Effect |
|---|---|---|---|
| `InvalidCarException` (checked) | `CarParser` / readers | the reader loop | ERROR, REJECTED + 1, next car |
| `NoStationException` (checked) | `Dispatcher.dispatch` | `Main` loop | ERROR, UNSERVED + 1, next car |
| `ConfigException` (unchecked) | `Config`, `LoggerFactory`, `StationFactory`, `Main` | `StationFactory.createAll` (one bad station: ERROR, skipped) and `Main` (anything else: short message, exit 1) |
| `QueueFullException` (unchecked) | `CircularQueue.enqueue` | – (the Dispatcher checks `isFull()` first, so it is a bug if it happens) |
| `NoSuchElementException` (built-in) | `dequeue()` on an empty queue | – (callers check `isEmpty()`) |
| `NoSuchFileException` (built-in) | `Config.load`, input file | `Main`: "config file not found", exit 1 |

## Why stations-broken.conf does not match

- `east` (queue `teleport`), `west` (fuel `DIESEL`) and `south` (circular with no capacity) are skipped.
- Only `north` (ELECTRIC, PEOPLE, capacity 2) and `tiny` (GAS, no restaurant, capacity 1) are left.
- Electric cars with robots that want dinner, and gas cars that want dinner, have no station at all.
- The queues are tiny: with `serve.every = 5`, the 3rd electric car (or the 2nd gas car) arriving between two serves finds every matching station full.
- Stats count a car only when it is **refueled**, so every unserved car is missing from ELECTRIC/GAS, PEOPLE/ROBOTS,
  DINING, CONSUMPTION. TOTAL and REJECTED still match. TOTAL = SERVED + REJECTED + UNSERVED.
