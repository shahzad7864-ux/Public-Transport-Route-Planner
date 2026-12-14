package com.routeplanner.ui;

import com.routeplanner.Stop;
import com.routeplanner.TransportGraph;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Collection;

/**
 * Top control bar allowing stop selection, algorithm mode choice, comparison,
 * step-by-step animation, network loading, and reset.
 */
public final class ControlPanel extends JPanel {

    private final JComboBox<Stop> sourceCombo;
    private final JComboBox<Stop> destinationCombo;
    private final JComboBox<QueryMode> modeCombo;
    private final JButton runButton;
    private final JButton compareButton;
    private final JButton animateButton;
    private final JButton resetButton;
    private final JButton loadNetworkButton;
    private final JButton restoreSampleButton;

    public ControlPanel(
            TransportGraph graph,
            Runnable onRun,
            Runnable onCompare,
            Runnable onAnimate,
            Runnable onReset,
            Runnable onLoadNetwork,
            Runnable onRestoreSample) {
        setLayout(new BorderLayout());
        setBackground(new Color(241, 245, 249));
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(203, 213, 225)));

        Font labelFont = new Font("SansSerif", Font.BOLD, 12);

        JPanel queryRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        queryRow.setOpaque(false);

        JLabel sourceLabel = new JLabel("From:");
        sourceLabel.setFont(labelFont);
        sourceCombo = new JComboBox<>();

        JLabel destinationLabel = new JLabel("To:");
        destinationLabel.setFont(labelFont);
        destinationCombo = new JComboBox<>();

        JLabel modeLabel = new JLabel("Mode:");
        modeLabel.setFont(labelFont);
        modeCombo = new JComboBox<>(QueryMode.values());

        runButton = new JButton("Run Query");
        runButton.setFont(labelFont);
        runButton.addActionListener(e -> onRun.run());

        compareButton = new JButton("Compare BFS vs Dijkstra");
        compareButton.addActionListener(e -> onCompare.run());

        animateButton = new JButton("Animate Steps");
        animateButton.addActionListener(e -> onAnimate.run());

        resetButton = new JButton("Reset");
        resetButton.addActionListener(e -> onReset.run());

        queryRow.add(sourceLabel);
        queryRow.add(sourceCombo);
        queryRow.add(destinationLabel);
        queryRow.add(destinationCombo);
        queryRow.add(modeLabel);
        queryRow.add(modeCombo);
        queryRow.add(runButton);
        queryRow.add(compareButton);
        queryRow.add(animateButton);
        queryRow.add(resetButton);

        JPanel networkRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        networkRow.setOpaque(false);
        networkRow.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)));

        JLabel networkLabel = new JLabel("Dataset:");
        networkLabel.setFont(labelFont);
        loadNetworkButton = new JButton("Load Custom Network...");
        loadNetworkButton.addActionListener(e -> onLoadNetwork.run());

        restoreSampleButton = new JButton("Restore Default Sample");
        restoreSampleButton.addActionListener(e -> onRestoreSample.run());

        networkRow.add(networkLabel);
        networkRow.add(loadNetworkButton);
        networkRow.add(restoreSampleButton);

        add(queryRow, BorderLayout.NORTH);
        add(networkRow, BorderLayout.SOUTH);

        setStops(graph.getStops());
    }

    public ControlPanel(TransportGraph graph, Runnable onRun, Runnable onReset) {
        this(graph, onRun, () -> { }, () -> { }, onReset, () -> { }, () -> { });
    }

    public void setStops(Collection<Stop> stops) {
        sourceCombo.removeAllItems();
        destinationCombo.removeAllItems();

        Stop defaultSource = null;
        Stop defaultDestination = null;

        for (Stop stop : stops) {
            sourceCombo.addItem(stop);
            destinationCombo.addItem(stop);
            if ("A".equals(stop.getId())) {
                defaultSource = stop;
            }
            if ("E".equals(stop.getId())) {
                defaultDestination = stop;
            }
        }

        if (defaultSource != null) {
            sourceCombo.setSelectedItem(defaultSource);
        }
        if (defaultDestination != null) {
            destinationCombo.setSelectedItem(defaultDestination);
        } else if (destinationCombo.getItemCount() > 1) {
            destinationCombo.setSelectedIndex(destinationCombo.getItemCount() - 1);
        }

        boolean hasStops = sourceCombo.getItemCount() > 0;
        runButton.setEnabled(hasStops);
        compareButton.setEnabled(hasStops);
        animateButton.setEnabled(hasStops);
    }

    public Stop getSelectedSource() {
        return (Stop) sourceCombo.getSelectedItem();
    }

    public Stop getSelectedDestination() {
        return (Stop) destinationCombo.getSelectedItem();
    }

    public QueryMode getSelectedMode() {
        return (QueryMode) modeCombo.getSelectedItem();
    }

    public void resetSelections() {
        if (sourceCombo.getItemCount() > 0) {
            sourceCombo.setSelectedIndex(0);
        }
        if (destinationCombo.getItemCount() > 0) {
            destinationCombo.setSelectedIndex(destinationCombo.getItemCount() - 1);
        }
        modeCombo.setSelectedIndex(0);
    }
}
