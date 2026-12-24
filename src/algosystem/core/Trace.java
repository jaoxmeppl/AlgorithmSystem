package algosystem.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Collects the steps of one run and stops runs that would produce too much data. */
public final class Trace<S> {

    private final List<Step<S>> steps = new ArrayList<>();

    public void add(StepType type, List<Highlight> highlights, S state,
                    Map<String, Long> counters, Message explanation, int codeLine) {
        if (steps.size() >= Limits.TRACE_STEPS) {
            throw new ValidationException("steps", "error.traceTooLong", Limits.TRACE_STEPS);
        }
        steps.add(new Step<>(steps.size(), type, List.copyOf(highlights), state,
                Map.copyOf(counters), explanation, codeLine));
    }

    public List<Step<S>> steps() {
        return List.copyOf(steps);
    }

    public int size() {
        return steps.size();
    }

    public Step<S> last() {
        return steps.get(steps.size() - 1);
    }
}
