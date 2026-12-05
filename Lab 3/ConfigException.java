// The configuration itself is wrong (unknown sink, unknown level, broken station line...).
// Unchecked on purpose: a bad config is not something every method should handle.
// It travels up to a place that can do something useful: skip one station line,
// or (in Main) stop the program with a short message.
public class ConfigException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ConfigException(String message) {
        super(message);
    }

    public ConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
