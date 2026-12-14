package com.routeplanner;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoutePlannerTest {

    @Test
    void bfsFindsFewestLinksFromAToE() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());
        RouteResult result = planner.findFewestLinksRoute("A", "E");

        assertTrue(result.isFound());
        assertEquals(List.of("A", "B", "E"),
                result.getOrderedStops().stream().map(Stop::getId).toList());
        assertEquals(2, result.getLinkCount());
        assertEquals(1, result.getIntermediateStopCount());
        assertEquals(16L, result.getTotalMinutes());
    }

    @Test
    void dijkstraFindsMinimumTimeFromAToE() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());
        RouteResult result = planner.findMinimumTimeRoute("A", "E");

        assertTrue(result.isFound());
        assertEquals(List.of("A", "C", "B", "D", "E"),
                result.getOrderedStops().stream().map(Stop::getId).toList());
        assertEquals(4, result.getLinkCount());
        assertEquals(3, result.getIntermediateStopCount());
        assertEquals(10L, result.getTotalMinutes());
    }

    @Test
    void dfsExploresAllStopsInExpectedOrderFromA() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());
        ReachabilityResult result = planner.findReachableStops("A", "E");

        assertTrue(result.isDestinationReachable());
        assertEquals(List.of("A", "B", "D", "E", "C"),
                result.getExplorationOrder().stream().map(Stop::getId).toList());
        assertEquals(5, result.getReachableStops().size());
    }

    @Test
    void sameSourceAndDestinationBehavior() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());

        RouteResult bfsSame = planner.findFewestLinksRoute("A", "A");
        assertTrue(bfsSame.isFound());
        assertEquals(List.of("A"), bfsSame.getOrderedStops().stream().map(Stop::getId).toList());
        assertEquals(0, bfsSame.getLinkCount());
        assertEquals(0, bfsSame.getIntermediateStopCount());
        assertEquals(0L, bfsSame.getTotalMinutes());

        RouteResult dijkstraSame = planner.findMinimumTimeRoute("A", "A");
        assertTrue(dijkstraSame.isFound());
        assertEquals(List.of("A"), dijkstraSame.getOrderedStops().stream().map(Stop::getId).toList());
        assertEquals(0, dijkstraSame.getLinkCount());
        assertEquals(0, dijkstraSame.getIntermediateStopCount());
        assertEquals(0L, dijkstraSame.getTotalMinutes());

        ReachabilityResult dfsSame = planner.findReachableStops("A", "A");
        assertTrue(dfsSame.isDestinationReachable());
        assertEquals(5, dfsSame.getReachableStops().size());
    }

    @Test
    void disconnectedStopsReturnUnreachableAndUnknownStopThrows() {
        TransportGraph graph = TransportGraph.builder()
                .addStop("A", "Alpha")
                .addStop("B", "Beta")
                .addStop("F", "Isolated")
                .addBidirectionalConnection("A", "B", 3)
                .build();
        RoutePlanner planner = new RoutePlanner(graph);

        RouteResult bfsUnreachable = planner.findFewestLinksRoute("A", "F");
        assertEquals(RouteStatus.UNREACHABLE, bfsUnreachable.getStatus());
        assertTrue(bfsUnreachable.getOrderedStops().isEmpty());

        RouteResult dijkstraUnreachable = planner.findMinimumTimeRoute("A", "F");
        assertEquals(RouteStatus.UNREACHABLE, dijkstraUnreachable.getStatus());
        assertTrue(dijkstraUnreachable.getOrderedStops().isEmpty());

        ReachabilityResult dfsUnreachable = planner.findReachableStops("A", "F");
        assertFalse(dfsUnreachable.isDestinationReachable());

        assertThrows(IllegalArgumentException.class, () -> planner.findFewestLinksRoute("A", "Z"));
        assertThrows(IllegalArgumentException.class, () -> planner.findMinimumTimeRoute(" ", "A"));
    }

    @Test
    void dijkstraThrowsClearErrorOnLongOverflow() {
        TransportGraph graph = TransportGraph.builder()
                .addStop("A", "Alpha")
                .addStop("B", "Beta")
                .addStop("C", "Gamma")
                .addDirectedConnection("A", "B", Long.MAX_VALUE)
                .addDirectedConnection("B", "C", 1L)
                .build();
        RoutePlanner planner = new RoutePlanner(graph);

        ArithmeticException ex = assertThrows(ArithmeticException.class,
                () -> planner.findMinimumTimeRoute("A", "C"));
        assertTrue(ex.getMessage().contains("overflow"));
    }
}
