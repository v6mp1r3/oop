import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Reads "key = value" lines. Empty lines and lines starting with # are ignored,
// spaces around the key and the value are removed.
//
// Java has no operator overloading, so config["log.level"] is not possible:
// get(key) / getOr(key, default) play that role.
//
// We do NOT use java.util.Properties: it forgets the order of the lines,
// and the dispatcher must try the stations in the order of the config file.
public class Config {

    private final Map<String, String> values; // LinkedHashMap keeps the file order
    private final Path source;

    private Config(Map<String, String> values, Path source) {
        this.values = values;
        this.source = source;
    }

    // Throws the built-in NoSuchFileException if the file does not exist (we do not copy it).
    public static Config load(String path) throws IOException {
        Path file = Path.of(path);
        List<String> lines = Files.readAllLines(file);
        Map<String, String> values = new LinkedHashMap<>();

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq < 0) {
                throw new ConfigException(path + ", line " + (i + 1) + ": expected 'key = value', got '" + line + "'");
            }
            String key = line.substring(0, eq).trim();
            if (key.isEmpty()) {
                throw new ConfigException(path + ", line " + (i + 1) + ": the key before '=' is empty");
            }
            values.put(key, line.substring(eq + 1).trim());
        }
        return new Config(values, file);
    }

    // For tests and demos: a config built in code.
    public static Config of(Map<String, String> values) {
        return new Config(new LinkedHashMap<>(values), null);
    }

    // The value, or null if the key is missing.
    public String get(String key) {
        return values.get(key);
    }

    // The value, or the default if the key is missing.
    public String getOr(String key, String defaultValue) {
        String value = values.get(key);
        return (value == null) ? defaultValue : value;
    }

    public boolean has(String key) {
        return values.containsKey(key);
    }

    // All keys that start with the prefix, in file order (e.g. every "station.*").
    public List<String> keysStartingWith(String prefix) {
        List<String> keys = new ArrayList<>();
        for (String key : values.keySet()) {
            if (key.startsWith(prefix)) {
                keys.add(key);
            }
        }
        return keys;
    }

    // Relative file names (input = cars.txt) are looked up next to the config file
    // when they are not found in the current folder.
    public Path resolve(String fileName) {
        Path path = Path.of(fileName);
        if (path.isAbsolute() || Files.exists(path) || source == null || source.getParent() == null) {
            return path;
        }
        return source.getParent().resolve(path);
    }
}
