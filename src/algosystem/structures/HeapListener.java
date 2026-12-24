package algosystem.structures;

/** Receives events of a {@link MinHeap}. All numbers are indices. */
public interface HeapListener {

    void appended(int index);

    /** The last element is about to replace the minimum. */
    void lastMovedToTop();

    void compared(int first, int second, boolean firstIsSmaller);

    void swapped(int parent, int child);
}
