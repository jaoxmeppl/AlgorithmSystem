package algosystem.search;

import algosystem.core.AlgorithmInfo;

import java.util.List;

/** Common interface of all searches. Add a new one by implementing it and extending {@link #all()}. */
public interface SearchAlgorithm {

    AlgorithmInfo info();

    /** @return an index holding the target, or -1 if it is not in the array */
    int search(int[] array, int target, SearchTrace trace);

    static List<SearchAlgorithm> all() {
        return List.of(new LinearSearch(), new BinarySearch(), new JumpSearch(), new InterpolationSearch(),
                new ExponentialSearch(), new TernarySearch(), new FibonacciSearch());
    }
}
