import java.util.ArrayList;
import java.util.List;

// Turns "station.<name> = FUEL RESTAURANT QUEUE [CAPACITY]" lines into CarStation objects.
//   FUEL       ELECTRIC | GAS
//   RESTAURANT PEOPLE | ROBOTS | NONE
//   QUEUE      circular <capacity>   (capacity required)
//              linked [ignored]      (no capacity)
//              array [initial]       (grows when full; default initial capacity 8)
//
// This is the ONLY place where the concrete queue / fuel / restaurant classes are chosen.
public class StationFactory {

    public static final String PREFIX = "station.";

    private final Stats stats;
    private final LoggerFactory loggers;

    public StationFactory(Stats stats, LoggerFactory loggers) {
        this.stats = stats;
        this.loggers = loggers;
    }

    // One line -> one station, or ConfigException with the reason.
    public CarStation create(String name, String spec) {
        if (spec == null || spec.isBlank()) {
            throw new ConfigException("station '" + name + "': the line is empty");
        }
        String[] words = spec.trim().split("\\s+");
        if (words.length < 3 || words.length > 4) {
            throw new ConfigException("station '" + name + "': expected 'FUEL RESTAURANT QUEUE [CAPACITY]', got '" + spec + "'");
        }
        Logger logger = loggers.create(name);
        Refuelable fuel = createFuel(name, words[0], logger);
        Dineable dining = createDining(name, words[1], logger);
        Queue<Car> queue = createQueue(name, words[2], words.length == 4 ? words[3] : null);
        return new CarStation(name, queue, fuel, dining, logger);
    }

    // Every station.* line, in file order. A broken line is logged as ERROR and skipped,
    // so one bad station does not stop the others. With NO working station there is
    // nothing to do, and that is fatal.
    public List<CarStation> createAll(Config config, Logger log) {
        List<CarStation> stations = new ArrayList<>();
        for (String key : config.keysStartingWith(PREFIX)) {
            String name = key.substring(PREFIX.length());
            String spec = config.get(key);
            try {
                stations.add(create(name, spec));
                log.info("Built station " + name + ": " + describe(spec));
            } catch (ConfigException e) {
                log.error("Broken station line '" + key + " = " + spec + "': " + e.getMessage() + " -> station skipped");
            }
        }
        if (stations.isEmpty()) {
            throw new ConfigException("no valid station.* line in the config");
        }
        return stations;
    }

    private static String describe(String spec) {
        String[] w = spec.trim().split("\\s+");
        return "fuel " + w[0] + ", restaurant " + w[1] + ", queue " + w[2] + (w.length == 4 ? " " + w[3] : "");
    }

    private Refuelable createFuel(String name, String word, Logger logger) {
        switch (word.toUpperCase()) {
            case "ELECTRIC": return new ElectricStation(stats, logger);
            case "GAS":      return new GasStation(stats, logger);
            default: throw new ConfigException("station '" + name + "': unknown fuel '" + word + "' (known: ELECTRIC, GAS)");
        }
    }

    private Dineable createDining(String name, String word, Logger logger) {
        switch (word.toUpperCase()) {
            case "PEOPLE": return new PeopleDinner(stats, logger);
            case "ROBOTS": return new RobotDinner(stats, logger);
            case "NONE":   return new NoDining();
            default: throw new ConfigException("station '" + name + "': unknown restaurant '" + word + "' (known: PEOPLE, ROBOTS, NONE)");
        }
    }

    private Queue<Car> createQueue(String name, String word, String capacityText) {
        switch (word.toLowerCase()) {
            case "circular":
                if (capacityText == null) {
                    throw new ConfigException("station '" + name + "': a circular queue needs a capacity");
                }
                return new CircularQueue<>(positive(name, capacityText));
            case "linked":
                return new LinkedQueue<>(); // a capacity, if written, is ignored
            case "array":
                return capacityText == null ? new ArrayQueue<>() : new ArrayQueue<>(positive(name, capacityText));
            default:
                throw new ConfigException("station '" + name + "': unknown queue type '" + word + "' (known: circular, linked, array)");
        }
    }

    private static int positive(String name, String text) {
        try {
            int value = Integer.parseInt(text);
            if (value > 0) {
                return value;
            }
        } catch (NumberFormatException e) {
            // handled below, same message
        }
        throw new ConfigException("station '" + name + "': capacity must be a positive number, got '" + text + "'");
    }
}
