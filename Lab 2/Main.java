import java.util.Scanner;

// Track 2: a chat agent on a local LM Studio model.
//
// Run:  java -cp out Main [tier1|tier2|tier3] [pirate|robot] [TRACE|INFO|WARN|ERROR] [model=<id>] [url=<server>]
// Every argument is optional and can be in any order. Defaults: tier2 pirate TRACE, model auto-detected,
// url http://localhost:1234 (LM Studio; Bionic uses http://localhost:1235).
//
// In the chat:  quit  -> exit     /memory -> show what the agent remembers
public class Main {

    public static void main(String[] args) {
        Memory memory = Memory.tier2();
        String tierName = "tier2";
        String persona = "pirate";
        String model = null;
        String url = LMStudioClient.DEFAULT_URL;
        LogLevel level = LogLevel.TRACE;

        for (String arg : args) {
            switch (arg.toLowerCase()) {
                case "tier1": memory = Memory.tier1(); tierName = "tier1"; break;
                case "tier2": memory = Memory.tier2(); tierName = "tier2"; break;
                case "tier3": memory = Memory.tier3(); tierName = "tier3"; break;
                case "pirate":
                case "robot": persona = arg.toLowerCase(); break;
                case "trace": level = LogLevel.TRACE; break;
                case "info":  level = LogLevel.INFO; break;
                case "warn":  level = LogLevel.WARN; break;
                case "error": level = LogLevel.ERROR; break;
                default:
                    if (arg.startsWith("model=")) {
                        model = arg.substring("model=".length());
                    } else if (arg.startsWith("url=")) {
                        url = arg.substring("url=".length());
                    } else {
                        System.out.println("Unknown argument ignored: " + arg);
                    }
            }
        }
        Logger.setLevel(level);

        // ONE formatter and ONE sink, shared by every logger in the program (aggregation).
        Formatter formatter = new Formatter("[%t] [%l] %n: %m");
        ConsoleSink sink = new ConsoleSink();
        Logger logger = new Logger("Main", formatter, sink);

        if (model == null) {
            model = LMStudioClient.detectModel(url);
            if (model == null) {
                logger.error("Could not detect a model: LM Studio is not running at %", url);
                model = "local-model"; // keep going; every chat() call will report the error
            } else {
                logger.info("Using model %", model);
            }
        }

        Agent agent;
        if (persona.equals("robot")) {
            agent = new Agent("Unit-7", "a very polite robot butler who speaks formally and briefly",
                    memory, url, model, formatter, sink);
        } else {
            agent = new Agent("Captain Byte", "a grumpy pirate who answers in short sentences",
                    memory, url, model, formatter, sink);
        }
        logger.info("Memory %: capacity % messages", tierName, memory.getCapacity());

        System.out.println("Chat with " + agent.getName() + ". Type 'quit' to exit, '/memory' to see the memory.");
        Scanner in = new Scanner(System.in);
        while (true) {
            System.out.print("\nYou: ");
            if (!in.hasNextLine()) {
                break; // end of input (Ctrl+D)
            }
            String line = in.nextLine().trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.equalsIgnoreCase("quit")) {
                break;
            }
            if (line.equalsIgnoreCase("/memory")) {
                System.out.println("Memory (" + memory.size() + "/" + memory.getCapacity() + "):");
                for (Message m : memory.getMessages()) {
                    System.out.println("  " + m);
                }
                continue;
            }

            String answer = agent.chat(line);
            System.out.println(agent.getName() + ": " + answer);
        }
        System.out.println("Bye!");
    }
}
