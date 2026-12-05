import java.util.List;
import java.util.NoSuchElementException;

// java -cp out Demo
// Everything hard-coded, no config file: the three queues with Integers and Strings,
// the sinks and formatters, and two stations with hand-made cars.
public class Demo {

    public static void main(String[] args) {
        queues();
        logging();
        stations();
    }

    private static void queues() {
        System.out.println("=== Queues ===");

        // The same test code works for every implementation: it only knows Queue<Integer>.
        List<Queue<Integer>> queues = List.of(new CircularQueue<>(3), new LinkedQueue<>(), new ArrayQueue<>(2));
        for (Queue<Integer> q : queues) {
            q.enqueue(1);
            q.enqueue(2);
            q.enqueue(3);
            System.out.print(q.getClass().getSimpleName() + ": full=" + q.isFull() + ", out:");
            q.dequeue();
            q.enqueue(4); // in CircularQueue this one goes to index 0 (wrap-around)
            while (!q.isEmpty()) {
                System.out.print(" " + q.dequeue());
            }
            System.out.println("   (expected 2 3 4)");
        }

        Queue<String> words = new CircularQueue<>(2);
        words.enqueue("hello");
        words.enqueue("world");
        try {
            words.enqueue("!");
        } catch (QueueFullException e) {
            System.out.println("CircularQueue<String>: " + e.getMessage());
        }

        Queue<String> empty = new LinkedQueue<>();
        try {
            empty.dequeue();
        } catch (NoSuchElementException e) {
            System.out.println("LinkedQueue<String>: " + e.getMessage());
        }

        ArrayQueue<Integer> growing = new ArrayQueue<>(2);
        for (int i = 0; i < 10; i++) {
            growing.enqueue(i);
        }
        System.out.println("ArrayQueue grew from 2 to " + growing.currentCapacity() + " slots, size " + growing.size());
        System.out.println();
    }

    private static void logging() {
        System.out.println("=== Sinks and formatters ===");
        Sink both = new MultiSink(List.of(new ConsoleSink(), new FileSink("demo.log")));
        Logger pattern = new Logger("Main", new PatternFormatter(), both);
        pattern.info("Hello (on the screen AND in demo.log)");

        Logger json = new Logger("Json", new JsonFormatter(), new ConsoleSink());
        json.warn("A message with \"quotes\", a \\ backslash and a\nnewline");

        try (Sink async = new AsyncSink(new ConsoleSink())) {
            Logger fast = new Logger("Async", new PatternFormatter("[%l] %n: %m"), async);
            for (int i = 1; i <= 3; i++) {
                fast.info("async line " + i);
            }
        } // close(): every queued line is written before we go on
        both.close();
        System.out.println();
    }

    private static void stations() {
        System.out.println("=== Stations with hard-coded cars ===");
        Stats stats = new Stats();
        Formatter formatter = new PatternFormatter("[%l] %n: %m");
        Sink console = new ConsoleSink();
        Logger log = new Logger("Demo", LogLevel.TRACE, formatter, console);
        Logger northLog = new Logger("north", LogLevel.TRACE, formatter, console);
        Logger expressLog = new Logger("express", LogLevel.TRACE, formatter, console);

        CarStation north = new CarStation("north", new CircularQueue<>(8),
                new ElectricStation(stats, northLog), new PeopleDinner(stats, northLog), northLog);
        CarStation express = new CarStation("express", new LinkedQueue<>(),
                new GasStation(stats, expressLog), new NoDining(), expressLog); // Null Object, not null

        List<Car> cars = List.of(
                new Car(1, CarType.ELECTRIC, Passengers.PEOPLE, true, 30),
                new Car(2, CarType.GAS, Passengers.ROBOTS, false, 45),
                new Car(3, CarType.ELECTRIC, Passengers.ROBOTS, false, 20),
                new Car(4, CarType.GAS, Passengers.PEOPLE, true, 50)); // express has no restaurant

        Dispatcher dispatcher = new Dispatcher(List.of(north, express), 5, log);
        for (Car car : cars) {
            try {
                dispatcher.dispatch(car);
            } catch (NoStationException e) {
                log.error(e.getMessage());
                stats.recordUnserved();
            }
        }
        dispatcher.finish();
        System.out.println(stats.toJson());
    }
}
