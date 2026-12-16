package com.routeplanner.ui;

import com.routeplanner.Edge;
import com.routeplanner.ReachabilityResult;
import com.routeplanner.RouteResult;
import com.routeplanner.Stop;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Immutable visual highlight state rendered by GraphPanel.
 */
public final class GraphHighlight {

    public enum HighlightKind {
        NONE,
        BFS_ROUTE,
        DIJKSTRA_ROUTE,
        DFS_REACHABILITY,
        COMPARISON
    }

    private final HighlightKind kind;
    private final Set<String> primaryEdgeKeys;
    private final Set<String> secondaryEdgeKeys;
    private final Set<String> highlightedStopIds;
    private final String sourceStopId;
    private final String destinationStopId;
    private final String activeStopId;

    static GraphHighlight traversal(QueryMode mode, java.util.List<com.routeplanner.RoutePlanner.Step> steps,
                                    int index, String source, String destination) {
        Set<String> nodes = new LinkedHashSet<>();
        Set<String> edges = new LinkedHashSet<>();
        for (int i = 0; i <= index; i++) {
            var step = steps.get(i);
            if (mode == QueryMode.REACHABILITY_DFS && step.action().equals("Backtrack")) {
                nodes.remove(step.current());
                edges.removeIf(key -> key.endsWith("->" + step.current()));
                continue;
            }
            if (mode != QueryMode.REACHABILITY_DFS || step.action().equals("Visit")) nodes.add(step.current());
            if (step.edge() != null) edges.add(edgeKey(step.edge().getSourceId(), step.edge().getDestinationId()));
        }
        var kind = switch (mode) {
            case FEWEST_LINKS_BFS -> HighlightKind.BFS_ROUTE;
            case REACHABILITY_DFS -> HighlightKind.DFS_REACHABILITY;
            case MINIMUM_TIME_DIJKSTRA -> HighlightKind.DIJKSTRA_ROUTE;
        };
        return new GraphHighlight(kind, edges, Set.of(), nodes, source, destination, steps.get(index).current());
    }

    private GraphHighlight(
            HighlightKind kind,
            Set<String> primaryEdgeKeys,
            Set<String> secondaryEdgeKeys,
            Set<String> highlightedStopIds,
            String sourceStopId,
            String destinationStopId,
            String activeStopId) {
        this.kind = kind;
        this.primaryEdgeKeys = Collections.unmodifiableSet(new LinkedHashSet<>(primaryEdgeKeys));
        this.secondaryEdgeKeys = Collections.unmodifiableSet(new LinkedHashSet<>(secondaryEdgeKeys));
        this.highlightedStopIds = Collections.unmodifiableSet(new LinkedHashSet<>(highlightedStopIds));
        this.sourceStopId = sourceStopId;
        this.destinationStopId = destinationStopId;
        this.activeStopId = activeStopId;
    }

    public static GraphHighlight none() {
        return new GraphHighlight(
                HighlightKind.NONE,
                Set.of(),
                Set.of(),
                Set.of(),
                null,
                null,
                null);
    }

    /**
     * Builds a route highlight up to {@code maxEdgesVisible} steps (for full view or animation).
     */
    public static GraphHighlight forRoute(QueryMode mode, RouteResult result, int maxEdgesVisible) {
        HighlightKind kind = mode == QueryMode.FEWEST_LINKS_BFS
                ? HighlightKind.BFS_ROUTE
                : HighlightKind.DIJKSTRA_ROUTE;

        String srcId = result.getSourceStop().getId();
        String dstId = result.getDestinationStop().getId();

        if (!result.isFound()) {
            return new GraphHighlight(kind, Set.of(), Set.of(), Set.of(srcId), srcId, dstId, null);
        }

        List<Edge> edges = result.getSelectedEdges();
        int limit = Math.max(0, Math.min(maxEdgesVisible, edges.size()));

        Set<String> edgeKeys = new LinkedHashSet<>();
        Set<String> stopIds = new LinkedHashSet<>();
        stopIds.add(srcId);
        String activeId = srcId;

        for (int i = 0; i < limit; i++) {
            Edge edge = edges.get(i);
            edgeKeys.add(edgeKey(edge.getSourceId(), edge.getDestinationId()));
            stopIds.add(edge.getDestinationId());
            activeId = edge.getDestinationId();
        }

        return new GraphHighlight(kind, edgeKeys, Set.of(), stopIds, srcId, dstId, activeId);
    }

    /**
     * Builds a DFS reachability highlight up to {@code maxStopsVisited} steps.
     */
    public static GraphHighlight forReachability(ReachabilityResult result, int maxStopsVisited) {
        String srcId = result.getSourceStop().getId();
        String dstId = result.getDestinationStop().getId();

        List<Stop> order = result.getExplorationOrder();
        int limit = Math.max(0, Math.min(maxStopsVisited, order.size()));

        Set<String> stopIds = new LinkedHashSet<>();
        String activeId = null;
        for (int i = 0; i < limit; i++) {
            String stopId = order.get(i).getId();
            stopIds.add(stopId);
            activeId = stopId;
        }

        return new GraphHighlight(
                HighlightKind.DFS_REACHABILITY,
                Set.of(),
                Set.of(),
                stopIds,
                srcId,
                dstId,
                activeId);
    }

    /**
     * Builds a combined comparison highlight where primary = Dijkstra and secondary = BFS.
     */
    public static GraphHighlight forComparison(RouteResult bfsResult, RouteResult dijkstraResult) {
        Set<String> dijkstraEdges = new LinkedHashSet<>();
        Set<String> bfsEdges = new LinkedHashSet<>();
        Set<String> stops = new LinkedHashSet<>();

        String srcId = bfsResult.getSourceStop().getId();
        String dstId = bfsResult.getDestinationStop().getId();
        stops.add(srcId);

        if (dijkstraResult.isFound()) {
            for (Edge edge : dijkstraResult.getSelectedEdges()) {
                dijkstraEdges.add(edgeKey(edge.getSourceId(), edge.getDestinationId()));
                stops.add(edge.getSourceId());
                stops.add(edge.getDestinationId());
            }
        }
        if (bfsResult.isFound()) {
            for (Edge edge : bfsResult.getSelectedEdges()) {
                bfsEdges.add(edgeKey(edge.getSourceId(), edge.getDestinationId()));
                stops.add(edge.getSourceId());
                stops.add(edge.getDestinationId());
            }
        }

        return new GraphHighlight(
                HighlightKind.COMPARISON,
                dijkstraEdges,
                bfsEdges,
                stops,
                srcId,
                dstId,
                null);
    }

    public static String edgeKey(String sourceId, String destinationId) {
        return sourceId + "->" + destinationId;
    }

    public HighlightKind getKind() {
        return kind;
    }

    public Set<String> getPrimaryEdgeKeys() {
        return primaryEdgeKeys;
    }

    public Set<String> getSecondaryEdgeKeys() {
        return secondaryEdgeKeys;
    }

    public Set<String> getHighlightedStopIds() {
        return highlightedStopIds;
    }

    public String getSourceStopId() {
        return sourceStopId;
    }

    public String getDestinationStopId() {
        return destinationStopId;
    }

    public String getActiveStopId() {
        return activeStopId;
    }
}
