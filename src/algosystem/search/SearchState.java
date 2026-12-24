package algosystem.search;

/**
 * Everything needed to draw one step. Only low..high can still contain the target.
 *
 * @param current inspected index, or -1 if no single element is inspected
 */
public record SearchState(int[] values, int target, int low, int high, int current) {
}
