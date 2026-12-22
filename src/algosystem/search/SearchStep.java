package algosystem.search;

/** Snapshot of one step: active range, inspected index (-1 = none), explanation, comparisons so far. */
public record SearchStep(int low, int high, int current, String note, long comparisonsSoFar) {
}
