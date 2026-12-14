package com.routeplanner;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable result of a BFS or Dijkstra route query.
 */
public final class RouteResult {

    private final RouteStatus status;
    private final Stop sourceStop;
    private final Stop destinationStop;
    private final List<Stop> orderedStops;
    private final List<Edge> selectedEdges;
    private final int linkCount;
    private final int intermediateStopCount;
    private final long totalMinutes;
    private final int staleEntriesSkipped;

    private RouteResult(
            RouteStatus status,
            Stop sourceStop,
            Stop destinationStop,
            List<Stop> orderedStops,
            List<Edge> selectedEdges,
            long totalMinutes,
            int staleEntriesSkipped) {
        this.status = Objects.requireNonNull(status, "status");
        this.sourceStop = Objects.requireNonNull(sourceStop, "sourceStop");
        this.destinationStop = Objects.requireNonNull(destinationStop, "destinationStop");
        this.orderedStops = Collections.unmodifiableList(List.copyOf(orderedStops));
        this.selectedEdges = Collections.unmodifiableList(List.copyOf(selectedEdges));
        this.linkCount = this.selectedEdges.size();
        this.intermediateStopCount = Math.max(0, this.orderedStops.size() - 2);
        this.totalMinutes = totalMinutes;
        this.staleEntriesSkipped = staleEntriesSkipped;
    }

    public static RouteResult found(
            Stop sourceStop,
            Stop destinationStop,
            List<Stop> orderedStops,
            List<Edge> selectedEdges,
            long totalMinutes,
            int staleEntriesSkipped) {
        return new RouteResult(
                RouteStatus.FOUND,
                sourceStop,
                destinationStop,
                orderedStops,
                selectedEdges,
                totalMinutes,
                staleEntriesSkipped);
    }

    public static RouteResult unreachable(Stop sourceStop, Stop destinationStop, int staleEntriesSkipped) {
        return new RouteResult(
                RouteStatus.UNREACHABLE,
                sourceStop,
                destinationStop,
                List.of(),
                List.of(),
                0L,
                staleEntriesSkipped);
    }

    public RouteStatus getStatus() {
        return status;
    }

    public boolean isFound() {
        return status == RouteStatus.FOUND;
    }

    public Stop getSourceStop() {
        return sourceStop;
    }

    public Stop getDestinationStop() {
        return destinationStop;
    }

    public List<Stop> getOrderedStops() {
        return orderedStops;
    }

    public List<Edge> getSelectedEdges() {
        return selectedEdges;
    }

    public int getLinkCount() {
        return linkCount;
    }

    public int getIntermediateStopCount() {
        return intermediateStopCount;
    }

    public long getTotalMinutes() {
        return totalMinutes;
    }

    public int getStaleEntriesSkipped() {
        return staleEntriesSkipped;
    }
}
