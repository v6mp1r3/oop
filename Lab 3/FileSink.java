import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.UncheckedIOException;

// Appends every line to a file. The file is opened once, in append mode, and flushed after
// every line, so nothing is lost if the program stops right after a log call.
public class FileSink implements Sink {

    private final String path;
    private final PrintWriter out;

    public FileSink(String path) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("FileSink needs a file name");
        }
        this.path = path;
        try {
            this.out = new PrintWriter(new FileWriter(path, true), true);
        } catch (IOException e) {
            // built-in exception, we do not invent our own "LogFileException" for this
            throw new UncheckedIOException("cannot open log file '" + path + "'", e);
        }
    }

    public String getPath() {
        return path;
    }

    // synchronized: the AsyncSink thread and the main thread may both write here
    @Override
    public synchronized void write(String line) {
        out.println(line);
    }

    @Override
    public synchronized void close() {
        out.close();
    }
}
