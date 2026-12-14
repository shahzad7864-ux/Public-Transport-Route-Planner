package com.routeplanner.ui;

import com.routeplanner.Edge;
import com.routeplanner.Stop;
import com.routeplanner.TransportGraph;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.QuadCurve2D;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Custom Swing canvas that draws stops, connections, travel-time badges,
 * directional arrows, and active route/reachability highlights.
 */
public final class GraphPanel extends JPanel {

    private static final int CANVAS_PADDING = 72;
    private static final int NODE_RADIUS = 24;

    private static final Color BACKGROUND_COLOR = new Color(248, 250, 252);
    private static final Color GRID_BORDER_COLOR = new Color(226, 232, 240);
    private static final Color EDGE_COLOR = new Color(100, 116, 139);
    private static final Color DIMMED_EDGE_COLOR = new Color(203, 213, 225);
    private static final Color ONE_WAY_EDGE_COLOR = new Color(14, 116, 144);
    private static final Color BFS_COLOR = new Color(37, 99, 235);
    private static final Color DIJKSTRA_COLOR = new Color(5, 150, 105);
    private static final Color SHARED_ROUTE_COLOR = new Color(124, 58, 237);
    private static final Color DFS_NODE_FILL = new Color(254, 243, 199);
    private static final Color DFS_NODE_BORDER = new Color(217, 119, 6);
    private static final Color ACTIVE_PULSE_COLOR = new Color(245, 158, 11);

    private static final Color BADGE_FILL_COLOR = new Color(255, 255, 255);
    private static final Color BADGE_BORDER_COLOR = new Color(203, 213, 225);
    private static final Color BADGE_TEXT_COLOR = new Color(30, 41, 59);
    private static final Color NODE_FILL_COLOR = new Color(239, 246, 255);
    private static final Color NODE_BORDER_COLOR = new Color(29, 78, 216);
    private static final Color DIMMED_NODE_FILL = new Color(241, 245, 249);
    private static final Color DIMMED_NODE_BORDER = new Color(148, 163, 184);
    private static final Color NODE_ID_COLOR = new Color(30, 58, 138);
    private static final Color NODE_NAME_COLOR = new Color(15, 23, 42);
    private static final Color LEGEND_TEXT_COLOR = new Color(71, 85, 105);

    private static final Font NODE_ID_FONT = new Font("SansSerif", Font.BOLD, 16);
    private static final Font NODE_NAME_FONT = new Font("SansSerif", Font.BOLD, 12);
    private static final Font EDGE_LABEL_FONT = new Font("SansSerif", Font.BOLD, 11);
    private static final Font LEGEND_FONT = new Font("SansSerif", Font.PLAIN, 12);
    private static final Font ROLE_TAG_FONT = new Font("SansSerif", Font.BOLD, 10);

    private TransportGraph graph;
    private GraphHighlight highlight = GraphHighlight.none();

    public GraphPanel(TransportGraph graph) {
        this.graph = Objects.requireNonNull(graph, "graph must not be null");
        setPreferredSize(new Dimension(860, 480));
        setBackground(BACKGROUND_COLOR);
        setOpaque(true);
    }

    public TransportGraph getGraph() {
        return graph;
    }

    public void setGraph(TransportGraph graph) {
        this.graph = Objects.requireNonNull(graph, "graph must not be null");
        this.highlight = GraphHighlight.none();
        repaint();
    }

    public GraphHighlight getHighlight() {
        return highlight;
    }

    public void setHighlight(GraphHighlight highlight) {
        this.highlight = Objects.requireNonNull(highlight, "highlight must not be null");
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            drawCanvasFrame(g2);

            Map<String, Point> positions = StopLayout.computePositions(
                    graph.getStops(), getWidth(), getHeight(), CANVAS_PADDING);

            drawEdges(g2, positions);
            drawStops(g2, positions);
            drawLegend(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawCanvasFrame(Graphics2D g2) {
        g2.setColor(BACKGROUND_COLOR);
        g2.fillRect(0, 0, getWidth(), getHeight());

        g2.setColor(GRID_BORDER_COLOR);
        g2.setStroke(new BasicStroke(1.0f));
        g2.drawRoundRect(12, 12, Math.max(0, getWidth() - 25), Math.max(0, getHeight() - 25), 14, 14);
    }

    private void drawEdges(Graphics2D g2, Map<String, Point> positions) {
        Map<String, Edge> edgeLookup = new HashMap<>();
        for (Edge edge : graph.getAllEdges()) {
            edgeLookup.put(GraphHighlight.edgeKey(edge.getSourceId(), edge.getDestinationId()), edge);
        }

        boolean hasActiveHighlight = highlight.getKind() != GraphHighlight.HighlightKind.NONE;
        Set<String> drawnUndirectedPairs = new HashSet<>();

        // First pass: non-highlighted edges so highlighted routes render cleanly on top
        for (Edge edge : graph.getAllEdges()) {
            String src = edge.getSourceId();
            String dst = edge.getDestinationId();
            Point p1 = positions.get(src);
            Point p2 = positions.get(dst);
            if (p1 == null || p2 == null) {
                continue;
            }

            if (isEdgeHighlighted(src, dst)) {
                continue;
            }

            Edge reverseEdge = edgeLookup.get(GraphHighlight.edgeKey(dst, src));
            if (reverseEdge != null && isEdgeHighlighted(dst, src)) {
                continue;
            }

            boolean symmetricBidirectional = reverseEdge != null
                    && reverseEdge.getTravelMinutes() == edge.getTravelMinutes();

            if (symmetricBidirectional) {
                String canonicalPair = src.compareTo(dst) < 0 ? src + "--" + dst : dst + "--" + src;
                if (!drawnUndirectedPairs.add(canonicalPair)) {
                    continue;
                }
                Color baseColor = hasActiveHighlight ? DIMMED_EDGE_COLOR : EDGE_COLOR;
                drawUndirectedEdge(g2, p1, p2, edge.getTravelMinutes() + " min", baseColor, 2.0f, !hasActiveHighlight);
            } else {
                boolean hasAsymmetricReverse = reverseEdge != null;
                Color baseColor = hasActiveHighlight ? DIMMED_EDGE_COLOR : ONE_WAY_EDGE_COLOR;
                drawDirectedEdge(g2, p1, p2, edge.getTravelMinutes() + " min",
                        hasAsymmetricReverse, baseColor, 2.0f, !hasActiveHighlight);
            }
        }

        // Second pass: highlighted directed edges on top
        for (Edge edge : graph.getAllEdges()) {
            String src = edge.getSourceId();
            String dst = edge.getDestinationId();
            if (!isEdgeHighlighted(src, dst)) {
                continue;
            }
            Point p1 = positions.get(src);
            Point p2 = positions.get(dst);
            if (p1 == null || p2 == null) {
                continue;
            }

            Color routeColor = resolveHighlightedEdgeColor(src, dst);
            boolean curvedOffset = isComparisonBothDirections(src, dst);
            drawDirectedEdge(g2, p1, p2, edge.getTravelMinutes() + " min", curvedOffset, routeColor, 3.8f, true);
        }
    }

    private boolean isEdgeHighlighted(String src, String dst) {
        String key = GraphHighlight.edgeKey(src, dst);
        return highlight.getPrimaryEdgeKeys().contains(key)
                || highlight.getSecondaryEdgeKeys().contains(key);
    }

    private boolean isComparisonBothDirections(String src, String dst) {
        if (highlight.getKind() != GraphHighlight.HighlightKind.COMPARISON) {
            return false;
        }
        String forward = GraphHighlight.edgeKey(src, dst);
        String reverse = GraphHighlight.edgeKey(dst, src);
        boolean forwardActive = highlight.getPrimaryEdgeKeys().contains(forward)
                || highlight.getSecondaryEdgeKeys().contains(forward);
        boolean reverseActive = highlight.getPrimaryEdgeKeys().contains(reverse)
                || highlight.getSecondaryEdgeKeys().contains(reverse);
        return forwardActive && reverseActive;
    }

    private Color resolveHighlightedEdgeColor(String src, String dst) {
        String key = GraphHighlight.edgeKey(src, dst);
        return switch (highlight.getKind()) {
            case BFS_ROUTE -> BFS_COLOR;
            case DIJKSTRA_ROUTE -> DIJKSTRA_COLOR;
            case COMPARISON -> {
                boolean inPrimary = highlight.getPrimaryEdgeKeys().contains(key);
                boolean inSecondary = highlight.getSecondaryEdgeKeys().contains(key);
                if (inPrimary && inSecondary) {
                    yield SHARED_ROUTE_COLOR;
                }
                yield inPrimary ? DIJKSTRA_COLOR : BFS_COLOR;
            }
            default -> EDGE_COLOR;
        };
    }

    private void drawUndirectedEdge(
            Graphics2D g2,
            Point p1,
            Point p2,
            String label,
            Color color,
            float strokeWidth,
            boolean emphasizeBadge) {
        g2.setColor(color);
        g2.setStroke(new BasicStroke(strokeWidth));
        g2.drawLine(p1.x, p1.y, p2.x, p2.y);

        int midX = (p1.x + p2.x) / 2;
        int midY = (p1.y + p2.y) / 2;
        drawWeightBadge(g2, midX, midY, label, emphasizeBadge ? BADGE_TEXT_COLOR : DIMMED_NODE_BORDER);
    }

    private void drawDirectedEdge(
            Graphics2D g2,
            Point p1,
            Point p2,
            String label,
            boolean curvedOffset,
            Color color,
            float strokeWidth,
            boolean emphasizeBadge) {

        double dx = p2.x - p1.x;
        double dy = p2.y - p1.y;
        double dist = Math.hypot(dx, dy);
        if (dist < 1.0) {
            return;
        }

        double ux = dx / dist;
        double uy = dy / dist;
        double nx = -uy;
        double ny = ux;

        g2.setColor(color);
        g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        if (curvedOffset) {
            double curveShift = 24.0;
            double ctrlX = (p1.x + p2.x) / 2.0 + nx * curveShift;
            double ctrlY = (p1.y + p2.y) / 2.0 + ny * curveShift;

            double startDx = ctrlX - p1.x;
            double startDy = ctrlY - p1.y;
            double startLen = Math.hypot(startDx, startDy);
            double sx = p1.x + (startDx / startLen) * NODE_RADIUS;
            double sy = p1.y + (startDy / startLen) * NODE_RADIUS;

            double endDx = p2.x - ctrlX;
            double endDy = p2.y - ctrlY;
            double endLen = Math.hypot(endDx, endDy);
            double ex = p2.x - (endDx / endLen) * NODE_RADIUS;
            double ey = p2.y - (endDy / endLen) * NODE_RADIUS;

            g2.draw(new QuadCurve2D.Double(sx, sy, ctrlX, ctrlY, ex, ey));
            drawArrowHead(g2, ex, ey, endDx / endLen, endDy / endLen);

            int labelX = (int) Math.round(0.25 * sx + 0.5 * ctrlX + 0.25 * ex);
            int labelY = (int) Math.round(0.25 * sy + 0.5 * ctrlY + 0.25 * ey);
            drawWeightBadge(g2, labelX, labelY, label, emphasizeBadge ? BADGE_TEXT_COLOR : DIMMED_NODE_BORDER);
        } else {
            double sx = p1.x + ux * NODE_RADIUS;
            double sy = p1.y + uy * NODE_RADIUS;
            double ex = p2.x - ux * NODE_RADIUS;
            double ey = p2.y - uy * NODE_RADIUS;

            g2.drawLine((int) Math.round(sx), (int) Math.round(sy),
                    (int) Math.round(ex), (int) Math.round(ey));
            drawArrowHead(g2, ex, ey, ux, uy);

            int midX = (p1.x + p2.x) / 2;
            int midY = (p1.y + p2.y) / 2;
            drawWeightBadge(g2, midX, midY, label, emphasizeBadge ? BADGE_TEXT_COLOR : DIMMED_NODE_BORDER);
        }
    }

    private void drawArrowHead(Graphics2D g2, double tipX, double tipY, double ux, double uy) {
        double arrowLength = 11.0;
        double arrowWidth = 6.0;

        double baseX = tipX - ux * arrowLength;
        double baseY = tipY - uy * arrowLength;
        double perpX = -uy * arrowWidth;
        double perpY = ux * arrowWidth;

        Polygon arrow = new Polygon();
        arrow.addPoint((int) Math.round(tipX), (int) Math.round(tipY));
        arrow.addPoint((int) Math.round(baseX + perpX), (int) Math.round(baseY + perpY));
        arrow.addPoint((int) Math.round(baseX - perpX), (int) Math.round(baseY - perpY));
        g2.fill(arrow);
    }

    private void drawWeightBadge(Graphics2D g2, int centerX, int centerY, String text, Color textColor) {
        g2.setFont(EDGE_LABEL_FONT);
        FontMetrics fm = g2.getFontMetrics();
        int textWidth = fm.stringWidth(text);
        int textHeight = fm.getAscent();

        int boxWidth = textWidth + 12;
        int boxHeight = textHeight + 8;
        int x = centerX - boxWidth / 2;
        int y = centerY - boxHeight / 2;

        g2.setColor(BADGE_FILL_COLOR);
        g2.fillRoundRect(x, y, boxWidth, boxHeight, 8, 8);

        g2.setColor(BADGE_BORDER_COLOR);
        g2.setStroke(new BasicStroke(1.0f));
        g2.drawRoundRect(x, y, boxWidth, boxHeight, 8, 8);

        g2.setColor(textColor);
        g2.drawString(text, x + 6, y + boxHeight - 5);
    }

    private void drawStops(Graphics2D g2, Map<String, Point> positions) {
        boolean hasActiveHighlight = highlight.getKind() != GraphHighlight.HighlightKind.NONE;

        for (Stop stop : graph.getStops()) {
            Point center = positions.get(stop.getId());
            if (center == null) {
                continue;
            }

            String id = stop.getId();
            boolean isHighlighted = highlight.getHighlightedStopIds().contains(id);
            boolean isSource = id.equals(highlight.getSourceStopId());
            boolean isDestination = id.equals(highlight.getDestinationStopId());
            boolean isActiveStep = id.equals(highlight.getActiveStopId());

            int x = center.x - NODE_RADIUS;
            int y = center.y - NODE_RADIUS;
            int diameter = NODE_RADIUS * 2;

            if (isActiveStep) {
                g2.setColor(ACTIVE_PULSE_COLOR);
                g2.setStroke(new BasicStroke(3.0f));
                g2.drawOval(x - 5, y - 5, diameter + 10, diameter + 10);
            }

            Color fillColor = NODE_FILL_COLOR;
            Color borderColor = NODE_BORDER_COLOR;
            Color idColor = NODE_ID_COLOR;

            if (hasActiveHighlight) {
                if (!isHighlighted && !isSource && !isDestination) {
                    fillColor = DIMMED_NODE_FILL;
                    borderColor = DIMMED_NODE_BORDER;
                    idColor = DIMMED_NODE_BORDER;
                } else if (highlight.getKind() == GraphHighlight.HighlightKind.DFS_REACHABILITY && isHighlighted) {
                    fillColor = DFS_NODE_FILL;
                    borderColor = DFS_NODE_BORDER;
                    idColor = new Color(146, 64, 14);
                } else if (highlight.getKind() == GraphHighlight.HighlightKind.DIJKSTRA_ROUTE) {
                    fillColor = new Color(209, 250, 229);
                    borderColor = DIJKSTRA_COLOR;
                    idColor = new Color(6, 95, 70);
                } else if (highlight.getKind() == GraphHighlight.HighlightKind.BFS_ROUTE) {
                    fillColor = new Color(219, 234, 254);
                    borderColor = BFS_COLOR;
                    idColor = new Color(30, 64, 175);
                }
            }

            g2.setColor(fillColor);
            g2.fillOval(x, y, diameter, diameter);

            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(isHighlighted || isSource || isDestination ? 3.0f : 2.2f));
            g2.drawOval(x, y, diameter, diameter);

            g2.setFont(NODE_ID_FONT);
            FontMetrics idMetrics = g2.getFontMetrics();
            int idWidth = idMetrics.stringWidth(id);
            int idY = center.y + (idMetrics.getAscent() - idMetrics.getDescent()) / 2;
            g2.setColor(idColor);
            g2.drawString(id, center.x - idWidth / 2, idY);

            if (isSource && isDestination) {
                drawRoleTag(g2, center.x, y - 8, "START / END", new Color(30, 41, 59));
            } else if (isSource) {
                drawRoleTag(g2, center.x, y - 8, "START", new Color(22, 101, 52));
            } else if (isDestination) {
                drawRoleTag(g2, center.x, y - 8, "END", new Color(180, 83, 9));
            }

            g2.setFont(NODE_NAME_FONT);
            FontMetrics nameMetrics = g2.getFontMetrics();
            String name = stop.getName();
            int nameWidth = nameMetrics.stringWidth(name);
            int labelX = center.x - nameWidth / 2;
            int labelY = center.y + NODE_RADIUS + 18;

            g2.setColor(new Color(255, 255, 255, 220));
            g2.fillRoundRect(labelX - 5, labelY - nameMetrics.getAscent(),
                    nameWidth + 10, nameMetrics.getHeight(), 6, 6);

            g2.setColor(hasActiveHighlight && !isHighlighted && !isSource && !isDestination
                    ? DIMMED_NODE_BORDER
                    : NODE_NAME_COLOR);
            g2.drawString(name, labelX, labelY);
        }
    }

    private void drawRoleTag(Graphics2D g2, int centerX, int bottomY, String text, Color bgColor) {
        g2.setFont(ROLE_TAG_FONT);
        FontMetrics fm = g2.getFontMetrics();
        int width = fm.stringWidth(text) + 10;
        int height = fm.getAscent() + 6;
        int x = centerX - width / 2;
        int y = bottomY - height;

        g2.setColor(bgColor);
        g2.fillRoundRect(x, y, width, height, 6, 6);
        g2.setColor(Color.WHITE);
        g2.drawString(text, x + 5, y + height - 4);
    }

    private void drawLegend(Graphics2D g2) {
        g2.setFont(LEGEND_FONT);
        g2.setColor(LEGEND_TEXT_COLOR);
        String summary = switch (highlight.getKind()) {
            case BFS_ROUTE -> "Highlighted (Blue): Fewest-links route (BFS)  |  Waiting time excluded";
            case DIJKSTRA_ROUTE -> "Highlighted (Green): Minimum-time route (Dijkstra)  |  Waiting time excluded";
            case DFS_REACHABILITY -> "Highlighted (Amber): Stops reachable from start (DFS)";
            case COMPARISON -> "Comparison — Blue: BFS (Fewest Links)  |  Green: Dijkstra (Min Time)  |  Purple: Shared";
            case NONE -> String.format(
                    "Stops: %d  |  Directed edges: %d  |  Edge labels show static travel time (waiting excluded)",
                    graph.getStopCount(),
                    graph.getDirectedEdgeCount());
        };
        g2.drawString(summary, 26, getHeight() - 22);
    }
}
