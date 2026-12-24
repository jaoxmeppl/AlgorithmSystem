package algosystem.sort;

/**
 * Everything needed to draw one step. Every element has an id, which is its index in the input,
 * so equal values can still be told apart. Positions that do not apply are -1.
 *
 * @param values   value of every id
 * @param row      id at every position, -1 = empty place
 * @param second   id at every position of the second row used for merging, or null
 * @param lifted   id of the element that is held above the row
 * @param low      first position of the active range
 * @param high     last position of the active range
 * @param boundary first position behind the area of smaller values (quick sort) or of the right half (merge sort)
 * @param heapSize number of elements that belong to the heap
 * @param pass     number of the current pass, 0 = not used
 * @param depth    recursion depth, 0 = not used
 */
public record SortState(int[] values, int[] row, int[] second, int lifted, int low, int high,
                        int boundary, int heapSize, int pass, int depth) {
}
