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
public final class ControlPanel extends Ocean.Glass {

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
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(22,22,22,22));
        sourceCombo = new StationCombo<>();
        destinationCombo = new StationCombo<>();
        modeCombo = new StationCombo<>(QueryMode.values());
        JPanel queryRow = new JPanel(new java.awt.GridBagLayout());
        queryRow.setOpaque(false);
        var swap = Ocean.button("\u21c4", false);
        var swapIcon = new TransitIcon("Swap",Ocean.CYAN,22);
        swap.setIcon(swapIcon);
        swap.setText("");
        swap.setPreferredSize(new java.awt.Dimension(46,46));
        javax.swing.Timer rotate = new javax.swing.Timer(16,null);
        long[] start = {0};
        rotate.addActionListener(e -> {
            double t = Math.min(1,(System.nanoTime()-start[0])/220000000.0);
            swapIcon.angle = Math.PI * t;
            swap.repaint();
            if (t == 1) rotate.stop();
        });
        swap.setToolTipText("Swap origin and destination");
        swap.getAccessibleContext().setAccessibleName("Swap origin and destination");
        swap.addActionListener(e -> {
            if (Ocean.motion(swap)) { start[0] = System.nanoTime(); rotate.restart(); }
            Object origin = sourceCombo.getSelectedItem();
            sourceCombo.setSelectedItem(destinationCombo.getSelectedItem());
            destinationCombo.setSelectedItem(origin);
        });
        runButton = action("Run Query", onRun, true);
        runButton.setPreferredSize(new java.awt.Dimension(168,62));
        var constraints = new java.awt.GridBagConstraints();
        constraints.gridy = 0;
        constraints.anchor = java.awt.GridBagConstraints.SOUTH;
        constraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
        constraints.insets = new java.awt.Insets(0,0,0,12);
        for (var component : new java.awt.Component[]{field("From", sourceCombo, 275), swap,
                field("To", destinationCombo, 275), field("Mode", modeCombo, 310), runButton}) {
            constraints.weightx = component instanceof JPanel ? 1 : 0;
            queryRow.add(component, constraints);
        }
        JPanel actions = new JPanel(new java.awt.GridLayout(1,5,8,0));
        actions.setOpaque(false);
        compareButton = action("Compare BFS vs Dijkstra", onCompare, false);
        animateButton = action("Animate Steps", onAnimate, false);
        resetButton = action("Reset", onReset, false);
        loadNetworkButton = action("Load Custom Network", onLoadNetwork, false);
        restoreSampleButton = action("Restore Default Sample", onRestoreSample, false);
        for (var button : new JButton[]{compareButton, animateButton, resetButton, loadNetworkButton, restoreSampleButton})
            actions.add(button);
        addComponentListener(new java.awt.event.ComponentAdapter() {
            private boolean compact;
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                boolean next = getWidth() < 960;
                if (next == compact) return;
                compact = next;
                var grid = (java.awt.GridBagLayout) queryRow.getLayout();
                int i = 0;
                for (var item : queryRow.getComponents()) {
                    var c = grid.getConstraints(item);
                    c.gridx = next && i >= 3 ? (i == 3 ? 0 : 2) : i;
                    c.gridy = next && i >= 3 ? 1 : 0;
                    c.gridwidth = next && i == 3 ? 2 : 1;
                    grid.setConstraints(item,c);
                    i++;
                }
                actions.setLayout(new java.awt.GridLayout(next ? 2 : 1,0,8,4));
                revalidate();
            }
        });
        add(queryRow, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);

        setStops(graph.getStops());
    }

    public ControlPanel(TransportGraph graph, Runnable onRun, Runnable onReset) {
        this(graph, onRun, () -> { }, () -> { }, onReset, () -> { }, () -> { });
    }

    private static JButton action(String text, Runnable callback, boolean primary) {
        JButton button = Ocean.button(text, primary);
        button.setIcon(new TransitIcon(text,Ocean.TEXT,17));
        button.addActionListener(e -> callback.run());
        return button;
    }

    private static JPanel field(String title, JComboBox<?> combo, int width) {
        JPanel panel = new JPanel(new BorderLayout(0,5));
        panel.setOpaque(false);
        JLabel label = Ocean.label(title,17,true);
        label.setIcon(new TransitIcon(title,title.equals("From") ? Ocean.BLUE : Ocean.GREEN,17));
        label.setLabelFor(combo);
        combo.putClientProperty("field",title);
        combo.setFont(new Font("Segoe UI", Font.PLAIN,18));
        combo.setPreferredSize(new java.awt.Dimension(width,60));
        combo.setMinimumSize(new java.awt.Dimension(100,60));
        combo.setBackground(Ocean.SURFACE);
        combo.setForeground(Ocean.TEXT);
        panel.add(label,BorderLayout.NORTH);
        panel.add(combo);
        return panel;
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

    void onEndpointChange(Runnable action) {
        sourceCombo.addActionListener(e -> action.run());
        destinationCombo.addActionListener(e -> action.run());
        action.run();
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
