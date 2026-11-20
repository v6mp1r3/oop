import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Things a language model cannot do reliably by itself: check the clock, the date,
// do exact math, roll real dice. The model asks for a tool with JSON, the agent calls run().
//
// run() never throws. On a problem it logs an ERROR and returns a text starting with "ERROR:",
// which is sent back to the model so it can tell the user.
public class Toolbox {

    public static final String TOOL_LIST = "get_time, get_date, calculator, roll_dice";

    // "12 * 7", "3.5+2", "-4 / 2", "2 ^ 10"
    private static final Pattern CALC = Pattern.compile(
            "^\\s*(-?\\d+(?:\\.\\d+)?)\\s*([-+*/x^%])\\s*(-?\\d+(?:\\.\\d+)?)\\s*$");
    // "6", "d20", "2d6", "" (empty means one six-sided die)
    private static final Pattern DICE = Pattern.compile("^\\s*(?:(\\d+)?\\s*d)?\\s*(\\d+)?\\s*$");

    private final Logger logger;
    private final Random random = new Random();

    // The logger is received (aggregation): it shares the formatter and sink created in main.
    public Toolbox(Logger logger) {
        this.logger = logger;
    }

    public String run(String toolName, String input) {
        if (toolName == null) {
            logger.error("Tool call without a tool name");
            return "ERROR: no tool name given. Available tools: " + TOOL_LIST;
        }
        if (input == null) {
            input = "";
        }
        logger.trace("Running tool % with input \"%\"", toolName, input);

        try {
            String result;
            switch (toolName.trim().toLowerCase()) {
                case "get_time":   result = getTime(); break;
                case "get_date":   result = getDate(); break;
                case "calculator": result = calculate(input); break;
                case "roll_dice":  result = rollDice(input); break;
                default:
                    logger.error("Unknown tool \"%\"", toolName);
                    return "ERROR: unknown tool \"" + toolName + "\". Available tools: " + TOOL_LIST;
            }
            logger.trace("Tool % returned %", toolName, result);
            return result;
        } catch (IllegalArgumentException e) {
            logger.error("Tool % failed on input \"%\": %", toolName, input, e.getMessage());
            return "ERROR: " + e.getMessage();
        }
    }

    private String getTime() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    private String getDate() {
        LocalDate today = LocalDate.now();
        return today.getDayOfWeek() + ", " + today.format(DateTimeFormatter.ofPattern("d MMMM yyyy"));
    }

    private String calculate(String input) {
        Matcher m = CALC.matcher(input);
        if (!m.matches()) {
            throw new IllegalArgumentException(
                    "calculator needs two numbers and one operator (+ - * / % ^), e.g. \"12 * 7\"");
        }
        double a = Double.parseDouble(m.group(1));
        double b = Double.parseDouble(m.group(3));
        double result;
        switch (m.group(2)) {
            case "+": result = a + b; break;
            case "-": result = a - b; break;
            case "*":
            case "x": result = a * b; break;
            case "/":
                if (b == 0) throw new IllegalArgumentException("division by zero");
                result = a / b;
                break;
            case "%":
                if (b == 0) throw new IllegalArgumentException("modulo by zero");
                result = a % b;
                break;
            default:  result = Math.pow(a, b); // ^
        }
        return niceNumber(result);
    }

    private String rollDice(String input) {
        Matcher m = DICE.matcher(input);
        if (!m.matches()) {
            throw new IllegalArgumentException("roll_dice input must look like \"6\", \"d20\" or \"2d6\"");
        }
        int count = m.group(1) == null ? 1 : Integer.parseInt(m.group(1));
        int sides = m.group(2) == null ? 6 : Integer.parseInt(m.group(2));
        if (count < 1 || count > 20 || sides < 2 || sides > 1000) {
            throw new IllegalArgumentException("roll_dice supports 1-20 dice with 2-1000 sides");
        }

        StringBuilder rolls = new StringBuilder();
        int total = 0;
        for (int i = 0; i < count; i++) {
            int roll = random.nextInt(sides) + 1;
            total += roll;
            if (i > 0) rolls.append(", ");
            rolls.append(roll);
        }
        return count == 1 ? String.valueOf(total) : rolls + " (total " + total + ")";
    }

    // 84.0 -> "84", 2.5 -> "2.5"
    static String niceNumber(double x) {
        if (x == Math.rint(x) && !Double.isInfinite(x) && Math.abs(x) < 1e15) {
            return String.valueOf((long) x);
        }
        return String.valueOf(x);
    }
}
