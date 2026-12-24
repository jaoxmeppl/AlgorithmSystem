package algosystem.structures;

import java.util.List;

/**
 * Immutable picture of the heap demo.
 *
 * @param taken extracted or inspected minimum, or null
 */
public record HeapState(List<Item> items, Integer taken) {

    /** The id lets the browser follow an element while it moves, even if values repeat. */
    public record Item(int id, int value) {
    }
}
