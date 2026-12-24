package algosystem.search;

/**
 * Everything needed to draw one step. Only low..high can still contain the target.
 *
 * @param current inspected index, or -1 if no single element is inspected
 * @param blockFrom first index of the block that is being tested, or -1
 * @param blockTo   last index of this block
 * @param blockSize size the block should have, e.g. a Fibonacci number; it can be cut off at the end
 */
public record SearchState(int[] values, int target, int low, int high, int current,
                          int blockFrom, int blockTo, int blockSize) {
}
