import java.util.ArrayList;
import java.util.List;

// The conversation so far. A language model is stateless, so the agent sends all of this
// with every request to fake a "memory".
//
// Only whole exchanges are stored: one user message + the final assistant answer.
// When the memory is full, the OLDEST exchange (2 messages) is dropped. We never drop only
// half an exchange: an answer without its question (or the other way round) confuses the model.
// The system message is not stored here; the agent puts it in front of every request.
public class Memory {

    private final int capacity; // in messages, always even
    private final List<Message> messages = new ArrayList<>();

    public Memory(int capacity) {
        if (capacity < 2) {
            capacity = 2;
        }
        this.capacity = capacity - (capacity % 2); // keep it even (whole exchanges)
    }

    // Three ready-made sizes. Kept small on purpose so dropping is easy to test.
    public static Memory tier1() { return new Memory(4); }   // 2 exchanges
    public static Memory tier2() { return new Memory(10); }  // 5 exchanges
    public static Memory tier3() { return new Memory(30); }  // 15 exchanges

    // Adds one exchange. Returns how many old messages had to be dropped (0 if none),
    // so the caller can log a WARN.
    public int addExchange(Message user, Message assistant) {
        messages.add(user);
        messages.add(assistant);

        int dropped = 0;
        while (messages.size() > capacity) {
            messages.remove(0); // oldest user message
            messages.remove(0); // its answer
            dropped += 2;
        }
        return dropped;
    }

    // A copy, so nobody outside can change the memory by accident.
    public List<Message> getMessages() {
        return new ArrayList<>(messages);
    }

    public int size() {
        return messages.size();
    }

    public int getCapacity() {
        return capacity;
    }

    public void clear() {
        messages.clear();
    }
}
