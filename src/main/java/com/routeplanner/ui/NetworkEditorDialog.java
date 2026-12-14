package com.routeplanner.ui;

import com.routeplanner.TransportGraph;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Modal dialog for editing or loading preset transport networks into the GUI.
 */
public final class NetworkEditorDialog extends JDialog {

    private final JTextArea stopsArea;
    private final JTextArea connectionsArea;
    private TransportGraph loadedGraph;

    private NetworkEditorDialog(JFrame owner, TransportGraph currentGraph) {
        super(owner, "Load Custom Network", true);
        setLayout(new BorderLayout(10, 10));

        JPanel presetBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        presetBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 0, 8));
        presetBar.add(new JLabel("Presets:"));

        JButton defaultPresetBtn = new JButton("Default Sample (A–E)");
        JButton isolatedPresetBtn = new JButton("Add Isolated Stop F");
        JButton oneWayPresetBtn = new JButton("One-Way A -> B");

        stopsArea = new JTextArea(NetworkTextParser.formatStops(currentGraph), 8, 30);
        connectionsArea = new JTextArea(NetworkTextParser.formatConnections(currentGraph), 10, 34);
        Font mono = new Font("Monospaced", Font.PLAIN, 12);
        stopsArea.setFont(mono);
        connectionsArea.setFont(mono);

        defaultPresetBtn.addActionListener(e -> {
            stopsArea.setText(NetworkTextParser.defaultStopsText());
            connectionsArea.setText(NetworkTextParser.defaultConnectionsText());
        });
        isolatedPresetBtn.addActionListener(e -> {
            stopsArea.setText(NetworkTextParser.isolatedStopPresetStopsText());
            connectionsArea.setText(NetworkTextParser.defaultConnectionsText());
        });
        oneWayPresetBtn.addActionListener(e -> {
            stopsArea.setText(NetworkTextParser.oneWayPresetStopsText());
            connectionsArea.setText(NetworkTextParser.oneWayPresetConnectionsText());
        });

        presetBar.add(defaultPresetBtn);
        presetBar.add(isolatedPresetBtn);
        presetBar.add(oneWayPresetBtn);

        JPanel editorsPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        editorsPanel.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        editorsPanel.add(wrapEditor("Stops (ID,Name)", stopsArea));
        editorsPanel.add(wrapEditor("Connections (Src,Dst,Minutes,ONE_WAY|BIDIRECTIONAL)", connectionsArea));

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        JButton loadButton = new JButton("Load Network");
        loadButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        loadButton.addActionListener(e -> {
            try {
                loadedGraph = NetworkTextParser.parse(stopsArea.getText(), connectionsArea.getText());
                dispose();
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(
                        this,
                        ex.getMessage(),
                        "Invalid Network Record",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        buttonBar.add(cancelButton);
        buttonBar.add(loadButton);

        add(presetBar, BorderLayout.NORTH);
        add(editorsPanel, BorderLayout.CENTER);
        add(buttonBar, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(owner);
    }

    private static JPanel wrapEditor(String title, JTextArea area) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        JLabel label = new JLabel(title);
        label.setFont(new Font("SansSerif", Font.BOLD, 12));
        panel.add(label, BorderLayout.NORTH);
        panel.add(new JScrollPane(area), BorderLayout.CENTER);
        return panel;
    }

    /**
     * Opens the dialog and returns a newly validated TransportGraph, or null if cancelled.
     */
    public static TransportGraph showDialog(JFrame owner, TransportGraph currentGraph) {
        NetworkEditorDialog dialog = new NetworkEditorDialog(owner, currentGraph);
        dialog.setVisible(true);
        return dialog.loadedGraph;
    }
}
