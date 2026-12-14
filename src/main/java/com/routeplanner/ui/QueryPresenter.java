package com.routeplanner.ui;

import com.routeplanner.Edge;
import com.routeplanner.ReachabilityResult;
import com.routeplanner.RoutePlanner;
import com.routeplanner.RouteResult;
import com.routeplanner.Stop;

import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Executes UI queries against RoutePlanner and formats human-readable
 * summaries and detailed explanations for ResultPanel.
 */
public final class QueryPresenter {

    private QueryPresenter() {
        // Utility class
    }

    /**
     * Runs the selected query mode and returns a formatted UI result snapshot.
     */
    public static FormattedQueryOutcome execute(
            RoutePlanner planner,
            QueryMode mode,
            String sourceId,
            String destinationId) {

        Objects.requireNonNull(planner, "planner must not be null");
        Objects.requireNonNull(mode, "mode must not be null");

        return switch (mode) {
            case FEWEST_LINKS_BFS -> formatRouteResult(
                    "Fewest links (BFS)",
                    planner.findFewestLinksRoute(sourceId, destinationId));
            case MINIMUM_TIME_DIJKSTRA -> formatRouteResult(
                    "Minimum travel time (Dijkstra)",
                    planner.findMinimumTimeRoute(sourceId, destinationId));
            case REACHABILITY_DFS -> formatReachabilityResult(
                    planner.findReachableStops(sourceId, destinationId));
        };
    }

    /**
     * Runs both BFS and Dijkstra for the same endpoints and explains the tradeoff.
     */
    public static FormattedQueryOutcome compareBfsAndDijkstra(
            RoutePlanner planner,
            String sourceId,
            String destinationId) {

        Objects.requireNonNull(planner, "planner must not be null");
        RouteResult bfs = planner.findFewestLinksRoute(sourceId, destinationId);
        RouteResult dijkstra = planner.findMinimumTimeRoute(sourceId, destinationId);

        if (!bfs.isFound() || !dijkstra.isFound()) {
            String summary = "UNREACHABLE (" + bfs.getSourceStop().getId()
                    + " -> " + bfs.getDestinationStop().getId() + ")";
            String details = """
                    Objective: Compare BFS vs Dijkstra
                    From: %s
                    To: %s
                    Status: UNREACHABLE

                    No directed route connects %s to %s.
                    """.formatted(
                    bfs.getSourceStop(),
                    bfs.getDestinationStop(),
                    bfs.getSourceStop(),
                    bfs.getDestinationStop());
            return new FormattedQueryOutcome(summary, false, details, bfs, dijkstra, null);
        }

        String bfsPath = formatShortPath(bfs);
        String dijkstraPath = formatShortPath(dijkstra);
        long minutesSaved = bfs.getTotalMinutes() - dijkstra.getTotalMinutes();
        int extraLinks = dijkstra.getLinkCount() - bfs.getLinkCount();

        String comparisonNote;
        if (minutesSaved > 0) {
            comparisonNote = String.format(
                    "Dijkstra saves %d %s (%d min vs %d min) by using %d more %s (%d vs %d).",
                    minutesSaved,
                    minutesSaved == 1 ? "minute" : "minutes",
                    dijkstra.getTotalMinutes(),
                    bfs.getTotalMinutes(),
                    extraLinks,
                    extraLinks == 1 ? "link" : "links",
                    dijkstra.getLinkCount(),
                    bfs.getLinkCount());
        } else {
            comparisonNote = String.format(
                    "Both algorithms achieve the same minimum travel time (%d min).",
                    dijkstra.getTotalMinutes());
        }

        String summary = String.format(
                "Compare: BFS %d links/%d min vs Dijkstra %d links/%d min",
                bfs.getLinkCount(),
                bfs.getTotalMinutes(),
                dijkstra.getLinkCount(),
                dijkstra.getTotalMinutes());

        String details = """
                Objective: Compare BFS vs Dijkstra
                From: %s
                To: %s

                1) Fewest Links (BFS):
                   Path: %s
                   Links: %d  |  Intermediate stops: %d
                   Total travel time: %d minutes

                2) Minimum Travel Time (Dijkstra):
                   Path: %s
                   Links: %d  |  Intermediate stops: %d
                   Total travel time: %d minutes

                Why both are correct:
                %s
                Note: Static travel time; waiting time is excluded.
                """.formatted(
                bfs.getSourceStop(),
                bfs.getDestinationStop(),
                bfsPath,
                bfs.getLinkCount(),
                bfs.getIntermediateStopCount(),
                bfs.getTotalMinutes(),
                dijkstraPath,
                dijkstra.getLinkCount(),
                dijkstra.getIntermediateStopCount(),
                dijkstra.getTotalMinutes(),
                comparisonNote);

        return new FormattedQueryOutcome(summary, true, details, bfs, dijkstra, null);
    }

    private static String formatShortPath(RouteResult result) {
        return result.getOrderedStops().stream()
                .map(Stop::getId)
                .collect(Collectors.joining(" -> "));
    }

    private static FormattedQueryOutcome formatRouteResult(String objective, RouteResult result) {
        if (!result.isFound()) {
            String summary = "UNREACHABLE (" + result.getSourceStop().getId()
                    + " -> " + result.getDestinationStop().getId() + ")";
            String details = """
                    Objective: %s
                    From: %s
                    To: %s
                    Status: UNREACHABLE

                    No directed route connects %s to %s.
                    """.formatted(
                    objective,
                    result.getSourceStop(),
                    result.getDestinationStop(),
                    result.getSourceStop(),
                    result.getDestinationStop());
            return new FormattedQueryOutcome(summary, false, details, result, null, null);
        }

        String shortPath = formatShortPath(result);
        String namedPath = result.getOrderedStops().stream()
                .map(Stop::toString)
                .collect(Collectors.joining("\n  -> "));

        StringBuilder edgeBreakdown = new StringBuilder();
        if (result.getSelectedEdges().isEmpty()) {
            edgeBreakdown.append("  (No links traversed — starting stop equals destination)");
        } else {
            for (Edge edge : result.getSelectedEdges()) {
                edgeBreakdown.append("  • ")
                        .append(edge.getSourceId())
                        .append(" -> ")
                        .append(edge.getDestinationId())
                        .append(" : ")
                        .append(edge.getTravelMinutes())
                        .append(" min\n");
            }
        }

        String summary = String.format(
                "FOUND: %s | %d %s | %d min",
                shortPath,
                result.getLinkCount(),
                result.getLinkCount() == 1 ? "link" : "links",
                result.getTotalMinutes());

        String details = """
                Objective: %s
                Status: FOUND
                Path: %s

                Stops along route:
                  %s

                Links: %d
                Intermediate stops: %d
                Total travel time: %d minutes
                Note: Static travel time; waiting time is excluded.

                Segment breakdown:
                %s""".formatted(
                objective,
                shortPath,
                namedPath,
                result.getLinkCount(),
                result.getIntermediateStopCount(),
                result.getTotalMinutes(),
                edgeBreakdown.toString().stripTrailing());

        return new FormattedQueryOutcome(summary, true, details, result, null, null);
    }

    private static FormattedQueryOutcome formatReachabilityResult(ReachabilityResult result) {
        String reachableList = result.getReachableStops().stream()
                .map(stop -> "  • " + stop)
                .collect(Collectors.joining("\n"));
        String explorationOrder = result.getExplorationOrder().stream()
                .map(Stop::getId)
                .collect(Collectors.joining(" -> "));

        boolean reachable = result.isDestinationReachable();
        String summary = String.format(
                "Reachable: %s (%d %s from %s)",
                reachable ? "Yes" : "No",
                result.getReachableStops().size(),
                result.getReachableStops().size() == 1 ? "stop" : "stops",
                result.getSourceStop().getId());

        String details = """
                Objective: Reachability check (DFS)
                From: %s
                Destination checked: %s
                Is destination reachable? %s

                Reachable stops (%d):
                %s

                Exploration order (DFS):
                  %s

                Note: DFS checks reachability, not shortest route or travel time.
                """.formatted(
                result.getSourceStop(),
                result.getDestinationStop(),
                reachable ? "Yes" : "No",
                result.getReachableStops().size(),
                reachableList,
                explorationOrder);

        return new FormattedQueryOutcome(summary, reachable, details, null, null, result);
    }

    /**
     * Formatted presentation model returned by QueryPresenter.
     */
    public record FormattedQueryOutcome(
            String summaryBanner,
            boolean positiveOutcome,
            String detailsText,
            RouteResult routeResult,
            RouteResult secondaryRouteResult,
            ReachabilityResult reachabilityResult) {
    }
}
