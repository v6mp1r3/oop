import java.util.NoSuchElementException;

// A fixed-size array used in a circle: when the end of the array is reached,
// the next element goes to index 0 again. Full -> QueueFullException.
public class CircularQueue<T> implements Queue<T> {

    private final Object[] items; // Java cannot create a "new T[]", so we store Objects
    private int head = 0;         // index of the oldest element
    private int size = 0;

    public CircularQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive, got " + capacity);
        }
        this.items = new Object[capacity];
    }

    @Override
    public void enqueue(T item) {
        if (item == null) {
            throw new IllegalArgumentException("null items are not allowed");
        }
        if (isFull()) {
            throw new QueueFullException(items.length);
        }
        int tail = (head + size) % items.length; // wraps around to 0
        items[tail] = item;
        size++;
    }

    @Override
    @SuppressWarnings("unchecked") // only T objects are ever put in the array
    public T dequeue() {
        if (isEmpty()) {
            throw new NoSuchElementException("dequeue from an empty CircularQueue");
        }
        T item = (T) items[head];
        items[head] = null; // let the garbage collector take it
        head = (head + 1) % items.length;
        size--;
        return item;
    }

    @Override public int size()        { return size; }
    @Override public boolean isEmpty() { return size == 0; }
    @Override public boolean isFull()  { return size == items.length; }

    public int capacity() {
        return items.length;
    }
}
