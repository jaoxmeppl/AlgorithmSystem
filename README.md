# Algorithm System

Interactive Java console program that visualizes searching algorithms and AVL trees in ASCII.
Requires a Java JDK 17 or newer, no libraries.

## Start

```
git clone https://github.com/jaoxmeppl/AlgorithmSystem.git
cd AlgorithmSystem
javac -encoding UTF-8 -d out -sourcepath src src/algosystem/app/Main.java
java -cp out algosystem.app.Main
```

These commands work on Windows, Linux and macOS. On Linux and macOS, `sh run.sh` does the same.

**VS Code:** install the "Extension Pack for Java", open the folder and press F5.

## Tests

```
javac -encoding UTF-8 -d out -sourcepath src src/algosystem/test/SelfTest.java
java -cp out algosystem.test.SelfTest
```

## Architecture

| Package | Responsibility |
|---|---|
| `search` | Linear, Binary, Jump, Interpolation and Exponential Search; `SearchTrace` counts and records steps |
| `tree` | `AvlTree` with insert, delete, search and rotations; reports events to an `AvlListener` |
| `visual` | `ArrayRenderer`, `TreeRenderer`, `TreeNarrator` (events to explanations and diagrams) |
| `app` | Menus, input checking, `Main` |
| `test` | `SelfTest` |

The algorithms never print anything themselves. To add a search algorithm, implement
`SearchAlgorithm` and add it to `SearchAlgorithm.all()`; it then appears in every menu.

## How things are counted

- **Comparison (search):** every `==` or `<` between an element and the target.
- **Comparison (AVL):** every visited node.
- **Iteration:** every loop pass.
- **Balance factor:** height(left) - height(right). LR and RL count as two rotations.
