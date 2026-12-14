package com.routeplanner.ui;

import com.routeplanner.RoutePlanner;
import com.routeplanner.SampleNetwork;
import com.routeplanner.TransportGraph;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QueryPresenterTest {

    @Test
    void formatsBfsAndDijkstraAndDfsFromAToE() {
        RoutePlanner planner = new RoutePlanner(SampleNetwork.createDefaultGraph());

        QueryPresenter.FormattedQueryOutcome bfs = QueryPresenter.execute(
                planner, QueryMode.FEWEST_LINKS_BFS, "A", "E");
        assertTrue(bfs.positiveOutcome());
        assertEquals("FOUND: A -> B -> E | 2 links | 16 min", bfs.summaryBanner());
        assertTrue(bfs.detailsText().contains("Links: 2"));
        assertTrue(bfs.detailsText().contains("Intermediate stops: 1"));
        assertTrue(bfs.detailsText().contains("Total travel time: 16 minutes"));
        assertTrue(bfs.detailsText().contains("waiting time is excluded"));

        QueryPresenter.FormattedQueryOutcome dijkstra = QueryPresenter.execute(
                planner, QueryMode.MINIMUM_TIME_DIJKSTRA, "A", "E");
        assertTrue(dijkstra.positiveOutcome());
        assertEquals("FOUND: A -> C -> B -> D -> E | 4 links | 10 min", dijkstra.summaryBanner());
        assertTrue(dijkstra.detailsText().contains("Links: 4"));
        assertTrue(dijkstra.detailsText().contains("Intermediate stops: 3"));
        assertTrue(dijkstra.detailsText().contains("Total travel time: 10 minutes"));

        QueryPresenter.FormattedQueryOutcome dfs = QueryPresenter.execute(
                planner, QueryMode.REACHABILITY_DFS, "A", "E");
        assertTrue(dfs.positiveOutcome());
        assertEquals("Reachable: Yes (5 stops from A)", dfs.summaryBanner());
        assertTrue(dfs.detailsText().contains("A -> B -> D -> E -> C"));
        assertTrue(dfs.detailsText().contains("Is destination reachable? Yes"));
    }

    @Test
    void formatsSameStopAndUnreachableQueries() {
        TransportGraph graph = TransportGraph.builder()
                .addStop("A", "Central Terminal")
                .addStop("B", "Market Square")
                .addStop("F", "Isolated Depot")
                .addBidirectionalConnection("A", "B", 4)
                .build();
        RoutePlanner planner = new RoutePlanner(graph);

        QueryPresenter.FormattedQueryOutcome sameStop = QueryPresenter.execute(
                planner, QueryMode.MINIMUM_TIME_DIJKSTRA, "A", "A");
        assertTrue(sameStop.positiveOutcome());
        assertEquals("FOUND: A | 0 links | 0 min", sameStop.summaryBanner());

        QueryPresenter.FormattedQueryOutcome unreachableRoute = QueryPresenter.execute(
                planner, QueryMode.FEWEST_LINKS_BFS, "A", "F");
        assertFalse(unreachableRoute.positiveOutcome());
        assertTrue(unreachableRoute.summaryBanner().contains("UNREACHABLE"));

        QueryPresenter.FormattedQueryOutcome unreachableDfs = QueryPresenter.execute(
                planner, QueryMode.REACHABILITY_DFS, "A", "F");
        assertFalse(unreachableDfs.positiveOutcome());
        assertTrue(unreachableDfs.detailsText().contains("Is destination reachable? No"));
    }

    @Test
    void controlAndResultPanelsUpdateAndResetCleanly() {
        TransportGraph graph = SampleNetwork.createDefaultGraph();
        ControlPanel controlPanel = new ControlPanel(graph, () -> { }, () -> { });
        ResultPanel resultPanel = new ResultPanel();

        assertEquals("A", controlPanel.getSelectedSource().getId());
        assertEquals("E", controlPanel.getSelectedDestination().getId());
        assertEquals(QueryMode.FEWEST_LINKS_BFS, controlPanel.getSelectedMode());

        RoutePlanner planner = new RoutePlanner(graph);
        QueryPresenter.FormattedQueryOutcome outcome = QueryPresenter.execute(
                planner,
                controlPanel.getSelectedMode(),
                controlPanel.getSelectedSource().getId(),
                controlPanel.getSelectedDestination().getId());
        resultPanel.showOutcome(outcome);
        assertEquals("FOUND: A -> B -> E | 2 links | 16 min", resultPanel.getBannerText());
        assertTrue(resultPanel.getDetailsText().contains("A -> B -> E"));

        controlPanel.resetSelections();
        resultPanel.clearResult();
        assertTrue(resultPanel.getBannerText().startsWith("Ready"));
    }
}
