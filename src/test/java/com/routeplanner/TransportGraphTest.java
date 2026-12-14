package com.routeplanner;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransportGraphTest {

    @Test
    void sampleNetworkHasFiveStopsAndFourteenDirectedEdges() {
        TransportGraph graph = SampleNetwork.createDefaultGraph();

        assertEquals(5, graph.getStopCount());
        assertEquals(14, graph.getDirectedEdgeCount());
        assertEquals("Central Terminal", graph.getStop("A").getName());
        assertEquals("University Gate", graph.getStop("E").getName());
    }

    @Test
    void outgoingNeighborsOfBAreSortedAscending() {
        TransportGraph graph = SampleNetwork.createDefaultGraph();
        List<Edge> bEdges = graph.getOutgoingEdges("B");

        assertEquals(4, bEdges.size());
        assertEquals("A", bEdges.get(0).getDestinationId());
        assertEquals(4L, bEdges.get(0).getTravelMinutes());

        assertEquals("C", bEdges.get(1).getDestinationId());
        assertEquals(1L, bEdges.get(1).getTravelMinutes());

        assertEquals("D", bEdges.get(2).getDestinationId());
        assertEquals(5L, bEdges.get(2).getTravelMinutes());

        assertEquals("E", bEdges.get(3).getDestinationId());
        assertEquals(12L, bEdges.get(3).getTravelMinutes());
    }

    @Test
    void graphCollectionsAreUnmodifiable() {
        TransportGraph graph = SampleNetwork.createDefaultGraph();
        List<Edge> outgoing = graph.getOutgoingEdges("A");

        assertThrows(UnsupportedOperationException.class, () -> outgoing.clear());
        assertThrows(UnsupportedOperationException.class, () -> graph.getStops().clear());
    }

    @Test
    void supportsOneWayConnectionAndZeroMinuteEdge() {
        TransportGraph graph = TransportGraph.builder()
                .addStop("A", "Alpha")
                .addStop("B", "Beta")
                .addDirectedConnection("A", "B", 0)
                .build();

        assertEquals(2, graph.getStopCount());
        assertEquals(1, graph.getDirectedEdgeCount());
        assertEquals(1, graph.getOutgoingEdges("A").size());
        assertEquals(0L, graph.getOutgoingEdges("A").get(0).getTravelMinutes());
        assertEquals(0, graph.getOutgoingEdges("B").size());
    }

    @Test
    void rejectsInvalidRecordsAndPreventsPartialGraphBuild() {
        // Blank stop ID
        IllegalArgumentException blankStop = assertThrows(IllegalArgumentException.class, () ->
                TransportGraph.builder().addStop("  ", "Blank").build());
        assertTrue(blankStop.getMessage().contains("Stop ID"));

        // Duplicate stop ID
        TransportGraph.Builder dupStopBuilder = TransportGraph.builder()
                .addStop("A", "First");
        IllegalArgumentException dupStop = assertThrows(IllegalArgumentException.class, () ->
                dupStopBuilder.addStop("A", "Second"));
        assertTrue(dupStop.getMessage().contains("A"));
        assertThrows(IllegalStateException.class, dupStopBuilder::build);

        // Unknown endpoint
        TransportGraph.Builder unknownEndpointBuilder = TransportGraph.builder()
                .addStop("A", "Alpha");
        IllegalArgumentException unknownEndpoint = assertThrows(IllegalArgumentException.class, () ->
                unknownEndpointBuilder.addDirectedConnection("A", "Z", 5));
        assertTrue(unknownEndpoint.getMessage().contains("Z"));
        assertThrows(IllegalStateException.class, unknownEndpointBuilder::build);

        // Self-link
        IllegalArgumentException selfLink = assertThrows(IllegalArgumentException.class, () ->
                TransportGraph.builder()
                        .addStop("A", "Alpha")
                        .addDirectedConnection("A", "A", 3));
        assertTrue(selfLink.getMessage().contains("A -> A"));

        // Duplicate directed connection
        IllegalArgumentException dupEdge = assertThrows(IllegalArgumentException.class, () ->
                TransportGraph.builder()
                        .addStop("A", "Alpha")
                        .addStop("B", "Beta")
                        .addDirectedConnection("A", "B", 3)
                        .addDirectedConnection("A", "B", 4));
        assertTrue(dupEdge.getMessage().contains("A -> B"));

        // Negative weight
        IllegalArgumentException negWeight = assertThrows(IllegalArgumentException.class, () ->
                TransportGraph.builder()
                        .addStop("A", "Alpha")
                        .addStop("B", "Beta")
                        .addDirectedConnection("A", "B", -2));
        assertTrue(negWeight.getMessage().contains("-2"));

        // Malformed record in SampleNetwork.loadFromLines
        IllegalArgumentException malformed = assertThrows(IllegalArgumentException.class, () ->
                SampleNetwork.loadFromLines(
                        List.of("A,Alpha", "B,Beta"),
                        List.of("A,B,not-a-number,ONE_WAY")));
        assertTrue(malformed.getMessage().contains("not-a-number"));
    }
}
