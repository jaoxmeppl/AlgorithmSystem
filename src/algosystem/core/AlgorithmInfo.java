package algosystem.core;

/**
 * Facts about one algorithm or operation. The complexity page is generated from these records.
 * Names and descriptions are looked up in the language file with the key algo.(id).
 *
 * @param category  search, avl, heap or graph
 * @param codeLines number of pseudocode lines, 0 if there are none
 */
public record AlgorithmInfo(String id, String category, String best, String average, String worst,
                            String space, boolean needsSorted, int codeLines) {
}
