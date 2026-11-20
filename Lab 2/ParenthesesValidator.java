// The Lab 1 validator, unchanged in logic. It only uses the logger's public methods
// (trace/info/warn/error), so the refactor of Logger did not require changes here.
public class ParenthesesValidator {

    // Composition: the validator's logger builds its own Formatter and ConsoleSink.
    private final Logger logger = new Logger("Parentheses");

    public boolean isValid(String input) {
        int open = 0;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (c == '(') {
                open++;
                logger.trace("Found '(' at position %", i);
            } else if (c == ')') {
                if (open == 0) {
                    logger.warn("Found ')' at position % but there is no '(' to match it", i);
                    return finish(input, false, "the ')' at position " + i + " has no matching '('");
                }
                open--;
                logger.info("Found a matching pair, closed at position %", i);
            }
        }

        if (open > 0) {
            return finish(input, false, open + " '(' never got closed");
        }
        return finish(input, true, null);
    }

    private boolean finish(String input, boolean valid, String reason) {
        if (!valid) {
            logger.error("Input \"%\" is invalid: %", input, reason);
        }
        logger.info("Result for \"%\": %", input, valid);
        return valid;
    }
}
