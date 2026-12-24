package algosystem.sort;

import algosystem.core.AlgorithmInfo;

import java.util.List;

/** Common interface of all sorting algorithms. */
public interface SortAlgorithm {

    AlgorithmInfo info();

    /** True if equal values keep their order. */
    boolean stable();

    /** True if the average effort is quadratic. The benchmark then allows only smaller sizes. */
    boolean quadratic();

    void sort(SortRun run);

    static List<SortAlgorithm> all() {
        return List.of(new BubbleSort(), new SelectionSort(), new InsertionSort(), new MergeSort(),
                new QuickSort(), new HeapSort());
    }
}
