package algosystem.search;

import java.util.List;

/** Common interface of all search algorithms. Add a new one by implementing it and extending {@link #all()}. */
public interface SearchAlgorithm {

    String name();

    String bestCase();

    String averageCase();

    String worstCase();

    boolean requiresSortedArray();

    String explanation();

    /** @return an index holding the target, or -1 if it is not in the array */
    int search(int[] array, int target, SearchTrace trace);

    static List<SearchAlgorithm> all() {
        return List.of(new LinearSearch(), new BinarySearch(), new JumpSearch(),
                new InterpolationSearch(), new ExponentialSearch());
    }
}
