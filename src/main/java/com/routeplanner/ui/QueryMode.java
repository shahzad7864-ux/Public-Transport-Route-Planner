package com.routeplanner.ui;

/**
 * Supported routing and reachability query modes in the GUI.
 */
public enum QueryMode {

    FEWEST_LINKS_BFS("BFS — Fewest Links"),
    REACHABILITY_DFS("DFS — Reachability"),
    MINIMUM_TIME_DIJKSTRA("Dijkstra — Fastest Route");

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
