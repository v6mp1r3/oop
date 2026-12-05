import java.util.ArrayList;
import java.util.List;

// A Sink made of sinks: every line goes to all of them.
// Because it IS a Sink and HAS sinks, a MultiSink can even contain other MultiSinks.
public class MultiSink implements Sink {

    private final List<Sink> sinks;

    public MultiSink(List<Sink> sinks) {
        if (sinks == null || sinks.isEmpty()) {
            throw new IllegalArgumentException("MultiSink needs at least one sink");
        }
        this.sinks = new ArrayList<>(sinks); // our own copy, nobody can change it from outside
    }

    @Override
    public void write(String line) {
        for (Sink sink : sinks) {
            sink.write(line); // polymorphism: each sink decides what write means
        }
    }

    @Override
    public void close() {
        for (Sink sink : sinks) {
            sink.close();
        }
    }
}
