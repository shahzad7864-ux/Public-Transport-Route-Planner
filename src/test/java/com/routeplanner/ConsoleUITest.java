package com.routeplanner;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleUITest {

    @Test
    void consoleSessionListsStopsRunsAllModesRecoversFromUnknownIdAndExits() {
        String simulatedInput = String.join(System.lineSeparator(),
                "1",        // List stops
                "2",        // BFS A -> E
                " A ",
                " E ",
                "4",        // Dijkstra A -> E
                "A",
                "E",
                "3",        // DFS A -> E
                "A",
                "E",
                "9",        // Invalid menu choice
                "2",        // BFS with unknown ID then recover
                "Z",
                "A",
                "E",
                "5"         // Exit
        ) + System.lineSeparator();

        TransportGraph graph = SampleNetwork.createDefaultGraph();
        RoutePlanner planner = new RoutePlanner(graph);
        ByteArrayInputStream in = new ByteArrayInputStream(simulatedInput.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(baos, true, StandardCharsets.UTF_8);

        ConsoleUI ui = new ConsoleUI(graph, planner, in, out);
        ui.run();

        String output = baos.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("A - Central Terminal"));
        assertTrue(output.contains("A -> B -> E"));
        assertTrue(output.contains("16 minutes (static travel time; waiting time is excluded)"));
        assertTrue(output.contains("A -> C -> B -> D -> E"));
        assertTrue(output.contains("10 minutes (static travel time; waiting time is excluded)"));
        assertTrue(output.contains("Exploration order (DFS): A -> B -> D -> E -> C"));
        assertTrue(output.contains("Is E (University Gate) reachable? Yes"));
        assertTrue(output.contains("Invalid menu choice '9'"));
        assertTrue(output.contains("Unknown stop ID 'Z'"));
        assertTrue(output.contains("Exiting Public Transport Route Planner. Goodbye!"));
    }
}
