package com.routeplanner;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AcceptanceTest {

    private static long sumSelectedEdges(RouteResult result) {
        long sum = 0L;
        for (Edge edge : result.getSelectedEdges()) {
            sum += edge.getTravelMinutes();
        }
        return sum;
    }

    @Test
    void t01BfsAtoE() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());
        RouteResult result = planner.findFewestLinksRoute("A", "E");

        assertEquals(RouteStatus.FOUND, result.getStatus());
        assertEquals(List.of("A", "B", "E"), result.getOrderedStops().stream().map(Stop::getId).toList());
        assertEquals(2, result.getLinkCount());
        assertEquals(1, result.getIntermediateStopCount());
        assertEquals(16L, result.getTotalMinutes());
        assertEquals(result.getTotalMinutes(), sumSelectedEdges(result));
    }

    @Test
    void t02DijkstraAtoE() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());
        RouteResult result = planner.findMinimumTimeRoute("A", "E");

        assertEquals(RouteStatus.FOUND, result.getStatus());
        assertEquals(List.of("A", "C", "B", "D", "E"),
                result.getOrderedStops().stream().map(Stop::getId).toList());
        assertEquals(4, result.getLinkCount());
        assertEquals(3, result.getIntermediateStopCount());
        assertEquals(10L, result.getTotalMinutes());
        assertEquals(result.getTotalMinutes(), sumSelectedEdges(result));
    }

    @Test
    void t03DfsFromA() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());
        ReachabilityResult result = planner.findReachableStops("A", "E");

        Set<String> reachableIds = result.getReachableStops().stream()
                .map(Stop::getId)
                .collect(Collectors.toSet());
        assertEquals(Set.of("A", "B", "C", "D", "E"), reachableIds);
        assertTrue(result.isDestinationReachable());
    }

    @Test
    void t04IsolatedStopFIsUnreachable() {
        TransportGraph graph = TransportGraph.builder()
                .addStop("A", "Central Terminal")
                .addStop("B", "Market Square")
                .addStop("C", "City Hospital")
                .addStop("D", "Railway Junction")
                .addStop("E", "University Gate")
                .addStop("F", "Isolated Depot")
                .addBidirectionalConnection("A", "B", 4)
                .addBidirectionalConnection("A", "C", 2)
                .addBidirectionalConnection("B", "C", 1)
                .addBidirectionalConnection("B", "D", 5)
                .addBidirectionalConnection("B", "E", 12)
                .addBidirectionalConnection("C", "D", 8)
                .addBidirectionalConnection("D", "E", 2)
                .build();
        RoutePlanner planner = new RoutePlanner(graph);

        assertEquals(RouteStatus.UNREACHABLE, planner.findFewestLinksRoute("A", "F").getStatus());
        assertEquals(RouteStatus.UNREACHABLE, planner.findMinimumTimeRoute("A", "F").getStatus());

        ReachabilityResult dfs = planner.findReachableStops("A", "F");
        assertFalse(dfs.isDestinationReachable());
        assertFalse(dfs.getReachableStops().stream().map(Stop::getId).collect(Collectors.toSet()).contains("F"));
    }

    @Test
    void t05RouteAtoA() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());

        for (RouteResult result : List.of(
                planner.findFewestLinksRoute("A", "A"),
                planner.findMinimumTimeRoute("A", "A"))) {
            assertEquals(RouteStatus.FOUND, result.getStatus());
            assertEquals(List.of("A"), result.getOrderedStops().stream().map(Stop::getId).toList());
            assertEquals(0, result.getLinkCount());
            assertEquals(0, result.getIntermediateStopCount());
            assertEquals(0L, result.getTotalMinutes());
            assertEquals(0L, sumSelectedEdges(result));
        }
    }

    @Test
    void t06UnknownIdAndNegativeTimeAreRejected() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());
        assertThrows(IllegalArgumentException.class, () -> planner.findFewestLinksRoute("A", "X"));
        assertThrows(IllegalArgumentException.class, () -> planner.findReachableStops("X", "A"));
        assertThrows(IllegalArgumentException.class, () -> planner.findMinimumTimeRoute("A", "X"));

        assertThrows(IllegalArgumentException.class, () ->
                TransportGraph.builder()
                        .addStop("A", "Alpha")
                        .addStop("B", "Beta")
                        .addDirectedConnection("A", "B", -1));
    }

    @Test
    void t07OneWayConnectionBtoAIsUnreachable() {
        TransportGraph graph = TransportGraph.builder()
                .addStop("A", "Alpha")
                .addStop("B", "Beta")
                .addDirectedConnection("A", "B", 5)
                .build();
        RoutePlanner planner = new RoutePlanner(graph);

        assertEquals(RouteStatus.FOUND, planner.findFewestLinksRoute("A", "B").getStatus());
        assertEquals(RouteStatus.UNREACHABLE, planner.findFewestLinksRoute("B", "A").getStatus());
        assertEquals(RouteStatus.UNREACHABLE, planner.findMinimumTimeRoute("B", "A").getStatus());
        assertFalse(planner.findReachableStops("B", "A").isDestinationReachable());
    }

    @Test
    void t08ZeroCostCycleTerminatesWithoutExtraRelaxation() {
        TransportGraph graph = TransportGraph.builder()
                .addStop("A", "Alpha")
                .addStop("B", "Beta")
                .addStop("C", "Gamma")
                .addDirectedConnection("A", "B", 0)
                .addDirectedConnection("B", "C", 0)
                .addDirectedConnection("C", "A", 0)
                .build();
        RoutePlanner planner = new RoutePlanner(graph);

        RouteResult bfs = planner.findFewestLinksRoute("A", "C");
        assertEquals(RouteStatus.FOUND, bfs.getStatus());
        assertEquals(2, bfs.getLinkCount());
        assertEquals(0L, bfs.getTotalMinutes());

        RouteResult dijkstra = planner.findMinimumTimeRoute("A", "C");
        assertEquals(RouteStatus.FOUND, dijkstra.getStatus());
        assertEquals(0L, dijkstra.getTotalMinutes());
        assertEquals(0, dijkstra.getStaleEntriesSkipped());
        assertEquals(0L, sumSelectedEdges(dijkstra));
    }

    @Test
    void t09StaleHeapEntryIsSkipped() {
        TransportGraph graph = TransportGraph.builder()
                .addStop("A", "Alpha")
                .addStop("B", "Beta")
                .addStop("C", "Gamma")
                .addStop("D", "Delta")
                .addDirectedConnection("A", "B", 10)
                .addDirectedConnection("A", "C", 1)
                .addDirectedConnection("C", "B", 1)
                .addDirectedConnection("B", "D", 20)
                .build();
        RoutePlanner planner = new RoutePlanner(graph);

        RouteResult result = planner.findMinimumTimeRoute("A", "D");
        assertEquals(RouteStatus.FOUND, result.getStatus());
        assertEquals(List.of("A", "C", "B", "D"),
                result.getOrderedStops().stream().map(Stop::getId).toList());
        assertEquals(22L, result.getTotalMinutes());
        assertEquals(22L, sumSelectedEdges(result));
        assertTrue(result.getStaleEntriesSkipped() >= 1,
                "Expected obsolete B(10) heap entry to be skipped.");
    }

    @Test
    void t10RepeatedMixedQueriesAreIndependent() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());

        RouteResult firstBfs = planner.findFewestLinksRoute("A", "E");
        ReachabilityResult dfs = planner.findReachableStops("B", "A");
        RouteResult firstDijkstra = planner.findMinimumTimeRoute("A", "E");
        RouteResult secondBfs = planner.findFewestLinksRoute("A", "E");
        RouteResult secondDijkstra = planner.findMinimumTimeRoute("A", "E");

        assertTrue(dfs.isDestinationReachable());
        assertEquals(firstBfs.getOrderedStops(), secondBfs.getOrderedStops());
        assertEquals(firstBfs.getTotalMinutes(), secondBfs.getTotalMinutes());
        assertEquals(firstDijkstra.getOrderedStops(), secondDijkstra.getOrderedStops());
        assertEquals(firstDijkstra.getTotalMinutes(), secondDijkstra.getTotalMinutes());
    }

    @Test
    void dijkstraMatchesExhaustiveSimplePathEnumerationOnSampleGraph() {
        TransportGraph graph = SampleNetwork.createDefaultGraph();
        RoutePlanner planner = new RoutePlanner(graph);

        for (Stop source : graph.getStops()) {
            for (Stop destination : graph.getStops()) {
                RouteResult dijkstra = planner.findMinimumTimeRoute(source.getId(), destination.getId());
                long bruteForceMin = findMinSimplePathCost(
                        graph, source.getId(), destination.getId(), new HashSet<>(Set.of(source.getId())), 0L);
                assertEquals(RouteStatus.FOUND, dijkstra.getStatus());
                assertEquals(bruteForceMin, dijkstra.getTotalMinutes());
                assertEquals(dijkstra.getTotalMinutes(), sumSelectedEdges(dijkstra));
            }
        }
    }

    @Test
    void unitWeightGraphBfsLinkCountEqualsDijkstraTotalMinutes() {
        TransportGraph unitGraph = TransportGraph.builder()
                .addStop("A", "Alpha")
                .addStop("B", "Beta")
                .addStop("C", "Gamma")
                .addStop("D", "Delta")
                .addStop("E", "Epsilon")
                .addBidirectionalConnection("A", "B", 1)
                .addBidirectionalConnection("A", "C", 1)
                .addBidirectionalConnection("B", "D", 1)
                .addBidirectionalConnection("C", "D", 1)
                .addDirectedConnection("D", "E", 1)
                .build();
        RoutePlanner planner = new RoutePlanner(unitGraph);

        for (Stop source : unitGraph.getStops()) {
            for (Stop destination : unitGraph.getStops()) {
                RouteResult bfs = planner.findFewestLinksRoute(source.getId(), destination.getId());
                RouteResult dijkstra = planner.findMinimumTimeRoute(source.getId(), destination.getId());
                assertEquals(bfs.getStatus(), dijkstra.getStatus());
                if (bfs.isFound()) {
                    assertEquals((long) bfs.getLinkCount(), dijkstra.getTotalMinutes());
                }
            }
        }
    }

    private static long findMinSimplePathCost(
            TransportGraph graph,
            String currentId,
            String targetId,
            Set<String> visited,
            long accumulated) {
        if (currentId.equals(targetId)) {
            return accumulated;
        }
        long best = Long.MAX_VALUE;
        for (Edge edge : graph.getOutgoingEdges(currentId)) {
            String nextId = edge.getDestinationId();
            if (!visited.contains(nextId)) {
                visited.add(nextId);
                long candidate = findMinSimplePathCost(
                        graph, nextId, targetId, visited, accumulated + edge.getTravelMinutes());
                if (candidate < best) {
                    best = candidate;
                }
                visited.remove(nextId);
            }
        }
        return best;
    }
}
