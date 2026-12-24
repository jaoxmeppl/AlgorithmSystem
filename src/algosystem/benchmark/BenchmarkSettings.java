package algosystem.benchmark;

import java.util.List;

/** Complete description of a measurement. The same settings always produce the same data. */
public record BenchmarkSettings(String group, List<String> algorithms, List<Integer> sizes, Distribution distribution,
                                int repetitions, int warmup, int seed, int queries) {
}
