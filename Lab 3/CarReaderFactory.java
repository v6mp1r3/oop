import java.nio.file.Path;

// Chooses the reader from the file name in the config (input = cars.txt / cars.json).
// After this call, the rest of the program only knows a CarReader.
public final class CarReaderFactory {

    private CarReaderFactory() {
    }

    public static CarReader create(Path input, Stats stats, Logger logger) {
        String name = input.getFileName().toString().toLowerCase();
        if (name.endsWith(".txt")) {
            return new LinesCarReader(input, stats, logger);
        }
        if (name.endsWith(".json")) {
            return new JsonCarReader(input, stats, logger);
        }
        throw new ConfigException("input: cannot read '" + input + "', expected a .txt or .json file");
    }
}
