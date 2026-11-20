import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// A chat agent with a name, a personality, a memory and a toolbox.
//
// Composition vs aggregation in this class:
//   - memory    : AGGREGATION. Created outside (Memory.tier2()) and given to the agent.
//                 It can outlive the agent, or even be shared by two agents.
//   - client    : COMPOSITION. The agent creates its own LMStudioClient.
//   - toolbox   : COMPOSITION. The agent creates its own Toolbox.
//   - formatter + sink: AGGREGATION. Created once in main and shared by every logger.
public class Agent {

    // How many tool calls the model may make for ONE user question,
    // so a model that keeps calling tools cannot loop forever.
    public static final int MAX_TOOL_CALLS = 3;

    private final String name;
    private final String personality;
    private final Memory memory;
    private final LMStudioClient client;
    private final Toolbox toolbox;
    private final Logger logger;

    public Agent(String name, String personality, Memory memory,
                 String baseUrl, String model, Formatter formatter, ConsoleSink sink) {
        this.name = name;
        this.personality = personality;
        this.memory = memory;
        this.logger = new Logger("Agent", formatter, sink);
        this.client = new LMStudioClient(baseUrl, model);
        this.toolbox = new Toolbox(new Logger("Toolbox", formatter, sink));
        logger.trace("Agent % created (model % at %, memory capacity % messages)",
                name, model, baseUrl, memory.getCapacity());
    }

    public String getName() {
        return name;
    }

    // One user question in, one final answer out. In between, the model may call tools.
    public String chat(String userMessage) {
        // The request = system message + memory + the new question (+ tool results later).
        List<Message> conversation = new ArrayList<>();
        conversation.add(systemMessage());
        conversation.addAll(memory.getMessages());
        conversation.add(Message.user(userMessage));

        int toolCalls = 0;
        while (true) {
            LMResponse response = ask(conversation);
            if (response == null) {
                // The error was already logged. We do not store a failed exchange in memory.
                return "(" + name + " cannot answer right now. Is the LM Studio server running?)";
            }

            String answer = stripThinking(response.getContent());
            Map<String, Object> toolCall = findToolCall(answer);

            if (toolCall == null) {
                // A normal text answer: this is the final answer.
                remember(userMessage, answer);
                return answer;
            }

            if (toolCalls >= MAX_TOOL_CALLS) {
                logger.warn("Tool call limit (%) reached for one question, stopping", MAX_TOOL_CALLS);
                String giveUp = "Sorry, I got stuck using my tools. Try asking in a different way.";
                remember(userMessage, giveUp);
                return giveUp;
            }
            toolCalls++;

            String result = handleToolCall(toolCall);
            // Keep the tool call and its result in THIS request only (not in memory),
            // then ask the model again.
            conversation.add(Message.assistant(answer));
            conversation.add(Message.user("Tool " + toolCall.get("tool") + " returned: " + result
                    + "\nNow answer my previous question in plain text, not JSON."));
        }
    }

    // The personality and the tool protocol. Sent first in every request, never stored in memory.
    private Message systemMessage() {
        return Message.system(
                "Your name is " + name + ". You are " + personality + ".\n"
                + "Keep your answers short (one to three sentences).\n"
                + "\n"
                + "You have tools. If you need a tool, answer ONLY with a JSON object, like:\n"
                + "{ \"tool\": \"calculator\", \"input\": \"12 * 7\" }\n"
                + "Available tools:\n"
                + "- get_time: the current time (input \"\")\n"
                + "- get_date: today's date (input \"\")\n"
                + "- calculator: two numbers and one operator + - * / % ^ (input like \"12 * 7\")\n"
                + "- roll_dice: roll dice (input like \"6\", \"d20\" or \"2d6\")\n"
                + "Use a tool for any time, date, math or dice question. Never guess those.\n"
                + "If you do not need a tool, answer normally (NOT JSON).");
    }

    // Sends the conversation and logs the numbers. Returns null if anything went wrong.
    private LMResponse ask(List<Message> conversation) {
        logger.trace("Sending request with % messages", conversation.size());
        try {
            LMResponse r = client.send(conversation);
            logger.info("Answer in %s: prompt tokens %, completion tokens %, % tokens/s",
                    String.format(Locale.ROOT, "%.2f", r.getSeconds()), r.getPromptTokens(),
                    r.getCompletionTokens(), String.format(Locale.ROOT, "%.1f", r.getTokensPerSecond()));
            return r;
        } catch (LMStudioException e) {
            logger.error(e.getMessage());
            return null;
        }
    }

    // Returns the parsed tool call, or null if the answer is a normal text answer.
    // Models often wrap the JSON in extra text or ``` fences, so we keep only the part
    // between the first "{" and the last "}" and try to parse that.
    private Map<String, Object> findToolCall(String answer) {
        int start = answer.indexOf('{');
        int end = answer.lastIndexOf('}');
        if (start == -1 || end <= start) {
            return null;
        }

        Object parsed;
        try {
            parsed = Json.parse(answer.substring(start, end + 1));
        } catch (IllegalArgumentException e) {
            logger.warn("Answer contains braces but is not valid JSON, treating it as text");
            return null;
        }

        if (!(parsed instanceof Map) || !((Map<?, ?>) parsed).containsKey("tool")) {
            return null; // JSON, but not a tool call
        }
        if (start > 0 || end < answer.length() - 1) {
            logger.warn("The model wrapped the tool call JSON in extra text");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> call = (Map<String, Object>) parsed;
        return call;
    }

    private String handleToolCall(Map<String, Object> call) {
        Object tool = call.get("tool");
        Object input = call.get("input");

        String toolName = tool == null ? null : tool.toString();
        String toolInput;
        if (input == null) {
            toolInput = "";
        } else if (input instanceof Double) {
            toolInput = Toolbox.niceNumber((Double) input); // { "input": 6 } -> "6"
        } else {
            toolInput = input.toString();
        }

        logger.trace("Model asked for tool % with input \"%\"", toolName, toolInput);
        return toolbox.run(toolName, toolInput);
    }

    private void remember(String userMessage, String answer) {
        int dropped = memory.addExchange(Message.user(userMessage), Message.assistant(answer));
        logger.trace("Added user message to memory");
        logger.trace("Added assistant message to memory (% / % messages)",
                memory.size(), memory.getCapacity());
        if (dropped > 0) {
            logger.warn("Memory is full, dropped the % oldest messages", dropped);
        }
    }

    // Some "thinking" models put <think>...</think> before the answer. We only keep the answer.
    private static String stripThinking(String text) {
        int close = text.lastIndexOf("</think>");
        if (close != -1) {
            return text.substring(close + "</think>".length()).trim();
        }
        return text.trim();
    }
}
