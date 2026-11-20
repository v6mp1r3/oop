// Part A demo: tests the Formatter alone, the two Logger constructors,
// the Lab 1 parentheses validator on top of the new logger, and the varargs bonus.
// Run:  java -cp out LoggerDemo
public class LoggerDemo {

    public static void main(String[] args) {
        // Formatter tested alone. The formatter only RETURNS strings, so main prints them.
        System.out.println("=== Day 1: Formatter alone ===");
        String[] formats = {"[%t] [%l] %n: %m", "[%l] %m", "%n: %m", "%l - %n - %m", "[%l] %r -> %m"};
        for (String f : formats) {
            Formatter formatter = new Formatter(f);
            System.out.println(formatter.format(LogLevel.INFO, "Demo", "Valid input"));
        }

        // The "%n inside the message" question from the handout.
        Formatter plain = new Formatter("[%l] %n: %m");
        System.out.println(plain.format(LogLevel.INFO, "Demo", "Ratio is 100%n"));

        // Composition vs aggregation.
        System.out.println("\n=== Day 2: two constructors ===");
        Logger.setLevel(LogLevel.TRACE);

        Logger own = new Logger("Own"); // composition: builds its own formatter + sink
        own.info("I created my own formatter and sink");

        Formatter shared = new Formatter("[%l] %n: %m");
        ConsoleSink console = new ConsoleSink();
        Logger parser  = new Logger("Parser", shared, console);   // aggregation
        Logger manager = new Logger("Manager", shared, console);  // same objects shared
        Logger special = new Logger("Special", new Formatter("%l >> %m"), console);

        parser.info("I share the formatter with Manager");
        manager.info("Me too");
        special.info("I have my own format");

        // Changing the shared formatter changes BOTH loggers that use it, but not "special".
        shared.setFormat("{%n} %m");
        parser.info("format changed through the shared object");
        manager.info("I see the new format too");
        special.info("I am not affected");

        // Lab 1 validator must still work with the new logger.
        System.out.println("\n=== Lab 1 validator on the new logger ===");
        ParenthesesValidator validator = new ParenthesesValidator();

        System.out.println("Level TRACE:");
        Logger.setLevel(LogLevel.TRACE);
        validator.isValid("(())");

        System.out.println("\nLevel INFO:");
        Logger.setLevel(LogLevel.INFO);
        String[] inputs    = {"()", ")((()))", "(", "(())((()())())"};
        boolean[] expected = {true, false, false, true};
        int passed = 0;
        for (int i = 0; i < inputs.length; i++) {
            if (validator.isValid(inputs[i]) == expected[i]) {
                passed++;
            }
        }
        System.out.println(passed + "/" + inputs.length + " validator checks passed");

        System.out.println("\nLevel ERROR:");
        Logger.setLevel(LogLevel.ERROR);
        validator.isValid("())");
        validator.isValid("()"); // valid, so nothing is printed at level ERROR

        // Bonus: varargs.
        System.out.println("\n=== Bonus: varargs ===");
        Logger.setLevel(LogLevel.TRACE);
        Logger bonus = new Logger("Parentheses", new Formatter("[%l] %n: %m"), console);
        bonus.info("Pair found at % and %", 3, 7);
        bonus.info("Too few args: % and %", 3);
        bonus.info("Too many args: %", 1, 2, 3);
        bonus.info("Literal percent: 100%% done, value %", 42);
        bonus.info("No args, kept as is: Ratio is 100%n");
    }
}
