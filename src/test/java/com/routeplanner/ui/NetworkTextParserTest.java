package com.routeplanner.ui;

import com.routeplanner.RoutePlanner;
import com.routeplanner.RouteStatus;
import com.routeplanner.SampleNetwork;
import com.routeplanner.TransportGraph;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkTextParserTest {

    @Test
    void parsesDefaultAndPresetNetworks() {
        TransportGraph defaultGraph = NetworkTextParser.parse(
                NetworkTextParser.defaultStopsText(),
                NetworkTextParser.defaultConnectionsText());
        assertEquals(5, defaultGraph.getStopCount());
        assertEquals(14, defaultGraph.getDirectedEdgeCount());

        TransportGraph isolatedGraph = NetworkTextParser.parse(
                NetworkTextParser.isolatedStopPresetStopsText(),
                NetworkTextParser.defaultConnectionsText());
        assertEquals(6, isolatedGraph.getStopCount());
        RoutePlanner isolatedPlanner = new RoutePlanner(isolatedGraph);
        assertEquals(RouteStatus.UNREACHABLE, isolatedPlanner.findMinimumTimeRoute("A", "F").getStatus());
        assertFalse(isolatedPlanner.findReachableStops("A", "F").isDestinationReachable());

        TransportGraph oneWayGraph = NetworkTextParser.parse(
                NetworkTextParser.oneWayPresetStopsText(),
                NetworkTextParser.oneWayPresetConnectionsText());
        assertEquals(1, oneWayGraph.getDirectedEdgeCount());
        RoutePlanner oneWayPlanner = new RoutePlanner(oneWayGraph);
        assertEquals(RouteStatus.FOUND, oneWayPlanner.findFewestLinksRoute("A", "B").getStatus());
        assertEquals(RouteStatus.UNREACHABLE, oneWayPlanner.findFewestLinksRoute("B", "A").getStatus());
    }

    @Test
    void roundTripsSampleGraphTextCleanly() {
        TransportGraph original = SampleNetwork.createDefaultGraph();
        String stopsText = NetworkTextParser.formatStops(original);
        String connectionsText = NetworkTextParser.formatConnections(original);

        TransportGraph reparsed = NetworkTextParser.parse(stopsText, connectionsText);
        assertEquals(original.getStopCount(), reparsed.getStopCount());
        assertEquals(original.getDirectedEdgeCount(), reparsed.getDirectedEdgeCount());
    }

    @Test
    void rejectsEmptyOrInvalidNetworkTextWithClearMessage() {
        assertThrows(IllegalArgumentException.class, () ->
                NetworkTextParser.parse("   ", NetworkTextParser.defaultConnectionsText()));

        IllegalArgumentException negative = assertThrows(IllegalArgumentException.class, () ->
                NetworkTextParser.parse("A,Alpha\nB,Beta", "A,B,-5,ONE_WAY"));
        assertTrue(negative.getMessage().contains("-5"));
    }
}
