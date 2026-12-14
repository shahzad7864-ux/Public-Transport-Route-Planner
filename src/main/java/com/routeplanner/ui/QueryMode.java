package com.routeplanner.ui;

/**
 * Supported routing and reachability query modes in the GUI.
 */
public enum QueryMode {

    FEWEST_LINKS_BFS("Fewest Links — BFS"),
    REACHABILITY_DFS("Reachable Stops — DFS"),
    MINIMUM_TIME_DIJKSTRA("Minimum Travel Time — Dijkstra");

    private final String displayName;

    QueryMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
