// The order matters: a message is shown only if its level is >= the logger's minimum level.
public enum LogLevel {
    TRACE, INFO, WARN, ERROR;

    public boolean isAtLeast(LogLevel other) {
        return ordinal() >= other.ordinal();
    }
}
