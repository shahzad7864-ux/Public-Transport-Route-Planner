# Public Transport Route Planner Using Java and Data Structures (Project 89)

## Ocean Glass desktop dashboard

With JDK 17 or newer and Maven on your PATH, run these commands from the project directory in Windows Command Prompt.

```cmd
mvn test
java -cp target/classes com.routeplanner.ui.GuiMain
```

Choose two stops and a mode, then select **Run Query**. **Animate Steps** replays search events, including queue operations, DFS branch changes, and tentative travel times. Use Previous or Next to inspect a step. Reset or starting another query interrupts playback. **Compare BFS vs Dijkstra** shows both routes and their measured costs. The network editor accepts directed and bidirectional connections. Reduced motion disables ambient graph movement.



- **Student:** Shahzad Hussain
- **ERP ID:** RU-25-11325
- **Course:** Object Oriented Programming with Java (`RU-200-01-00029`)
- **University:** Rungta International Skills University, Bhilai
- **Code Version:** `1.0.0`

## 1. Prerequisites

- **Java:** JDK 17 or higher (verified on Java `25.0.2` compiling with `--release 17`)
- **Maven:** Apache Maven 3.9+ (verified on Maven `3.9.16`)
- **Test Framework:** JUnit 5 (`org.junit.jupiter:junit-jupiter:5.11.4`, managed by `pom.xml`)

## 2. Build, Test, and Run Commands

If `mvn` is on your `PATH`, use `mvn`. On this machine, Maven is available at:

```powershell
$MVN = "C:\Users\in laptops\.antigravity-ide\extensions\oracle.oracle-java-27.0.1-universal\nbcode\java\maven\bin\mvn.cmd"
```

### Build and Run All Automated Tests

```powershell
& $MVN test
```

### Run the Interactive Console Application

```powershell
& $MVN compile
java -cp target/classes com.routeplanner.Main
```

*(If your Windows terminal uses a legacy code page and shows `` for `—`, run `[Console]::OutputEncoding = [System.Text.Encoding]::UTF8` before `java`.)*

### Run the Desktop GUI (Java Swing)

```powershell
& $MVN compile
java -cp target/classes com.routeplanner.ui.GuiMain
```

GUI features:
- Interactive graph canvas (`A`–`E` default network with travel-time badges and directional arrows for one-way links).
- **From / To / Mode** selectors (`BFS`, `DFS`, `Dijkstra`) with **Run Query**, **Compare BFS vs Dijkstra**, **Animate Steps**, and **Reset**.
- **Load Custom Network...** dialog with 1-click presets (`Default Sample`, `Add Isolated Stop F`, `One-Way A -> B`) and **Restore Default Sample**.

### Quick A-to-E Viva Demo

1. Start the application and press `1` to list stops (`A` through `E`).
2. Press `2` (BFS), enter `A` then `E` -> observes `A -> B -> E`, `2` links, `1` intermediate stop, `16` minutes.
3. Press `4` (Dijkstra), enter `A` then `E` -> observes `A -> C -> B -> D -> E`, `4` links, `3` intermediate stops, `10` minutes.
4. Press `3` (DFS), enter `A` then `E` -> observes exploration order `A -> B -> D -> E -> C`, reachable set `{A, B, C, D, E}`, and `Yes`.
5. Enter an invalid stop ID (e.g., `Z`), observe the recovery prompt, then enter `A` and `E`, and press `5` to exit.

## 3. Test Evidence Table

All 36 automated JUnit 5 tests (24 core/acceptance tests: `AcceptanceTest`: 12, `RoutePlannerTest`: 6, `TransportGraphTest`: 5, `ConsoleUITest`: 1; plus 12 UI tests: `GraphPanelTest`: 3, `QueryPresenterTest`: 3, `GraphHighlightTest`: 3, `NetworkTextParserTest`: 3) ran after the final code edit and passed (`Tests run: 36, Failures: 0, Errors: 0, Skipped: 0`).

| Test ID | Dataset Version | Code Version | Expected Result | Observed Result | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **T01** | SampleNetwork v1.0 (5 stops, 14 directed edges) | 1.0.0 | BFS A to E: `A -> B -> E`, 2 links, 16 minutes | `A -> B -> E`, 2 links, 1 intermediate stop, 16 minutes | **PASS** |
| **T02** | SampleNetwork v1.0 | 1.0.0 | Dijkstra A to E: `A -> C -> B -> D -> E`, 4 links, 10 minutes | `A -> C -> B -> D -> E`, 4 links, 3 intermediate stops, 10 minutes | **PASS** |
| **T03** | SampleNetwork v1.0 | 1.0.0 | DFS from A: reachable set `{A, B, C, D, E}` | Reachable set `{A, B, C, D, E}`, exploration order `A -> B -> D -> E -> C` | **PASS** |
| **T04** | SampleNetwork v1.0 + isolated stop `F` | 1.0.0 | A to F is `UNREACHABLE`; DFS from A excludes `F` | BFS & Dijkstra return `UNREACHABLE`; DFS `destinationReachable=false`, `F` excluded | **PASS** |
| **T05** | SampleNetwork v1.0 | 1.0.0 | Route A to A: Path `[A]`, 0 links, 0 intermediate stops, 0 minutes | BFS & Dijkstra return `[A]`, 0 links, 0 intermediate stops, 0 minutes | **PASS** |
| **T06** | SampleNetwork v1.0 / negative-weight fixture | 1.0.0 | Unknown ID rejects query; negative time rejects dataset | `IllegalArgumentException` thrown for unknown ID and negative weight | **PASS** |
| **T07** | One-way fixture (`A -> B` only) | 1.0.0 | B to A is `UNREACHABLE` | BFS & Dijkstra return `UNREACHABLE`; DFS returns `false` | **PASS** |
| **T08** | Zero-cost cycle fixture (`A->B->C->A`, 0 min) | 1.0.0 | Search terminates; equal costs cause no new relaxation | BFS & Dijkstra terminate with `0` minutes; `staleEntriesSkipped=0` | **PASS** |
| **T09** | Stale heap fixture (`A->B(10), A->C(1), C->B(1), B->D(20)`) | 1.0.0 | `A -> C -> B -> D` at 22 minutes; obsolete `B(10)` skipped | `A -> C -> B -> D` at 22 minutes; `staleEntriesSkipped >= 1` verified | **PASS** |
| **T10** | SampleNetwork v1.0 | 1.0.0 | Repeated mixed queries are independent | Repeated BFS, DFS, and Dijkstra queries return identical results | **PASS** |
| **Extra-1** | SampleNetwork v1.0 | 1.0.0 | Independent edge-weight sum matches `totalMinutes` | Verified across all tests via `sumSelectedEdges(result)` | **PASS** |
| **Extra-2** | SampleNetwork v1.0 | 1.0.0 | Dijkstra matches exhaustive simple-path enumeration for all pairs | Verified for all 25 `(source, destination)` pairs | **PASS** |
| **Extra-3** | Unit-weight fixture (1 min/edge) | 1.0.0 | BFS link count equals Dijkstra travel time for reachable pairs | Verified for all 25 `(source, destination)` pairs | **PASS** |

## 4. Captured Console Session

Executed via `java -cp target/classes com.routeplanner.Main` with inputs `1`, `2 / A / E`, `4 / A / E`, `3 / A / E`, `2 / Z / A / E`, `5`:

```text
============================================================
Public Transport Route Planner (Java Console Application)
============================================================
Menu:
1. List stops
2. Find route with fewest links — BFS
3. Check reachable stops — DFS
4. Find minimum-time route — Dijkstra
5. Exit
Enter your choice (1-5): Available stops:
  A - Central Terminal
  B - Market Square
  C - City Hospital
  D - Railway Junction
  E - University Gate

Menu:
1. List stops
2. Find route with fewest links — BFS
3. Check reachable stops — DFS
4. Find minimum-time route — Dijkstra
5. Exit
Enter your choice (1-5): Enter starting stop ID: Enter destination stop ID: --- Route Result ---
Objective: Fewest links (BFS)
Path: A -> B -> E (A (Central Terminal) -> B (Market Square) -> E (University Gate))
Links: 2
Intermediate stops: 1
Total travel time: 16 minutes (static travel time; waiting time is excluded)

Menu:
1. List stops
2. Find route with fewest links — BFS
3. Check reachable stops — DFS
4. Find minimum-time route — Dijkstra
5. Exit
Enter your choice (1-5): Enter starting stop ID: Enter destination stop ID: --- Route Result ---
Objective: Minimum travel time (Dijkstra)
Path: A -> C -> B -> D -> E (A (Central Terminal) -> C (City Hospital) -> B (Market Square) -> D (Railway Junction) -> E (University Gate))
Links: 4
Intermediate stops: 3
Total travel time: 10 minutes (static travel time; waiting time is excluded)

Menu:
1. List stops
2. Find route with fewest links — BFS
3. Check reachable stops — DFS
4. Find minimum-time route — Dijkstra
5. Exit
Enter your choice (1-5): Enter starting stop ID: Enter destination stop ID to check: --- Reachability Result ---
Objective: Reachability check (DFS)
Reachable stops from A (Central Terminal): A (Central Terminal), B (Market Square), D (Railway Junction), E (University Gate), C (City Hospital)
Exploration order (DFS): A -> B -> D -> E -> C
Is E (University Gate) reachable? Yes

Menu:
1. List stops
2. Find route with fewest links — BFS
3. Check reachable stops — DFS
4. Find minimum-time route — Dijkstra
5. Exit
Enter your choice (1-5): Enter starting stop ID: Unknown stop ID 'Z'. Please enter one of: A, B, C, D, E.
Enter starting stop ID: Enter destination stop ID: --- Route Result ---
Objective: Fewest links (BFS)
Path: A -> B -> E (A (Central Terminal) -> B (Market Square) -> E (University Gate))
Links: 2
Intermediate stops: 1
Total travel time: 16 minutes (static travel time; waiting time is excluded)

Menu:
1. List stops
2. Find route with fewest links — BFS
3. Check reachable stops — DFS
4. Find minimum-time route — Dijkstra
5. Exit
Enter your choice (1-5): Exiting Public Transport Route Planner. Goodbye!
```

## 5. Technical Explanation

### Class Responsibilities

- `Stop`: Immutable value object holding a validated stop ID and display name.
- `Edge`: Immutable directed connection holding a stable ID, source ID, destination ID, and nonnegative travel time in minutes.
- `TransportGraph`: Unmodifiable graph owning stops and outgoing adjacency lists (sorted by destination stop ID ascending), built atomically via `TransportGraph.Builder` so invalid records never leave a partially loaded graph.
- `SampleNetwork`: Loads the 5-stop, 7-bidirectional-connection (14 directed edges) sample dataset and parses custom one-way/bidirectional stop and connection lines.
- `RoutePlanner`: Stateless query service validating stop IDs and running BFS, explicit-stack DFS, Dijkstra's algorithm (with `long` checked addition), and shared predecessor-based route reconstruction.
- `RouteResult`, `RouteStatus`, `ReachabilityResult`: Immutable data transfer objects separating route outcomes (`FOUND` / `UNREACHABLE`) from DFS reachability results.
- `ConsoleUI` & `Main`: Interactive console menu with input trimming, validation/recovery, and formatted output.
- `com.routeplanner.ui` (`GuiMain`, `GraphPanel`, `StopLayout`, `ControlPanel`, `ResultPanel`, `QueryPresenter`, `GraphHighlight`, `NetworkEditorDialog`, `NetworkTextParser`, `QueryMode`): Java Swing desktop GUI with visual route/reachability highlighting, BFS vs Dijkstra comparison, step-by-step animation, and custom network loading.

### Algorithm Complexity

Let $V$ be the number of stops and $E$ be the number of directed edges:

- **BFS (Fewest Links):** $O(V + E)$ time, $O(V)$ auxiliary space for the FIFO queue, visited set, and predecessor map.
- **DFS (Reachability):** $O(V + E)$ time, $O(V)$ auxiliary space for the explicit stack, visited set, and exploration list.
- **Dijkstra (Minimum Travel Time):** $O((V + E) \log V)$ time using `java.util.PriorityQueue`, $O(V + E)$ auxiliary space (including stale heap entries that are skipped on poll).

### Why the 10-Minute Journey Has More Links

BFS and Dijkstra optimize different objectives:

- **BFS** minimizes the **number of links** (unweighted hop count). From `A` to `E`, `A -> B -> E` uses only **2 links** (`A->B` = 4 min, `B->E` = 12 min), giving **16 minutes**.
- **Dijkstra** minimizes **total travel time** (sum of edge weights). It avoids the expensive `B -> E` (12 min) link and instead takes `A -> C` (2 min) + `C -> B` (1 min) + `B -> D` (5 min) + `D -> E` (2 min) = **10 minutes** across **4 links**.

In this illustrative dataset, the 10-minute route is **6 minutes faster** ($16 - 10 = 6$ minutes) than the 2-link route because taking two extra short links (`A->C->B` and `B->D->E`) bypasses the 12-minute `B->E` link.
