package algosystem.core;

/** Marks an index, node or edge with a role such as current, found or frontier. */
public record Highlight(String target, String role) {

    public static Highlight of(int index, String role) {
        return new Highlight(Integer.toString(index), role);
    }
}
