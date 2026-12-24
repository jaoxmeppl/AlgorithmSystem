package algosystem.core;

import java.util.List;
import java.util.Map;

/**
 * One immutable step. The state is a full snapshot, so stepping backwards can never get out of sync.
 *
 * @param codeLine line of the displayed pseudocode starting at 0, or -1
 */
public record Step<S>(int index, StepType type, List<Highlight> highlights, S state,
                      Map<String, Long> counters, Message explanation, int codeLine) {
}
