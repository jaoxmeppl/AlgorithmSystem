# Algorithm System

Interactive Java console program that visualizes searching algorithms and AVL trees in ASCII.
Requires a Java JDK 17 or newer, no libraries.

| | Start | Tests |
|---|---|---|
| Windows | double-click `run.bat` | `run.bat test` |
| Linux / macOS | `sh run.sh` | `sh run.sh test` |

In an IDE: open the folder, mark `src` as the source folder, run `algosystem.app.Main`.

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
