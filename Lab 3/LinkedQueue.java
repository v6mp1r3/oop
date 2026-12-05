import java.util.NoSuchElementException;

// Built from our own nodes. No capacity: it never fills up.
public class LinkedQueue<T> implements Queue<T> {

    private static class Node<T> {
        final T value;
        Node<T> next;

        Node(T value) {
            this.value = value;
        }
    }

    private Node<T> head; // dequeue from here
    private Node<T> tail; // enqueue here
    private int size = 0;

    @Override
    public void enqueue(T item) {
        if (item == null) {
            throw new IllegalArgumentException("null items are not allowed");
        }
        Node<T> node = new Node<>(item);
        if (tail == null) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
        size++;
    }

    @Override
    public T dequeue() {
        if (isEmpty()) {
            throw new NoSuchElementException("dequeue from an empty LinkedQueue");
        }
        T item = head.value;
        head = head.next;
        if (head == null) {
            tail = null;
        }
        size--;
        return item;
    }

    @Override public int size()        { return size; }
    @Override public boolean isEmpty() { return size == 0; }
}
