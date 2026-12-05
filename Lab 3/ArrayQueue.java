import java.util.NoSuchElementException;

// Our third queue ("array" in the config): a circular array that GROWS (doubles) when it is
// full, instead of throwing. The capacity is only the starting size, so it is never full.
public class ArrayQueue<T> implements Queue<T> {

    public static final int DEFAULT_CAPACITY = 8;

    private Object[] items;
    private int head = 0;
    private int size = 0;

    public ArrayQueue() {
        this(DEFAULT_CAPACITY);
    }

    public ArrayQueue(int initialCapacity) {
        if (initialCapacity <= 0) {
            throw new IllegalArgumentException("initial capacity must be positive, got " + initialCapacity);
        }
        this.items = new Object[initialCapacity];
    }

    @Override
    public void enqueue(T item) {
        if (item == null) {
            throw new IllegalArgumentException("null items are not allowed");
        }
        if (size == items.length) {
            grow();
        }
        items[(head + size) % items.length] = item;
        size++;
    }

    // Copies the elements, oldest first, into an array twice as big, starting at index 0.
    private void grow() {
        Object[] bigger = new Object[items.length * 2];
        for (int i = 0; i < size; i++) {
            bigger[i] = items[(head + i) % items.length];
        }
        items = bigger;
        head = 0;
    }

    @Override
    @SuppressWarnings("unchecked")
    public T dequeue() {
        if (isEmpty()) {
            throw new NoSuchElementException("dequeue from an empty ArrayQueue");
        }
        T item = (T) items[head];
        items[head] = null;
        head = (head + 1) % items.length;
        size--;
        return item;
    }

    @Override public int size()        { return size; }
    @Override public boolean isEmpty() { return size == 0; }

    public int currentCapacity() {
        return items.length;
    }
}
