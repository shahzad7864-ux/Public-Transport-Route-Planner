package com.routeplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Displays the formatted route or reachability output alongside the graph canvas.
 */
public final class ResultPanel extends JPanel {

    private static final Color NEUTRAL_BANNER_BG = new Color(226, 232, 240);
    private static final Color NEUTRAL_BANNER_FG = new Color(30, 41, 59);
    private static final Color POSITIVE_BANNER_BG = new Color(220, 252, 231);
    private static final Color POSITIVE_BANNER_FG = new Color(22, 101, 52);
    private static final Color NEGATIVE_BANNER_BG = new Color(254, 226, 226);
    private static final Color NEGATIVE_BANNER_FG = new Color(153, 27, 27);

    private static final String INITIAL_MESSAGE = """
            Select a starting stop, destination stop, and algorithm mode above, then click "Run Query".

            Main demonstration (A to E):
            • BFS finds fewest links: A -> B -> E (2 links, 16 minutes)
            • Dijkstra finds fastest route: A -> C -> B -> D -> E (4 links, 10 minutes)
            • DFS checks reachability from A to E
            """;

    private final JLabel bannerLabel;
    private final JTextArea detailsArea;

    public ResultPanel() {
        setLayout(new BorderLayout(0, 10));
        setPreferredSize(new Dimension(360, 480));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(203, 213, 225)),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));

        JPanel topPanel = new JPanel(new BorderLayout(0, 8));
        topPanel.setOpaque(false);

        JLabel heading = new JLabel("Query Result");
        heading.setFont(new Font("SansSerif", Font.BOLD, 15));
        heading.setForeground(new Color(15, 23, 42));

        bannerLabel = new JLabel("Ready — choose a query and click Run Query");
        bannerLabel.setOpaque(true);
        bannerLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        bannerLabel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        topPanel.add(heading, BorderLayout.NORTH);
        topPanel.add(bannerLabel, BorderLayout.SOUTH);

        detailsArea = new JTextArea();
        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        detailsArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        detailsArea.setBackground(new Color(248, 250, 252));
        detailsArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JScrollPane scrollPane = new JScrollPane(detailsArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(203, 213, 225)));

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        clearResult();
    }

    public void showOutcome(QueryPresenter.FormattedQueryOutcome outcome) {
        bannerLabel.setText(outcome.summaryBanner());
        if (outcome.positiveOutcome()) {
            bannerLabel.setBackground(POSITIVE_BANNER_BG);
            bannerLabel.setForeground(POSITIVE_BANNER_FG);
        } else {
            bannerLabel.setBackground(NEGATIVE_BANNER_BG);
            bannerLabel.setForeground(NEGATIVE_BANNER_FG);
        }
        detailsArea.setText(outcome.detailsText());
        detailsArea.setCaretPosition(0);
    }

    public void clearResult() {
        bannerLabel.setText("Ready — choose a query and click Run Query");
        bannerLabel.setBackground(NEUTRAL_BANNER_BG);
        bannerLabel.setForeground(NEUTRAL_BANNER_FG);
        detailsArea.setText(INITIAL_MESSAGE);
        detailsArea.setCaretPosition(0);
    }

    public String getBannerText() {
        return bannerLabel.getText();
    }

    public String getDetailsText() {
        return detailsArea.getText();
    }
}
