import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

// The Lab 2 formatter: placeholders %t (time), %l (level), %n (logger name), %m (message).
public class PatternFormatter implements Formatter {

    public static final String DEFAULT_PATTERN = "[%t] [%l] %n: %m";

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final String pattern;

    public PatternFormatter() {
        this(DEFAULT_PATTERN);
    }

    public PatternFormatter(String pattern) {
        this.pattern = (pattern == null) ? DEFAULT_PATTERN : pattern;
    }

    // Walks the PATTERN once. The message is only inserted, never scanned,
    // so a message containing "%n" is not touched.
    @Override
    public String format(LogLevel level, String loggerName, String message) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '%' && i + 1 < pattern.length()) {
                String value = placeholder(pattern.charAt(i + 1), level, loggerName, message);
                if (value != null) {
                    result.append(value);
                    i++;
                    continue;
                }
            }
            result.append(c);
        }
        return result.toString();
    }

    private String placeholder(char letter, LogLevel level, String name, String message) {
        switch (letter) {
            case 't': return LocalTime.now().format(TIME);
            case 'l': return level.name();
            case 'n': return name;
            case 'm': return message;
            default:  return null; // unknown placeholder: keep "%x" as written
        }
    }
}
