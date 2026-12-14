package com.routeplanner.ui;

import com.routeplanner.RoutePlanner;
import com.routeplanner.SampleNetwork;
import com.routeplanner.Stop;
import com.routeplanner.TransportGraph;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

/**
 * Desktop Swing entry point for the Public Transport Route Planner (UI Phase 4).
 */
public final class GuiMain {

    private static final int ANIMATION_DELAY_MS = 550;

    private GuiMain() {
        // Entry point class
    }

    public static void main(String[] args) {
        setSystemLookAndFeel();
        SwingUtilities.invokeLater(() -> {
            TransportGraph graph = SampleNetwork.createDefaultGraph();
            JFrame frame = createFrame(graph);
            frame.setVisible(true);
        });
    }

    /**
     * Builds the main application frame with visual route highlighting,
     * BFS vs Dijkstra comparison, step-by-step animation, and custom network loading.
     *
     * @param initialGraph initial transport network to display and query
     * @return configured JFrame ready to show
     */
    public static JFrame createFrame(TransportGraph initialGraph) {
        JFrame frame = new JFrame("Public Transport Route Planner");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout(0, 0));

        final TransportGraph[] currentGraph = {initialGraph};
        final RoutePlanner[] currentPlanner = {new RoutePlanner(initialGraph)};

        GraphPanel graphPanel = new GraphPanel(initialGraph);
        ResultPanel resultPanel = new ResultPanel();
        JLabel statusLabel = new JLabel(buildStatusText(initialGraph, "Ready."));
        final Timer[] activeTimer = new Timer[1];

        Runnable stopAnimation = () -> {
            if (activeTimer[0] != null && activeTimer[0].isRunning()) {
                activeTimer[0].stop();
            }
            activeTimer[0] = null;
        };

        final ControlPanel[] controlHolder = new ControlPanel[1];

        java.util.function.BiConsumer<TransportGraph, String> applyNewGraph = (nextGraph, note) -> {
            stopAnimation.run();
            currentGraph[0] = nextGraph;
            currentPlanner[0] = new RoutePlanner(nextGraph);
            graphPanel.setGraph(nextGraph);
            controlHolder[0].setStops(nextGraph.getStops());
            resultPanel.clearResult();
            statusLabel.setText(buildStatusText(nextGraph, note));
        };

        ControlPanel controlPanel = new ControlPanel(
                initialGraph,
                () -> {
                    stopAnimation.run();
                    Stop source = controlHolder[0].getSelectedSource();
                    Stop destination = controlHolder[0].getSelectedDestination();
                    QueryMode mode = controlHolder[0].getSelectedMode();
                    if (source == null || destination == null || mode == null) {
                        return;
                    }
                    try {
                        QueryPresenter.FormattedQueryOutcome outcome = QueryPresenter.execute(
                                currentPlanner[0], mode, source.getId(), destination.getId());
                        resultPanel.showOutcome(outcome);
                        applyFullHighlight(graphPanel, mode, outcome);
                        statusLabel.setText(buildStatusText(currentGraph[0], outcome.summaryBanner()));
                    } catch (RuntimeException ex) {
                        showError(frame, ex.getMessage());
                    }
                },
                () -> {
                    stopAnimation.run();
                    Stop source = controlHolder[0].getSelectedSource();
                    Stop destination = controlHolder[0].getSelectedDestination();
                    if (source == null || destination == null) {
                        return;
                    }
                    try {
                        QueryPresenter.FormattedQueryOutcome outcome = QueryPresenter.compareBfsAndDijkstra(
                                currentPlanner[0], source.getId(), destination.getId());
                        resultPanel.showOutcome(outcome);
                        graphPanel.setHighlight(GraphHighlight.forComparison(
                                outcome.routeResult(),
                                outcome.secondaryRouteResult()));
                        statusLabel.setText(buildStatusText(currentGraph[0], outcome.summaryBanner()));
                    } catch (RuntimeException ex) {
                        showError(frame, ex.getMessage());
                    }
                },
                () -> {
                    stopAnimation.run();
                    Stop source = controlHolder[0].getSelectedSource();
                    Stop destination = controlHolder[0].getSelectedDestination();
                    QueryMode mode = controlHolder[0].getSelectedMode();
                    if (source == null || destination == null || mode == null) {
                        return;
                    }
                    try {
                        QueryPresenter.FormattedQueryOutcome outcome = QueryPresenter.execute(
                                currentPlanner[0], mode, source.getId(), destination.getId());
                        resultPanel.showOutcome(outcome);
                        activeTimer[0] = startStepAnimation(
                                currentGraph[0], graphPanel, statusLabel, mode, outcome);
                    } catch (RuntimeException ex) {
                        showError(frame, ex.getMessage());
                    }
                },
                () -> {
                    stopAnimation.run();
                    controlHolder[0].resetSelections();
                    resultPanel.clearResult();
                    graphPanel.setHighlight(GraphHighlight.none());
                    statusLabel.setText(buildStatusText(currentGraph[0], "Reset to default selections."));
                },
                () -> {
                    TransportGraph edited = NetworkEditorDialog.showDialog(frame, currentGraph[0]);
                    if (edited != null) {
                        applyNewGraph.accept(edited, "Loaded custom network.");
                    }
                },
                () -> applyNewGraph.accept(
                        SampleNetwork.createDefaultGraph(),
                        "Restored default A–E sample network."));
        controlHolder[0] = controlPanel;

        JPanel topContainer = new JPanel(new BorderLayout());
        topContainer.add(createHeaderPanel(), BorderLayout.NORTH);
        topContainer.add(controlPanel, BorderLayout.SOUTH);

        frame.add(topContainer, BorderLayout.NORTH);
        frame.add(graphPanel, BorderLayout.CENTER);
        frame.add(resultPanel, BorderLayout.EAST);
        frame.add(createStatusBar(statusLabel), BorderLayout.SOUTH);

        frame.pack();
        frame.setMinimumSize(frame.getPreferredSize());
        frame.setLocationRelativeTo(null);
        return frame;
    }

    private static void applyFullHighlight(
            GraphPanel graphPanel,
            QueryMode mode,
            QueryPresenter.FormattedQueryOutcome outcome) {
        if (mode == QueryMode.REACHABILITY_DFS && outcome.reachabilityResult() != null) {
            graphPanel.setHighlight(GraphHighlight.forReachability(
                    outcome.reachabilityResult(),
                    outcome.reachabilityResult().getExplorationOrder().size()));
        } else if (outcome.routeResult() != null) {
            graphPanel.setHighlight(GraphHighlight.forRoute(
                    mode,
                    outcome.routeResult(),
                    outcome.routeResult().getSelectedEdges().size()));
        }
    }

    private static Timer startStepAnimation(
            TransportGraph graph,
            GraphPanel graphPanel,
            JLabel statusLabel,
            QueryMode mode,
            QueryPresenter.FormattedQueryOutcome outcome) {

        int totalSteps = (mode == QueryMode.REACHABILITY_DFS && outcome.reachabilityResult() != null)
                ? outcome.reachabilityResult().getExplorationOrder().size()
                : (outcome.routeResult() != null ? outcome.routeResult().getSelectedEdges().size() : 0);

        final int[] step = {mode == QueryMode.REACHABILITY_DFS ? 1 : 0};
        updateAnimationFrame(graph, graphPanel, statusLabel, mode, outcome, step[0], totalSteps);

        if (step[0] >= totalSteps) {
            return null;
        }

        Timer timer = new Timer(ANIMATION_DELAY_MS, null);
        timer.addActionListener(e -> {
            step[0]++;
            updateAnimationFrame(graph, graphPanel, statusLabel, mode, outcome, step[0], totalSteps);
            if (step[0] >= totalSteps) {
                timer.stop();
                statusLabel.setText(buildStatusText(graph, outcome.summaryBanner()));
            }
        });
        timer.start();
        return timer;
    }

    private static void updateAnimationFrame(
            TransportGraph graph,
            GraphPanel graphPanel,
            JLabel statusLabel,
            QueryMode mode,
            QueryPresenter.FormattedQueryOutcome outcome,
            int step,
            int totalSteps) {
        if (mode == QueryMode.REACHABILITY_DFS && outcome.reachabilityResult() != null) {
            graphPanel.setHighlight(GraphHighlight.forReachability(outcome.reachabilityResult(), step));
        } else if (outcome.routeResult() != null) {
            graphPanel.setHighlight(GraphHighlight.forRoute(mode, outcome.routeResult(), step));
        }
        statusLabel.setText(buildStatusText(graph, "Animating step " + step + " of " + totalSteps + "..."));
    }

    private static void showError(JFrame frame, String message) {
        JOptionPane.showMessageDialog(frame, message, "Query Error", JOptionPane.ERROR_MESSAGE);
    }

    private static String buildStatusText(TransportGraph graph, String stateNote) {
        return "Network: " + graph.getStopCount() + " stops, "
                + graph.getDirectedEdgeCount() + " directed edges (waiting time excluded)  |  "
                + stateNote;
    }

    private static JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(4, 4));
        header.setBackground(new Color(15, 23, 42));
        header.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));

        JLabel title = new JLabel("Public Transport Route Planner");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));

        JLabel subtitle = new JLabel("Project 89 • Java & Data Structures");
        subtitle.setForeground(new Color(148, 163, 184));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));

        header.add(title, BorderLayout.WEST);
        header.add(subtitle, BorderLayout.EAST);
        return header;
    }

    private static JPanel createStatusBar(JLabel statusLabel) {
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(new Color(241, 245, 249));
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(203, 213, 225)),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)));

        statusLabel.setForeground(new Color(51, 65, 85));
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        statusBar.add(statusLabel, BorderLayout.WEST);
        return statusBar;
    }

    private static void setSystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default Swing look and feel
        }
    }
}
