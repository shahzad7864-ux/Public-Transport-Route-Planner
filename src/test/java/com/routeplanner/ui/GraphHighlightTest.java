package com.routeplanner.ui;

import com.routeplanner.ReachabilityResult;
import com.routeplanner.RoutePlanner;
import com.routeplanner.RouteResult;
import com.routeplanner.SampleNetwork;
import com.routeplanner.TransportGraph;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphHighlightTest {

    @Test
    void compareBfsAndDijkstraExplainsSixMinuteTradeoff() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());
        QueryPresenter.FormattedQueryOutcome outcome = QueryPresenter.compareBfsAndDijkstra(planner, "A", "E");

        assertTrue(outcome.positiveOutcome());
        assertEquals("Compare: BFS 2 links/16 min vs Dijkstra 4 links/10 min", outcome.summaryBanner());
        assertTrue(outcome.detailsText().contains("A -> B -> E"));
        assertTrue(outcome.detailsText().contains("A -> C -> B -> D -> E"));
        assertTrue(outcome.detailsText().contains("saves 6 minutes"));
    }

    @Test
    void stepByStepHighlightsBuildIncrementallyForRouteAndDfs() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());

        RouteResult dijkstra = planner.findMinimumTimeRoute("A", "E");
        GraphHighlight step2 = GraphHighlight.forRoute(QueryMode.MINIMUM_TIME_DIJKSTRA, dijkstra, 2);
        assertEquals(GraphHighlight.HighlightKind.DIJKSTRA_ROUTE, step2.getKind());
        assertEquals(Set.of("A->C", "C->B"), step2.getPrimaryEdgeKeys());
        assertEquals("B", step2.getActiveStopId());

        ReachabilityResult dfs = planner.findReachableStops("A", "E");
        GraphHighlight dfsStep3 = GraphHighlight.forReachability(dfs, 3);
        assertEquals(GraphHighlight.HighlightKind.DFS_REACHABILITY, dfsStep3.getKind());
        assertEquals(Set.of("A", "B", "D"), dfsStep3.getHighlightedStopIds());
        assertEquals("D", dfsStep3.getActiveStopId());
    }

    @Test
    void graphPanelRendersAllHighlightModesWithoutError() {
        TransportGraph graph = SampleNetwork.createDefaultGraph();
        RoutePlanner planner = new RoutePlanner(graph);
        GraphPanel panel = new GraphPanel(graph);
        panel.setSize(860, 480);

        RouteResult bfs = planner.findFewestLinksRoute("A", "E");
        RouteResult dijkstra = planner.findMinimumTimeRoute("A", "E");
        ReachabilityResult dfs = planner.findReachableStops("A", "E");

        for (GraphHighlight highlight : new GraphHighlight[]{
                GraphHighlight.forRoute(QueryMode.FEWEST_LINKS_BFS, bfs, bfs.getSelectedEdges().size()),
                GraphHighlight.forRoute(QueryMode.MINIMUM_TIME_DIJKSTRA, dijkstra, dijkstra.getSelectedEdges().size()),
                GraphHighlight.forReachability(dfs, dfs.getExplorationOrder().size()),
                GraphHighlight.forComparison(bfs, dijkstra)
        }) {
            panel.setHighlight(highlight);
            BufferedImage image = new BufferedImage(860, 480, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = image.createGraphics();
            try {
                panel.paint(g2);
            } finally {
                g2.dispose();
            }
        }
    }
}
