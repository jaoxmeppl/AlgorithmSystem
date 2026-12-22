package algosystem.app;

/** Entry point and main menu. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        run(new Console(System.in, System.out));
    }

    /** Separate from main() so that the tests can run the whole program with scripted input. */
    public static void run(Console console) {
        SearchMenu searchMenu = new SearchMenu(console);
        AvlMenu avlMenu = new AvlMenu(console);
        try {
            while (true) {
                console.title("ALGORITHM SYSTEM");
                console.out().printf("""
                          1) Searching algorithms
                          2) AVL tree
                          3) Step mode: %s
                          0) Exit
                        """, console.stepMode() ? "ON  (wait for ENTER after each step)" : "OFF (show everything at once)");
                switch (console.readInt("  Choice: ", 0, 3)) {
                    case 1 -> searchMenu.run();
                    case 2 -> avlMenu.run();
                    case 3 -> console.toggleStepMode();
                    default -> {
                        console.out().println("  Goodbye!");
                        return;
                    }
                }
            }
        } catch (Console.EndOfInput e) {
            console.out().println("\n  Input ended. Goodbye!");
        }
    }
}
