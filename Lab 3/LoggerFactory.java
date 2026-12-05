import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// Reads the log.* keys and builds the right Formatter and Sink.
// This and StationFactory/CarReaderFactory are the only places that name concrete classes.
//
// All loggers created by one factory SHARE one formatter and one sink,
// so there is only one open log file, not one per logger.
//
//   log.level   = TRACE | INFO | WARN | ERROR            (default INFO)
//   log.sinks   = console, file                          (default console)
//   log.file    = app.log                                (default app.log, only if "file" is a sink)
//   log.format  = pattern | json  ("structured" = json)  (default pattern)
//   log.pattern = [%t] [%l] %n: %m                       (default, only if format = pattern)
//   log.async   = true | false                           (bonus, default false)
public final class LoggerFactory implements AutoCloseable {

    public static final String DEFAULT_LOG_FILE = "app.log";

    private final LogLevel level;
    private final Formatter formatter;
    private final Sink sink;
    private final List<String> warnings = new ArrayList<>();

    public LoggerFactory(Config config) {
        if (config == null) {
            throw new IllegalArgumentException("LoggerFactory needs a config");
        }
        this.level = parseLevel(valueOr(config, "log.level", "INFO"));
        this.formatter = buildFormatter(config);
        Sink built = buildSink(config);
        this.sink = Boolean.parseBoolean(config.getOr("log.async", "false")) ? new AsyncSink(built) : built;

        // The missing keys are found BEFORE any logger exists, so we report them now.
        Logger self = create("LoggerFactory");
        for (String warning : warnings) {
            self.warn(warning);
        }
    }

    public static LoggerFactory fromConfig(Config config) {
        return new LoggerFactory(config);
    }

    public Logger create(String name) {
        return new Logger(name, level, formatter, sink);
    }

    @Override
    public void close() {
        sink.close(); // flushes the AsyncSink queue and closes the log file
    }

    // ---- building ---------------------------------------------------------------------

    private String valueOr(Config config, String key, String defaultValue) {
        String value = config.get(key);
        if (value == null || value.isEmpty()) {
            warnings.add("'" + key + "' is missing, using the default '" + defaultValue + "'");
            return defaultValue;
        }
        return value;
    }

    private static LogLevel parseLevel(String text) {
        try {
            return LogLevel.valueOf(text.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ConfigException("log.level: unknown level '" + text + "' (known: TRACE, INFO, WARN, ERROR)");
        }
    }

    private Formatter buildFormatter(Config config) {
        String format = valueOr(config, "log.format", "pattern").toLowerCase();
        switch (format) {
            case "pattern":
                return new PatternFormatter(valueOr(config, "log.pattern", PatternFormatter.DEFAULT_PATTERN));
            case "json":
            case "structured":
                return new JsonFormatter();
            default:
                throw new ConfigException("log.format: unknown format '" + format + "' (known: pattern, json)");
        }
    }

    private Sink buildSink(Config config) {
        Set<String> names = new LinkedHashSet<>(); // "console, console" counts once
        for (String part : valueOr(config, "log.sinks", "console").split(",")) {
            if (!part.isBlank()) {
                names.add(part.trim().toLowerCase());
            }
        }

        List<Sink> sinks = new ArrayList<>();
        for (String name : names) {
            switch (name) {
                case "console":
                    sinks.add(new ConsoleSink());
                    break;
                case "file":
                    // My choice: "file" without log.file is a small problem, not a fatal one.
                    // We use a default file name and warn, so the logs are not lost.
                    String path = valueOr(config, "log.file", DEFAULT_LOG_FILE);
                    try {
                        sinks.add(new FileSink(path));
                    } catch (UncheckedIOException e) {
                        throw new ConfigException("log.file: " + e.getMessage(), e);
                    }
                    break;
                default:
                    throw new ConfigException("log.sinks: unknown sink '" + name + "' (known: console, file)");
            }
        }
        if (sinks.isEmpty()) {
            sinks.add(new ConsoleSink());
        }
        return sinks.size() == 1 ? sinks.get(0) : new MultiSink(sinks);
    }
}
