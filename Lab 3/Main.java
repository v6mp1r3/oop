import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

// java -cp out Main stations-good.conf [stats.json]
//
// What stops the program (short message, exit code 1, no stack trace):
//   - the config file does not exist / cannot be read
//   - a ConfigException in the log.* keys (unknown sink, unknown level ...)
//   - the cars file cannot be read, or there is no working station at all
// What is only logged (the program continues):
//   - a missing log.* key (WARN, default used)
//   - a broken station line (ERROR, that station is skipped)
//   - a broken car (ERROR, counted as REJECTED)
//   - a car no station can take (ERROR, counted as UNSERVED)
public class Main {

    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Usage: java -cp out Main <config-file> [expected-stats.json]");
            System.exit(2);
        }
        int code = run(args[0], args.length == 2 ? args[1] : null);
        if (code != 0) {
            System.exit(code);
        }
    }

    static int run(String configPath, String expectedStatsPath) {
        Config config;
        try {
            config = Config.load(configPath);
        } catch (NoSuchFileException e) {
            System.err.println("ERROR: config file not found: " + configPath);
            return 1;
        } catch (IOException e) {
            System.err.println("ERROR: cannot read config file " + configPath + ": " + e.getMessage());
            return 1;
        } catch (ConfigException e) {
            System.err.println("ERROR: bad config: " + e.getMessage());
            return 1;
        }

        LoggerFactory loggers;
        try {
            loggers = LoggerFactory.fromConfig(config);
        } catch (ConfigException e) {
            System.err.println("ERROR: bad logging config: " + e.getMessage());
            return 1;
        }

        // try-with-resources: the log file (and the AsyncSink thread) are always closed
        try (loggers) {
            Logger log = loggers.create("Main");
            try {
                Stats stats = runStation(config, loggers, log);
                System.out.println(stats.toJson());
                if (expectedStatsPath != null) {
                    compare(stats, expectedStatsPath, log);
                }
                return 0;
            } catch (ConfigException e) {
                log.error("Bad config: " + e.getMessage());
                return 1;
            } catch (IOException e) {
                log.error("Cannot read the cars: " + e.getMessage());
                return 1;
            }
        }
    }

    private static Stats runStation(Config config, LoggerFactory loggers, Logger log) throws IOException {
        Stats stats = new Stats();

        int serveEvery = parseServeEvery(config, log);
        List<CarStation> stations = new StationFactory(stats, loggers).createAll(config, loggers.create("StationFactory"));
        Dispatcher dispatcher = new Dispatcher(stations, serveEvery, loggers.create("Dispatcher"));

        String input = config.get("input");
        if (input == null || input.isBlank()) {
            throw new ConfigException("'input' is missing: which file holds the cars?");
        }
        Path inputPath = config.resolve(input);
        if (!Files.exists(inputPath)) {
            throw new NoSuchFileException(inputPath.toString(), null, "the input file does not exist");
        }
        // After this line, the program only knows a CarReader.
        CarReader reader = CarReaderFactory.create(inputPath, stats, loggers.create("CarReader"));

        for (Car car : reader.readAll()) {
            try {
                dispatcher.dispatch(car);
            } catch (NoStationException e) {
                log.error(e.getMessage());
                stats.recordUnserved();
            }
        }
        dispatcher.finish(); // serve the cars that are still waiting

        log.info("Final stats: " + stats.toJson().replaceAll("\\s+", " "));
        log.info("Served " + stats.getServed() + ", rejected " + stats.getRejected()
                + ", unserved " + stats.getUnserved() + " (total " + stats.getTotal() + ")");
        return stats;
    }

    private static int parseServeEvery(Config config, Logger log) {
        String text = config.get("serve.every");
        if (text == null) {
            log.warn("'serve.every' is missing, using the default 5");
            return 5;
        }
        try {
            int value = Integer.parseInt(text);
            if (value > 0) {
                return value;
            }
        } catch (NumberFormatException e) {
            // same message below
        }
        throw new ConfigException("serve.every must be a positive number, got '" + text + "'");
    }

    // Compares our numbers with the generator's stats.json, key by key.
    private static void compare(Stats stats, String expectedPath, Logger log) {
        Map<?, ?> expected;
        try {
            Object root = MiniJson.parse(Files.readString(Path.of(expectedPath)));
            if (!(root instanceof Map<?, ?> map)) {
                log.error(expectedPath + " is not a JSON object");
                return;
            }
            expected = map;
        } catch (IOException | IllegalArgumentException e) {
            log.error("Cannot read " + expectedPath + ": " + e.getMessage());
            return;
        }

        int differences = 0;
        for (Map.Entry<String, Integer> entry : stats.asFlatMap().entrySet()) {
            Object want = lookup(expected, entry.getKey());
            Integer got = entry.getValue();
            if (!(want instanceof Double d) || d.intValue() != got) {
                System.out.println("  DIFF " + entry.getKey() + ": expected " + want + ", got " + got);
                differences++;
            }
        }
        if (differences == 0) {
            System.out.println("MATCH: every number equals " + expectedPath);
            log.info("Stats match " + expectedPath);
        } else {
            System.out.println("NO MATCH: " + differences + " number(s) differ from " + expectedPath);
            log.warn(differences + " number(s) differ from " + expectedPath);
        }
    }

    private static Object lookup(Map<?, ?> map, String dottedKey) {
        Object current = map;
        for (String part : dottedKey.split("\\.")) {
            if (!(current instanceof Map<?, ?> m)) {
                return null;
            }
            current = m.get(part);
        }
        return current;
    }
}
