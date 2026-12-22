package algosystem.tree;

/** The four imbalance cases of an AVL tree. */
public enum RotationCase {
    LL("Left-Left", "The node is left-heavy and its left child is not right-heavy.",
            "One RIGHT rotation: the left child moves up."),
    RR("Right-Right", "The node is right-heavy and its right child is not left-heavy.",
            "One LEFT rotation: the right child moves up."),
    LR("Left-Right", "The node is left-heavy, but its left child is right-heavy (zig-zag).",
            "LEFT rotation at the left child (gives LL), then RIGHT rotation at the node."),
    RL("Right-Left", "The node is right-heavy, but its right child is left-heavy (zig-zag).",
            "RIGHT rotation at the right child (gives RR), then LEFT rotation at the node.");

    private final String title;
    private final String reason;
    private final String fix;

    RotationCase(String title, String reason, String fix) {
        this.title = title;
        this.reason = reason;
        this.fix = fix;
    }

    public String title() {
        return title;
    }

    public String reason() {
        return reason;
    }

    public String fix() {
        return fix;
    }
}
