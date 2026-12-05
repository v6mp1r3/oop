// A generic FIFO queue: the element type T is chosen when the queue is created
// (Queue<Integer>, Queue<String>, Queue<Car>...).
//
// Empty dequeue: we THROW java.util.NoSuchElementException (like java.util.Queue.remove()).
// Returning null would push the problem further away: the caller would crash later with a
// NullPointerException, far from the real mistake. Callers check isEmpty() first.
// For the same reason, null items are not allowed in our queues.
public interface Queue<T> {

    void enqueue(T item);

    T dequeue();

    int size();

    boolean isEmpty();

    default boolean isFull() {
        return false; // most queues never fill up
    }
}
