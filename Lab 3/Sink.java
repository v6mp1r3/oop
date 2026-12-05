// WHERE a finished log line goes. The Logger only knows this interface,
// never ConsoleSink, FileSink, MultiSink or AsyncSink.
//
// It extends AutoCloseable so sinks that hold a file or a thread can be closed at the end.
// Sinks that have nothing to close (ConsoleSink) just inherit the empty default.
public interface Sink extends AutoCloseable {

    void write(String line);

    @Override
    default void close() {
        // nothing to release by default
    }
}
