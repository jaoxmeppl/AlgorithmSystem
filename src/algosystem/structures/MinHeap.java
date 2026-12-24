package algosystem.structures;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/** Array based binary heap. The smallest element is always at index 0. */
public final class MinHeap<T> {

    private final Comparator<? super T> order;
    private final List<T> items = new ArrayList<>();
    private HeapListener listener; // null = nobody watches

    public MinHeap(Comparator<? super T> order) {
        this.order = order;
    }

    public void setListener(HeapListener listener) {
        this.listener = listener;
    }

    public static int parent(int index) {
        return (index - 1) / 2;
    }

    public static int left(int index) {
        return 2 * index + 1;
    }

    public static int right(int index) {
        return 2 * index + 2;
    }

    /** O(log n) */
    public void insert(T item) {
        items.add(item);
        if (listener != null) {
            listener.appended(items.size() - 1);
        }
        siftUp(items.size() - 1);
    }

    /** O(1) */
    public T peek() {
        if (items.isEmpty()) {
            throw new NoSuchElementException("heap is empty");
        }
        return items.get(0);
    }

    /** O(log n) */
    public T extractMin() {
        T minimum = peek();
        T last = items.remove(items.size() - 1);
        if (!items.isEmpty()) {
            items.set(0, last);
        }
        if (listener != null) {
            listener.lastMovedToTop();
        }
        siftDown(0);
        return minimum;
    }

    /** Replaces the content and orders it from the last inner node up to the root. O(n) */
    public void build(Collection<? extends T> values) {
        load(values);
        for (int i = items.size() / 2 - 1; i >= 0; i--) {
            siftDown(i);
        }
    }

    /** Takes over values that already are a heap, see {@link #isHeap()}. */
    public void load(Collection<? extends T> values) {
        items.clear();
        items.addAll(values);
    }

    private void siftUp(int start) {
        int child = start;
        while (child > 0 && smaller(child, parent(child))) {
            swap(parent(child), child);
            child = parent(child);
        }
    }

    private void siftDown(int start) {
        int node = start;
        while (left(node) < items.size()) {
            int child = left(node);
            if (right(node) < items.size() && smaller(right(node), child)) {
                child = right(node);
            }
            if (!smaller(child, node)) {
                return;
            }
            swap(node, child);
            node = child;
        }
    }

    private boolean smaller(int first, int second) {
        boolean result = order.compare(items.get(first), items.get(second)) < 0;
        if (listener != null) {
            listener.compared(first, second, result);
        }
        return result;
    }

    private void swap(int parent, int child) {
        T moved = items.get(parent);
        items.set(parent, items.get(child));
        items.set(child, moved);
        if (listener != null) {
            listener.swapped(parent, child);
        }
    }

    public boolean isHeap() {
        for (int i = 1; i < items.size(); i++) {
            if (order.compare(items.get(i), items.get(parent(i))) < 0) {
                return false;
            }
        }
        return true;
    }

    public int size() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    /** Copy of the array. */
    public List<T> items() {
        return List.copyOf(items);
    }
}
