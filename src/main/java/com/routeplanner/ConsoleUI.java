package com.routeplanner;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.Objects;
import java.util.Scanner;
import java.util.stream.Collectors;

/**
 * Interactive console interface for querying the public transport network.
 */
public final class ConsoleUI {

    private final TransportGraph graph;
    private final RoutePlanner planner;
    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleUI(TransportGraph graph, RoutePlanner planner, InputStream in, PrintStream out) {
        this.graph = Objects.requireNonNull(graph, "graph");
        this.planner = Objects.requireNonNull(planner, "planner");
        this.scanner = new Scanner(Objects.requireNonNull(in, "in"));
        this.out = Objects.requireNonNull(out, "out");
    }

    /**
     * Runs the menu loop until the user selects Exit (5) or input ends.
     */
    public void run() {
        out.println("============================================================");
        out.println("Public Transport Route Planner (Java Console Application)");
        out.println("============================================================");

        boolean running = true;
        while (running) {
            printMenu();
            out.print("Enter your choice (1-5): ");
            if (!scanner.hasNextLine()) {
                break;
            }
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> listStops();
                case "2" -> handleRouteQuery(true);
                case "3" -> handleReachabilityQuery();
                case "4" -> handleRouteQuery(false);
                case "5" -> {
                    out.println("Exiting Public Transport Route Planner. Goodbye!");
                    running = false;
                }
                default -> out.println(
                        "Invalid menu choice '" + choice
                                + "'. Please enter a number from 1 to 5.");
            }
            if (running) {
                out.println();
            }
        }
    }

    private void printMenu() {
        out.println("Menu:");
        out.println("1. List stops");
        out.println("2. Find route with fewest links — BFS");
        out.println("3. Check reachable stops — DFS");
        out.println("4. Find minimum-time route — Dijkstra");
        out.println("5. Exit");
    }

    private void listStops() {
        out.println("Available stops:");
        for (Stop stop : graph.getStops()) {
            out.println("  " + stop.getId() + " - " + stop.getName());
        }
    }

    private void handleRouteQuery(boolean fewestLinks) {
        String sourceId = promptValidStopId("Enter starting stop ID: ");
        if (sourceId == null) {
            return;
        }
        String destinationId = promptValidStopId("Enter destination stop ID: ");
        if (destinationId == null) {
            return;
        }

        RouteResult result = fewestLinks
                ? planner.findFewestLinksRoute(sourceId, destinationId)
                : planner.findMinimumTimeRoute(sourceId, destinationId);

        String objective = fewestLinks
                ? "Fewest links (BFS)"
                : "Minimum travel time (Dijkstra)";

        out.println("--- Route Result ---");
        out.println("Objective: " + objective);
        if (!result.isFound()) {
            out.println("Status: UNREACHABLE — no route exists from "
                    + result.getSourceStop() + " to " + result.getDestinationStop() + ".");
            return;
        }

        String pathText = result.getOrderedStops().stream()
                .map(Stop::getId)
                .collect(Collectors.joining(" -> "));
        String namedPathText = result.getOrderedStops().stream()
                .map(Stop::toString)
                .collect(Collectors.joining(" -> "));

        out.println("Path: " + pathText + " (" + namedPathText + ")");
        out.println("Links: " + result.getLinkCount());
        out.println("Intermediate stops: " + result.getIntermediateStopCount());
        out.println("Total travel time: " + result.getTotalMinutes()
                + " minutes (static travel time; waiting time is excluded)");
    }

    private void handleReachabilityQuery() {
        String sourceId = promptValidStopId("Enter starting stop ID: ");
        if (sourceId == null) {
            return;
        }
        String destinationId = promptValidStopId("Enter destination stop ID to check: ");
        if (destinationId == null) {
            return;
        }

        ReachabilityResult result = planner.findReachableStops(sourceId, destinationId);

        String reachableText = result.getReachableStops().stream()
                .map(Stop::toString)
                .collect(Collectors.joining(", "));
        String explorationText = result.getExplorationOrder().stream()
                .map(Stop::getId)
                .collect(Collectors.joining(" -> "));

        out.println("--- Reachability Result ---");
        out.println("Objective: Reachability check (DFS)");
        out.println("Reachable stops from " + result.getSourceStop() + ": " + reachableText);
        out.println("Exploration order (DFS): " + explorationText);
        out.println("Is " + result.getDestinationStop() + " reachable? "
                + (result.isDestinationReachable() ? "Yes" : "No"));
    }

    private String promptValidStopId(String prompt) {
        String validIds = graph.getStops().stream()
                .map(Stop::getId)
                .collect(Collectors.joining(", "));

        while (true) {
            out.print(prompt);
            if (!scanner.hasNextLine()) {
                return null;
            }
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                out.println("Stop ID cannot be blank. Please enter one of: " + validIds + ".");
                continue;
            }
            if (!graph.hasStop(input)) {
                out.println("Unknown stop ID '" + input + "'. Please enter one of: " + validIds + ".");
                continue;
            }
            return input;
        }
    }
}
