import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// cars.txt: one car per line, 5 fields separated by spaces:  1 GAS PEOPLE true 39
// We read a whole LINE first and then split it. Reading word by word would make a car with a
// missing field "borrow" the first word of the next line.
public class LinesCarReader implements CarReader {

    private final Path path;
    private final Stats stats;
    private final Logger logger;

    public LinesCarReader(Path path, Stats stats, Logger logger) {
        this.path = path;
        this.stats = stats;
        this.logger = logger;
    }

    @Override
    public List<Car> readAll() throws IOException {
        List<Car> cars = new ArrayList<>();
        List<String> lines = Files.readAllLines(path);

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            stats.recordRead();
            try {
                Car car = parse(line, i + 1);
                logger.trace("Read " + car);
                cars.add(car);
            } catch (InvalidCarException e) {
                logger.error("Car rejected: " + e.getMessage() + "  [line " + (i + 1) + ": '" + line + "']");
                stats.recordRejected();
            }
        }
        return cars;
    }

    private Car parse(String line, int lineNumber) throws InvalidCarException {
        String[] words = line.split("\\s+");
        if (words.length != 5) {
            String who = words[0].matches("-?\\d+") ? "car " + words[0] : "line " + lineNumber;
            throw new InvalidCarException(who + ": expected 5 fields, got " + words.length);
        }
        return CarParser.parse("line " + lineNumber, words[0], words[1], words[2], words[3], words[4]);
    }
}
