import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

// BONUS: writes on a background thread.
// write() only puts the line in a queue and returns immediately; the worker thread takes
// lines out and gives them to the real sink. The Logger has no idea a thread exists.
//
// close() MUST be called at the end of main: it puts a STOP marker in the queue,
// waits (join) until the worker has written every line before the marker, then closes the target.
public class AsyncSink implements Sink {

    // A unique object (not an interned string), so a real log line "STOP" can never be confused with it.
    private static final String STOP = new String("<stop>");

    private final Sink target;
    private final BlockingQueue<String> lines = new LinkedBlockingQueue<>();
    private final Thread worker;
    private boolean closed = false;

    public AsyncSink(Sink target) {
        if (target == null) {
            throw new IllegalArgumentException("AsyncSink needs a target sink");
        }
        this.target = target;
        // NOT a daemon thread: a daemon would be killed at exit together with the lines it still holds
        this.worker = new Thread(this::drain, "async-log-writer");
        this.worker.start();
    }

    private void drain() {
        try {
            while (true) {
                String line = lines.take(); // waits while the queue is empty
                if (line == STOP) {
                    return;
                }
                target.write(line);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public synchronized void write(String line) {
        if (closed) {
            target.write(line); // late line after close: write it directly instead of losing it
            return;
        }
        lines.add(line);
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;
        lines.add(STOP);
        try {
            worker.join(); // every line queued before STOP is written now
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        target.close();
    }
}
