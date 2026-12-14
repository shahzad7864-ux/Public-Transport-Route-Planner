package com.routeplanner.ui;

import com.routeplanner.SampleNetwork;
import com.routeplanner.Stop;
import com.routeplanner.TransportGraph;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphPanelTest {

    @Test
    void sampleStopPositionsStayInsideCanvasAndDoNotOverlap() {
        TransportGraph graph = SampleNetwork.createDefaultGraph();
        Map<String, Point> positions = StopLayout.computePositions(graph.getStops(), 860, 480, 72);

        assertEquals(5, positions.size());
        Set<Point> uniquePoints = new HashSet<>(positions.values());
        assertEquals(5, uniquePoints.size());

        for (Stop stop : graph.getStops()) {
            Point p = positions.get(stop.getId());
            assertTrue(p.x >= 72 && p.x <= 860 - 72, "X out of bounds for " + stop.getId());
            assertTrue(p.y >= 72 && p.y <= 480 - 72, "Y out of bounds for " + stop.getId());
        }
    }

    @Test
    void customStopIdsUseCircularFallbackLayout() {
        TransportGraph customGraph = TransportGraph.builder()
                .addStop("S1", "North Gate")
                .addStop("S2", "East Hub")
                .addStop("S3", "South Park")
                .addDirectedConnection("S1", "S2", 5)
                .addDirectedConnection("S2", "S3", 7)
                .build();

        Map<String, Point> positions = StopLayout.computePositions(customGraph.getStops(), 800, 500, 60);
        assertEquals(3, positions.size());
        assertEquals(3, new HashSet<>(positions.values()).size());
    }

    @Test
    void graphPanelRendersSampleAndOneWayGraphsWithoutError() {
        TransportGraph sampleGraph = SampleNetwork.createDefaultGraph();
        GraphPanel panel = new GraphPanel(sampleGraph);
        panel.setSize(860, 480);

        BufferedImage image = new BufferedImage(860, 480, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try {
            panel.paint(g2);
        } finally {
            g2.dispose();
        }

        // Switch to an asymmetric one-way/bidirectional graph and repaint
        TransportGraph mixedGraph = TransportGraph.builder()
                .addStop("A", "Alpha")
                .addStop("B", "Beta")
                .addDirectedConnection("A", "B", 3)
                .addDirectedConnection("B", "A", 9)
                .build();
        panel.setGraph(mixedGraph);

        Graphics2D g2Mixed = image.createGraphics();
        try {
            panel.paint(g2Mixed);
        } finally {
            g2Mixed.dispose();
        }

        assertEquals(2, panel.getGraph().getStopCount());
    }
}
