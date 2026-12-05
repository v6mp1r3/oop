// enqueue() on a queue that has no room left. Unchecked: it is a programming mistake,
// because the caller can (and should) ask isFull() first, as the Dispatcher does.
public class QueueFullException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public QueueFullException(int capacity) {
        super("queue is full (capacity " + capacity + ")");
    }
}
