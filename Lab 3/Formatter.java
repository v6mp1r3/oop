// HOW a log line looks. The Logger only knows this interface.
public interface Formatter {

    String format(LogLevel level, String loggerName, String message);
}
