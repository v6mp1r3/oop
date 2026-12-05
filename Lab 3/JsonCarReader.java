import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// cars.json: an array of objects like
//   {"id": 1, "type": "GAS", "passengers": "PEOPLE", "isDining": true, "consumption": 39}
//
// "passengers": null  ->  MiniJson gives us a Java null. Calling a method on it would throw a
// NullPointerException, so we check it and turn it into an InvalidCarException("no passengers").
public class JsonCarReader implements CarReader {

    private final Path path;
    private final Stats stats;
    private final Logger logger;

    public JsonCarReader(Path path, Stats stats, Logger logger) {
        this.path = path;
        this.stats = stats;
        this.logger = logger;
    }

    @Override
    public List<Car> readAll() throws IOException {
        Object root;
        try {
            root = MiniJson.parse(Files.readString(path));
        } catch (IllegalArgumentException e) {
            throw new IOException(path + " is not valid JSON: " + e.getMessage(), e);
        }
        if (!(root instanceof List<?> items)) {
            throw new IOException(path + " must contain a JSON array of cars");
        }

        List<Car> cars = new ArrayList<>();
        int index = 0;
        for (Object item : items) {
            index++;
            stats.recordRead();
            try {
                Car car = parse(item, index);
                logger.trace("Read " + car);
                cars.add(car);
            } catch (InvalidCarException e) {
                logger.error("Car rejected: " + e.getMessage() + "  [element " + index + ": " + item + "]");
                stats.recordRejected();
            }
        }
        return cars;
    }

    private Car parse(Object item, int index) throws InvalidCarException {
        if (!(item instanceof Map<?, ?> object)) {
            throw new InvalidCarException("element " + index + ": expected a JSON object");
        }
        return CarParser.parse("element " + index,
                field(object, "id"), field(object, "type"), field(object, "passengers"),
                field(object, "isDining"), field(object, "consumption"));
    }

    // Missing key -> null (missing field). JSON null -> "null". Anything else -> its text.
    private static String field(Map<?, ?> object, String key) {
        if (!object.containsKey(key)) {
            return null;
        }
        Object value = object.get(key);
        if (value == null) {
            return "null";
        }
        if (value instanceof Double d && d == Math.rint(d) && !d.isInfinite()) {
            return String.valueOf(d.longValue()); // 39.0 -> "39"
        }
        return value.toString();
    }
}
