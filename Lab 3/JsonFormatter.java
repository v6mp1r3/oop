import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

// Structured log: one JSON object per line, so a log database can search by field.
//   {"time": "14:03:22", "level": "ERROR", "logger": "Dispatcher", "message": "No station for car 7"}
// No library: the only tricky part is escaping, e.g. a message that contains a quote.
public class JsonFormatter implements Formatter {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public String format(LogLevel level, String loggerName, String message) {
        return "{\"time\": " + quote(LocalTime.now().format(TIME))
                + ", \"level\": " + quote(level.name())
                + ", \"logger\": " + quote(loggerName)
                + ", \"message\": " + quote(message) + "}";
    }

    // Puts a string in quotes and escapes everything JSON does not allow raw.
    static String quote(String text) {
        if (text == null) {
            return "null";
        }
        StringBuilder out = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"':  out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n");  break;
                case '\r': out.append("\\r");  break;
                case '\t': out.append("\\t");  break;
                default:
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c)); // other control characters
                    } else {
                        out.append(c);
                    }
            }
        }
        return out.append('"').toString();
    }
}
