// A sink is the place where finished log lines end up.
// After the refactor, this is the ONLY class in the logging code that prints to the console.
public class ConsoleSink {

    public void write(String line) {
        System.out.println(line);
    }
}
