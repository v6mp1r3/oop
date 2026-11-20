// The Logger has one job: decide IF a message should be logged (by level).
// HOW the line looks is the Formatter's job; WHERE it goes is the ConsoleSink's job.
// The Logger itself never prints anything.
public class Logger {

    // Still static: the minimum level is shared by all loggers in the program.
    private static LogLevel level = LogLevel.INFO;

    private final String name;
    private final Formatter formatter;
    private final ConsoleSink sink;

    // COMPOSITION: the logger creates its own parts. Nobody else has a reference to them,
    // so they live and die together with this logger.
    public Logger(String name) {
        this.name = name;
        this.formatter = new Formatter();
        this.sink = new ConsoleSink();
    }

    // AGGREGATION: the parts were created outside and are only received here.
    // They can exist without this logger, and many loggers can share the same ones.
    public Logger(String name, Formatter formatter, ConsoleSink sink) {
        this.name = name;
        this.formatter = formatter;
        this.sink = sink;
    }

    public static void setLevel(LogLevel newLevel) {
        level = newLevel;
    }

    public static LogLevel getLevel() {
        return level;
    }

    public String getName() {
        return name;
    }

    // 1. should it be logged?  2. formatter builds the line  3. sink writes it.
    // The message is filled with args AFTER the level check, so filtered-out messages
    // cost nothing (no string building for TRACE lines when the level is INFO).
    public void log(LogLevel msgLevel, String message, Object... args) {
        if (msgLevel.ordinal() < level.ordinal()) {
            return;
        }
        String filled = Formatter.fillMessage(message, args);
        String line = formatter.format(msgLevel, name, filled);
        sink.write(line);
    }

    public void trace(String message, Object... args) { log(LogLevel.TRACE, message, args); }
    public void info(String message, Object... args)  { log(LogLevel.INFO, message, args); }
    public void warn(String message, Object... args)  { log(LogLevel.WARN, message, args); }
    public void error(String message, Object... args) { log(LogLevel.ERROR, message, args); }
}
