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
public final class GraphPanel extends JPanel implements javax.swing.Scrollable {

    private static final int CANVAS_PADDING = 72;
    private static final int NODE_RADIUS = 33;

    private static final Color BACKGROUND_COLOR = new Color(7,20,38);
    private static final Color GRID_BORDER_COLOR = new Color(30,64,87);
    private static final Color EDGE_COLOR = new Color(100, 116, 139);
    private static final Color DIMMED_EDGE_COLOR = new Color(57,81,104);
    private static final Color ONE_WAY_EDGE_COLOR = new Color(14, 116, 144);
    private static final Color BFS_COLOR = new Color(37, 99, 235);
    private static final Color DIJKSTRA_COLOR = new Color(5, 150, 105);
    private static final Color SHARED_ROUTE_COLOR = new Color(124, 58, 237);
    private static final Color DFS_NODE_FILL = new Color(47,43,88);
    private static final Color DFS_NODE_BORDER = new Color(129,140,248);
    private static final Color ACTIVE_PULSE_COLOR = new Color(245, 158, 11);

    private static final Color BADGE_FILL_COLOR = new Color(18,43,66);
    private static final Color BADGE_BORDER_COLOR = new Color(57,81,104);
    private static final Color BADGE_TEXT_COLOR = new Color(225,237,247);
    private static final Color NODE_FILL_COLOR = new Color(26,58,87);
    private static final Color NODE_BORDER_COLOR = new Color(56,148,187);
    private static final Color DIMMED_NODE_FILL = new Color(18,35,54);
    private static final Color DIMMED_NODE_BORDER = new Color(148, 163, 184);
    private static final Color NODE_ID_COLOR = new Color(248,250,252);
    private static final Color NODE_NAME_COLOR = new Color(236,244,250);
    private static final Color LEGEND_TEXT_COLOR = new Color(151,178,198);

    private static final Font NODE_ID_FONT = new Font("Segoe UI", Font.BOLD, 23);
    private static final Font NODE_NAME_FONT = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font EDGE_LABEL_FONT = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font LEGEND_FONT = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font ROLE_TAG_FONT = new Font("Segoe UI", Font.BOLD, 10);

    private final java.util.List<java.awt.Rectangle> occupied = new java.util.ArrayList<>();
    private boolean finalRoute;
    void finalRoute(boolean value) {
        finalRoute=value;
        pending=Set.of();
        exploringEdge=null;
        repaint();
    }
    private TransportGraph graph;
    private GraphHighlight highlight = GraphHighlight.none();

    private double zoom = 1;
    private boolean motion = true;
    private boolean alternate;
    private Map<String,Long> distances = Map.of();
    private Set<String> pending = Set.of();
    private String exploringEdge;
    private long stepStarted;
    private java.util.Set<String> settled = Set.of();
    void showStep(java.util.List<com.routeplanner.RoutePlanner.Step> steps,int index) {
        var step = steps.get(index);
        pending = new HashSet<>(step.pending());
        exploringEdge = step.edge()==null ? null : GraphHighlight.edgeKey(step.edge().getSourceId(),step.edge().getDestinationId());
        stepStarted = System.nanoTime();
        Set<String> ids = new HashSet<>();
        for (int i=0;i<=index;i++) if (steps.get(i).action().equals("Settle")) ids.add(steps.get(i).current());
        settled = ids;
    }
    private Point pointer;
    private final Map<String,Double> hoverSizes = new HashMap<>();
    private final javax.swing.Timer ambient = new javax.swing.Timer(40, event -> repaint());
    private final java.awt.image.BufferedImage[] orbs = new java.awt.image.BufferedImage[3];

    private boolean fit;
    public void fit() { fit = true; zoom = 1; revalidate(); repaint(); }
    public void zoom(double factor) {
        fit = false;
        zoom = factor == 0 ? 1 : Math.max(.5,Math.min(3,zoom*factor));
        revalidate();
        repaint();
    }

    @Override public Dimension getPreferredSize() {
        if (graph == null || !(getParent() instanceof javax.swing.JViewport v)) return new Dimension(800,440);
        if (fit) return v.getExtentSize();
        int span = graph.getStopCount() > 6 ? graph.getStopCount()*64 : 0;
        return new Dimension((int)(Math.max(v.getWidth(),span)*zoom),(int)(Math.max(v.getHeight(),span)*zoom));
    }
    public Dimension getPreferredScrollableViewportSize() { return new Dimension(800,440); }
    public int getScrollableUnitIncrement(java.awt.Rectangle r,int orientation,int direction) { return 24; }
    public int getScrollableBlockIncrement(java.awt.Rectangle r,int orientation,int direction) { return 120; }
    public boolean getScrollableTracksViewportWidth() { return getPreferredSize().width <= getParent().getWidth(); }
    public boolean getScrollableTracksViewportHeight() { return getPreferredSize().height <= getParent().getHeight(); }

    public void setDistances(Map<String,Long> values) { distances = values; repaint(); }
    public void setAlternate(boolean value) { alternate = value; repaint(); }
    public void setMotion(boolean value) {
        motion = value;
        if (value && isShowing()) ambient.start(); else ambient.stop();
        repaint();
    }
    @Override public void addNotify() { super.addNotify(); if (motion) ambient.start(); }
    @Override public void removeNotify() { ambient.stop(); super.removeNotify(); }

    public GraphPanel(TransportGraph graph) {
        this.graph = Objects.requireNonNull(graph, "graph must not be null");
        setPreferredSize(new Dimension(860, 480));
        setBackground(BACKGROUND_COLOR);
        setOpaque(true);
        Color[] colors = {Ocean.BLUE, Ocean.GREEN, Ocean.CYAN};
        for (int i = 0; i < colors.length; i++) {
            orbs[i] = new java.awt.image.BufferedImage(256,256,java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D glow = orbs[i].createGraphics();
            Color c = colors[i];
            glow.setPaint(new java.awt.RadialGradientPaint(128,128,128,new float[]{0,1},
                    new Color[]{new Color(c.getRed(),c.getGreen(),c.getBlue(),52),new Color(c.getRed(),c.getGreen(),c.getBlue(),0)}));
            glow.fillRect(0,0,256,256);
            glow.dispose();
        }
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            public void mouseMoved(java.awt.event.MouseEvent event) { pointer = event.getPoint(); repaint(); }
        });
        addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseExited(java.awt.event.MouseEvent event) { pointer = null; repaint(); }
        });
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

            for (Point point : positions.values()) {
                point.setLocation(getWidth()/2.0 + (point.x-getWidth()/2.0)*Math.min(1,zoom),
                        getHeight()/2.0 + (point.y-getHeight()/2.0)*Math.min(1,zoom));
            }
            occupied.clear();
            for (Point point : positions.values())
                occupied.add(new java.awt.Rectangle(point.x-NODE_RADIUS-4,point.y-NODE_RADIUS-4,
                        2*NODE_RADIUS+8,2*NODE_RADIUS+8));
            drawEdges(g2, positions);
            drawStops(g2, positions);
            drawLegend(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawCanvasFrame(Graphics2D g2) {
        g2.setPaint(new java.awt.GradientPaint(0,0,alternate ? Ocean.SURFACE : Ocean.DEEP,getWidth(),getHeight(),Ocean.NAVY));
        g2.fillRect(0, 0, getWidth(), getHeight());

        double phase = motion ? System.nanoTime()/1e9 * 2*Math.PI/21 : 0;
        for (int i=0; i<3; i++) {
            double cx = new double[]{.12,.90,.50}[i] + .035*Math.sin(phase+i);
            double cy = new double[]{.10,.94,.48}[i] + .045*Math.cos(phase+i);
            g2.drawImage(orbs[i],(int)((cx-.4)*getWidth()),(int)((cy-.6)*getHeight()),
                    (int)(.8*getWidth()),(int)(1.2*getHeight()),null);
        }
        g2.setColor(new Color(177,213,240,22));
        for (int x=14;x<getWidth();x+=22)
            for (int y=14;y<getHeight();y+=22) g2.fillOval(x,y,2,2);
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
            if (motion && GraphHighlight.edgeKey(src,dst).equals(exploringEdge)) {
                double t = Math.min(1,(System.nanoTime()-stepStarted)/450000000.0);
                if (t < 1) {
                    g2.setColor(EDGE_COLOR);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawLine(p1.x,p1.y,p2.x,p2.y);
                    g2.setColor(routeColor);
                    g2.setStroke(new BasicStroke(4.5f));
                    g2.drawLine(p1.x,p1.y,p1.x+(int)((p2.x-p1.x)*t),p1.y+(int)((p2.y-p1.y)*t));
                    continue;
                }
            }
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
        if (finalRoute) return Ocean.GREEN;
        return switch (highlight.getKind()) {
            case DFS_REACHABILITY -> DFS_NODE_BORDER;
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
            if (motion && strokeWidth > 3) {
                double t = (System.nanoTime() % 1500000000L) / 1500000000.0;
                g2.setColor(Ocean.TEXT);
                g2.fillOval((int)(sx+(ex-sx)*t)-3,(int)(sy+(ey-sy)*t)-3,6,6);
            }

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

        java.awt.Rectangle area = place(new java.awt.Rectangle(x,y,boxWidth,boxHeight));
        x=area.x;
        y=area.y;
        g2.setColor(BADGE_FILL_COLOR);
        g2.fillRoundRect(x, y, boxWidth, boxHeight, 8, 8);

        g2.setColor(BADGE_BORDER_COLOR);
        g2.setStroke(new BasicStroke(1.0f));
        g2.drawRoundRect(x, y, boxWidth, boxHeight, 8, 8);

        g2.setColor(textColor);
        g2.drawString(text, x + 6, y + boxHeight - 5);
    }

    private java.awt.Rectangle place(java.awt.Rectangle preferred) {
        for (int ring=0;ring<12;ring++) {
            for (int[] d : new int[][]{{0,1},{0,-1},{1,0},{-1,0},{1,1},{-1,1}}) {
                java.awt.Rectangle candidate = new java.awt.Rectangle(preferred);
                candidate.translate(d[0]*ring*12,d[1]*ring*12);
                if (candidate.x < 1 || candidate.y < 1 || candidate.getMaxX() > getWidth()-1
                        || candidate.getMaxY() > getHeight()-32) continue;
                if (occupied.stream().noneMatch(candidate::intersects)) {
                    occupied.add(candidate);
                    return candidate;
                }
            }
        }
        occupied.add(preferred);
        return preferred;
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
                int ripple = motion ? 4 + (int)(3 * (1 + Math.sin(System.nanoTime()/2.0e8))) : 5;
                g2.drawOval(x-ripple,y-ripple,diameter+2*ripple,diameter+2*ripple);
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
                    idColor = new Color(233,232,255);
                } else if (highlight.getKind() == GraphHighlight.HighlightKind.DIJKSTRA_ROUTE) {
                    fillColor = new Color(15,72,65);
                    borderColor = DIJKSTRA_COLOR;
                    idColor = new Color(212,255,239);
                } else if (highlight.getKind() == GraphHighlight.HighlightKind.BFS_ROUTE) {
                    fillColor = new Color(25,55,103);
                    borderColor = BFS_COLOR;
                    idColor = new Color(224,242,255);
                }
            }

            double target = pointer != null && pointer.distance(center) < NODE_RADIUS ? 4 : 0;
            double previous = hoverSizes.getOrDefault(id,0.0);
            double size = motion ? previous+(target-previous)*.45 : target;
            hoverSizes.put(id,size);
            int growth = (int)Math.round(size);
            x-=growth;
            y-=growth;
            diameter+=2*growth;
            g2.setColor(new Color(0,0,0,55));
            g2.fillOval(x+1,y+4,diameter,diameter);
            g2.setPaint(new java.awt.GradientPaint(x,y,fillColor.brighter(),x+diameter,y+diameter,fillColor.darker()));
            g2.fillOval(x, y, diameter, diameter);

            if (finalRoute && isHighlighted) {
                g2.setColor(new Color(52,211,153,45));
                g2.setStroke(new BasicStroke(9));
                g2.drawOval(x,y,diameter,diameter);
                borderColor=Ocean.GREEN;
            }
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(isHighlighted || isSource || isDestination ? 3.0f : 2.2f));
            g2.drawOval(x, y, diameter, diameter);

            g2.setFont(NODE_ID_FONT);
            FontMetrics idMetrics = g2.getFontMetrics();
            int idWidth = idMetrics.stringWidth(id);
            int idY = center.y + (idMetrics.getAscent() - idMetrics.getDescent()) / 2;
            g2.setColor(idColor);
            g2.drawString(id, center.x - idWidth / 2, idY);

            if (pending.contains(id)) {
                drawRoleTag(g2,center.x,center.y+NODE_RADIUS-2,
                        highlight.getKind()==GraphHighlight.HighlightKind.DFS_REACHABILITY ? "STACK" : "QUEUE",Ocean.SURFACE);
            }
            if (isSource && isDestination) {
                drawRoleTag(g2, center.x, y - 8, "START / END", new Color(225,237,247));
            } else if (isSource) {
                drawRoleTag(g2, center.x, y - 8, "START", new Color(22, 101, 52));
            } else if (isDestination) {
                drawRoleTag(g2, center.x, y - 8, "END", new Color(180, 83, 9));
            }

            g2.setFont(NODE_NAME_FONT);
            FontMetrics nameMetrics = g2.getFontMetrics();
            String name = stop.getName() + (distances.containsKey(id) ? "  " + distances.get(id) + " min" + (settled.contains(id) ? " (settled)" : " (tentative)") : "");
            int nameWidth = nameMetrics.stringWidth(name);
            int labelX = center.x - nameWidth / 2;
            int labelY = center.y + NODE_RADIUS + 18;

            var area = place(new java.awt.Rectangle(labelX-5,labelY-nameMetrics.getAscent(),
                    nameWidth+10,nameMetrics.getHeight()));
            labelX=area.x+5;
            labelY=area.y+nameMetrics.getAscent();
            g2.setColor(new Color(12,32,54,225));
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
            case DFS_REACHABILITY -> "Highlighted (Indigo): Stops reachable from start (DFS)";
            case COMPARISON -> "Comparison — Blue: BFS (Fewest Links)  |  Green: Dijkstra (Min Time)  |  Purple: Shared";
            case NONE -> String.format(
                    "Stops: %d  |  Directed edges: %d  |  Edge labels show static travel time (waiting excluded)",
                    graph.getStopCount(),
                    graph.getDirectedEdgeCount());
        };
        if (finalRoute) summary = "Selected route   /   Arrows show direction of travel";
        g2.drawString(summary, 26, getHeight() - 22);
    }
}
