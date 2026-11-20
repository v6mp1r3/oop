import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

// Turns (level, logger name, message) into one finished line of text. It never prints.
//
// Placeholders in the format string:
//   %t time   %l level   %n logger name   %m message   %r random message for the level (Lab 1 extra)
//
// The format is an instance attribute (not static), so different loggers can use different
// formatters, and several loggers can share the same Formatter object.
public class Formatter {

    public static final String DEFAULT_FORMAT = "[%t] [%l] %n: %m";

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Random random = new Random();

    private String format;

    public Formatter() {
        this(DEFAULT_FORMAT);
    }

    public Formatter(String format) {
        this.format = format;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    // Walks the FORMAT string once, character by character. The message is only inserted,
    // never scanned, so a message like "Ratio is 100%n" stays exactly as it is:
    // the %n inside the message is NOT replaced by the logger name.
    public String format(LogLevel level, String name, String message) {
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < format.length(); i++) {
            char c = format.charAt(i);

            if (c == '%' && i + 1 < format.length()) {
                String value = placeholderValue(format.charAt(i + 1), level, name, message);
                if (value != null) {
                    result.append(value);
                    i++; // skip the letter after %
                    continue;
                }
            }
            result.append(c);
        }
        return result.toString();
    }

    // BONUS: fills the message template with arguments (varargs).
    //   - every single % is replaced by the next argument, in order
    //   - %% is written as one literal %
    //   - more % than arguments: the extra % stay as they are
    //   - more arguments than %: the extra arguments are appended at the end in [ ]
    public static String fillMessage(String template, Object... args) {
        if (args == null || args.length == 0) {
            return template; // nothing to fill, keep the message untouched
        }

        StringBuilder result = new StringBuilder();
        int next = 0;

        for (int i = 0; i < template.length(); i++) {
            char c = template.charAt(i);

            if (c == '%' && i + 1 < template.length() && template.charAt(i + 1) == '%') {
                result.append('%');
                i++;
            } else if (c == '%' && next < args.length) {
                result.append(args[next]);
                next++;
            } else {
                result.append(c);
            }
        }

        if (next < args.length) {
            result.append(" [extra args:");
            for (int i = next; i < args.length; i++) {
                result.append(' ').append(args[i]);
            }
            result.append(']');
        }
        return result.toString();
    }

    private String placeholderValue(char letter, LogLevel level, String name, String message) {
        switch (letter) {
            case 't': return LocalTime.now().format(TIME_FORMAT);
            case 'l': return level.name();
            case 'n': return name;
            case 'm': return message;
            case 'r': return randomMessage(level);
            default:  return null; // unknown placeholder: keep "%x" as written
        }
    }

    private static String randomMessage(LogLevel level) {
        String[] options;
        switch (level) {
            case TRACE:
                options = new String[] {"Just a small step", "Going deeper", "Still working on it"};
                break;
            case INFO:
                options = new String[] {"Operation completed", "Everything looks good", "Here is your result"};
                break;
            case WARN:
                options = new String[] {"Hmm, this looks strange", "Be careful here", "Something is off"};
                break;
            default:
                options = new String[] {"Oops, something broke", "This is not right", "Operation failed"};
        }
        return options[random.nextInt(options.length)];
    }
}
