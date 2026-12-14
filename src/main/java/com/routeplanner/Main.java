package com.routeplanner;

/**
 * Application entry point for the Public Transport Route Planner.
 */
public final class Main {

    private Main() {
        // Entry point class
    }

    public static void main(String[] args) {
        TransportGraph graph = SampleNetwork.createDefaultGraph();
        RoutePlanner planner = new RoutePlanner(graph);
        ConsoleUI ui = new ConsoleUI(graph, planner, System.in, System.out);
        ui.run();
    }
}
