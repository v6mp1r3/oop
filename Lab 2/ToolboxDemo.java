// Day 9: tests the Toolbox alone, without the model.
// Run:  java -cp out ToolboxDemo
public class ToolboxDemo {

    public static void main(String[] args) {
        Logger.setLevel(LogLevel.TRACE);
        Formatter formatter = new Formatter("[%l] %n: %m");
        ConsoleSink sink = new ConsoleSink();
        Toolbox toolbox = new Toolbox(new Logger("Toolbox", formatter, sink));

        String[][] calls = {
                {"get_time", ""},
                {"get_date", ""},
                {"calculator", "12 * 7"},
                {"calculator", "2^10"},
                {"calculator", "10 / 4"},
                {"calculator", "5 / 0"},          // error: division by zero
                {"calculator", "twelve times 7"}, // error: bad input
                {"roll_dice", ""},
                {"roll_dice", "d20"},
                {"roll_dice", "3d6"},
                {"roll_dice", "banana"},          // error: bad input
                {"fly_to_moon", "now"},           // error: unknown tool
        };

        for (String[] call : calls) {
            String result = toolbox.run(call[0], call[1]);
            System.out.println("  " + call[0] + "(\"" + call[1] + "\") -> " + result);
        }
    }
}
