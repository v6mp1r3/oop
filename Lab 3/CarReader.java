import java.io.IOException;
import java.util.List;

// Reads every VALID car from a source. Broken cars are logged as ERROR, counted as rejected
// and skipped: one bad car never stops the reading.
// IOException means the whole file could not be read, which is a different (fatal) problem.
public interface CarReader {

    List<Car> readAll() throws IOException;
}
