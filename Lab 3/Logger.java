// The Logger decides IF a message is logged (by level).
// HOW it looks is the Formatter's job, WHERE it goes is the Sink's job.
// It only knows the two interfaces, never a concrete formatter or sink class.
public class Logger {

    private final String name;
    private LogLevel level;
    private final Formatter formatter;
    private final Sink sink;

    public Logger(String name, LogLevel level, Formatter formatter, Sink sink) {
        if (name == null || level == null || formatter == null || sink == null) {
            throw new IllegalArgumentException("Logger needs a name, a level, a formatter and a sink (none can be null)");
        }
        this.name = name;
        this.level = level;
        this.formatter = formatter;
        this.sink = sink;
    }

    public Logger(String name, Formatter formatter, Sink sink) {
        this(name, LogLevel.INFO, formatter, sink);
    }

    public String getName() {
        return name;
    }

    public LogLevel getLevel() {
        return level;
    }

    public void setLevel(LogLevel level) {
        if (level != null) {
            this.level = level;
        }
    }

    public boolean isEnabled(LogLevel messageLevel) {
        return messageLevel.isAtLeast(level);
    }

    public void log(LogLevel messageLevel, String message) {
        if (!isEnabled(messageLevel)) {
            return;
        }
        // Which format() and which write() run is decided at RUNTIME,
        // by the real class of the objects stored in these two fields.
        sink.write(formatter.format(messageLevel, name, message));
    }

    public void trace(String message) { log(LogLevel.TRACE, message); }
    public void info(String message)  { log(LogLevel.INFO, message); }
    public void warn(String message)  { log(LogLevel.WARN, message); }
    public void error(String message) { log(LogLevel.ERROR, message); }
}
