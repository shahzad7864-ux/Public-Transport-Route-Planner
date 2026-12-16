package com.routeplanner.ui;

import com.routeplanner.*;
import javax.swing.*;
import java.awt.*;
import java.util.List;

public final class ResultPanel extends Ocean.Glass {
    private final JLabel banner = Ocean.label("",14,true);
    private final JPanel content = new JPanel();
    private long entered;
    private final java.util.Map<JProgressBar,Integer> bars = new java.util.HashMap<>();
    private final Timer transition = new Timer(16,e -> repaint());
    @Override public void paintChildren(Graphics graphics) {
        float t = Ocean.motion(this) ? Math.min(1,(System.nanoTime()-entered)/350000000f) : 1;
        for (var entry : bars.entrySet()) {
            int value = Math.round(entry.getValue()*t);
            if (entry.getKey().getValue()!=value) entry.getKey().setValue(value);
        }
        Graphics2D g = (Graphics2D)graphics.create();
        g.setComposite(AlphaComposite.SrcOver.derive(.45f+.55f*t));
        g.translate(0,(int)((1-t)*5));
        super.paintChildren(g);
        g.dispose();
        if (t>=1) transition.stop();
    }
    @Override public void removeNotify() { transition.stop(); super.removeNotify(); }

    private String details = "";

    public ResultPanel() {
        setLayout(new BorderLayout(0,12));
        setMinimumSize(new Dimension(235,180));
        setPreferredSize(new Dimension(340,460));
        setBorder(BorderFactory.createEmptyBorder(16,14,14,14));
        add(Ocean.label("Route Insights",20,true),BorderLayout.NORTH);
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content,BoxLayout.Y_AXIS));
        JPanel page=new JPanel(new BorderLayout());
        page.setOpaque(false);
        page.add(content,BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(page);
        Ocean.styleScroll(scroll);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        add(scroll);
        clearResult();
    }

    private void begin(String summary) {
        bars.clear();
        entered = System.nanoTime();
        if (isShowing()) transition.restart();
        content.removeAll();
        banner.setIcon(null);
        banner.setText(summary);
        banner.setToolTipText(summary);
        banner.setForeground(Ocean.CYAN);
        content.add(banner);
        content.add(Box.createVerticalStrut(12));
    }

    public void clearResult() {
        begin("Ready");
        details = "Select two stops and run a query.";
        content.add(Ocean.label("Select two stops, then run a query.",13,false));
        refresh();
    }

    public void showOutcome(QueryPresenter.FormattedQueryOutcome out) {
        showRun(out,null,List.of());
    }

    void showRun(QueryPresenter.FormattedQueryOutcome out, QueryMode mode, List<RoutePlanner.Step> steps) {
        details = out.detailsText();
        begin(out.summaryBanner());
        banner.setToolTipText(out.summaryBanner());
        if (out.positiveOutcome()) banner.setIcon(new TransitIcon("Success",DashboardTheme.SUCCESS,22));
        else banner.setForeground(DashboardTheme.ERROR);
        if (out.secondaryRouteResult()!=null) {
            JPanel pair = new JPanel(new GridLayout(1,2,6,0));
            pair.setOpaque(false);
            long bfsCount = steps.stream().filter(s -> s.action().startsWith("Visit level")).count();
            long dijCount = steps.stream().filter(s -> s.action().equals("Settle")).count();
            if (out.routeResult().getSourceStop().equals(out.routeResult().getDestinationStop())) bfsCount=dijCount=1;
            RouteResult bfs = out.routeResult(), dij = out.secondaryRouteResult();
            long max = Math.max(bfs.getTotalMinutes(),dij.getTotalMinutes());
            pair.add(comparison("BFS",bfs,bfsCount,max,Ocean.BLUE));
            pair.add(comparison("Dijkstra",dij,dijCount,max,Ocean.GREEN));
            content.add(pair);
            if (out.positiveOutcome()) {
                line("Time saved", (bfs.getTotalMinutes()-dij.getTotalMinutes())+" min");
                line("Additional links",String.valueOf(dij.getLinkCount()-bfs.getLinkCount()));
            }
        } else {
            if (mode!=null) {
                JLabel algorithm=Ocean.label(mode.toString(),15,true);
                algorithm.setForeground(Ocean.GREEN);
                content.add(algorithm);
                content.add(Box.createVerticalStrut(8));
            }
            long visited = steps.stream().filter(s -> s.action().startsWith("Visit") || s.action().equals("Settle")).count();
            JPanel metrics = new JPanel(new GridLayout(0,2,6,6));
            metrics.setOpaque(false);
            RouteResult route = out.routeResult();
            if (route!=null && out.positiveOutcome()) {
                JPanel path=metric("Calculated route",route.getOrderedStops().stream().map(Stop::getId)
                        .collect(java.util.stream.Collectors.joining(" → ")));
                content.add(path);
                content.add(Box.createVerticalStrut(8));
                metrics.add(metric("Travel time",route.getTotalMinutes()+" min"));
                metrics.add(metric("Links",String.valueOf(route.getLinkCount())));
            } else metrics.add(metric("Nodes visited",String.valueOf(visited)));
            content.add(metrics);
            if (route!=null && out.positiveOutcome()) {
                content.add(Box.createVerticalStrut(10));
                JSeparator separator=new JSeparator();
                separator.setForeground(Ocean.BORDER);
                separator.setMaximumSize(new Dimension(Integer.MAX_VALUE,1));
                content.add(separator);
                content.add(new Timeline(route));
                content.add(Ocean.label(route.getOrderedStops().size()+" stops   ·   "+visited+" nodes visited",13,false));
            } else if (out.reachabilityResult()!=null) {
                var path=DfsDiscovery.path(steps,out.reachabilityResult());
                if (!path.isEmpty()) {
                    String ids=out.reachabilityResult().getSourceStop().getId()+path.stream()
                            .map(edge -> " → "+edge.getDestinationId()).collect(java.util.stream.Collectors.joining());
                    content.add(metric("DFS discovery path",ids));
                }
                content.add(Ocean.label("Exploration order",15,true));
                for (Stop stop : out.reachabilityResult().getExplorationOrder()) line(stop.getId(),stop.getName());
            }
        }
        var toggle = Ocean.button("Algorithm details",false);
        content.add(toggle);
        String complexity = mode == QueryMode.MINIMUM_TIME_DIJKSTRA || out.secondaryRouteResult()!=null
                ? "Dijkstra: priority queue, O((V + E) log(E + 1)) time, O(V + E) space."
                : "";
        if (mode != QueryMode.MINIMUM_TIME_DIJKSTRA)
            complexity += "  BFS / DFS: O(V + E) time, O(V) auxiliary space.";
        StringBuilder log = new StringBuilder();
        for (var step : steps) log.append("\n").append(step.action()).append(" ").append(step.current())
                .append("   ").append(step.frontier());
        JTextArea explanation = new JTextArea(complexity+"\n\n"+details+log);
        explanation.setColumns(14);
        explanation.setLineWrap(true);
        explanation.setWrapStyleWord(true);
        explanation.setEditable(false);
        explanation.setForeground(Ocean.TEXT);
        explanation.setBackground(Ocean.NAVY);
        explanation.setVisible(false);
        content.add(explanation);
        toggle.addActionListener(e -> { explanation.setVisible(!explanation.isVisible()); refresh(); });
        refresh();
    }

    void showStep(QueryMode mode,RoutePlanner.Step step,int index,int count) {
        String identity=switch(mode) {
            case FEWEST_LINKS_BFS -> "Breadth-first search · BFS";
            case REACHABILITY_DFS -> "Depth-first search · DFS";
            case MINIMUM_TIME_DIJKSTRA -> "Minimum travel time · Dijkstra";
        };
        begin(identity);
        banner.setForeground(switch(mode) {
            case FEWEST_LINKS_BFS -> DashboardTheme.of(this).left();
            case REACHABILITY_DFS -> DashboardTheme.VIOLET;
            case MINIMUM_TIME_DIJKSTRA -> DashboardTheme.of(this).right();
        });
        details=step.action()+" "+step.current()+"   "+step.frontier();
        content.add(metric("Step "+(index+1)+" of "+count,step.action()+"  "+step.current()));
        content.add(Box.createVerticalStrut(8));
        content.add(Ocean.label(step.frontier(),15,true));
        step.values().forEach((id,value) -> line(id,value+" min"));
        refresh();
    }

    private final class Timeline extends JComponent {
        private final RouteResult route;
        private static final int ROW=36;
        Timeline(RouteResult route) {
            this.route=route;
            int h=route.getOrderedStops().size()*ROW+10;
            setPreferredSize(new Dimension(220,h));
            setMaximumSize(new Dimension(Integer.MAX_VALUE,h));
            getAccessibleContext().setAccessibleName("Route timeline");
        }
        @Override public javax.accessibility.AccessibleContext getAccessibleContext() {
            if (accessibleContext==null) accessibleContext=new AccessibleJComponent(){};
            return accessibleContext;
        }
        protected void paintComponent(Graphics graphics) {
            Graphics2D g=(Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            int count=route.getOrderedStops().size();
            float t=Ocean.motion(this) ? Math.min(1,(System.nanoTime()-entered)/350000000f) : 1;
            g.clipRect(0,0,getWidth(),(int)(getHeight()*t));
            var theme=DashboardTheme.of(this);
            int end=22+ROW*(count-1);
            if (count>1) {
                g.setPaint(new LinearGradientPaint(0,22,0,end,new float[]{0,.5f,1},
                        new Color[]{theme.left(),DashboardTheme.ICY,theme.right()}));
                g.setStroke(new BasicStroke(2));
                g.drawLine(12,22,12,end);
            }
            for (int i=0;i<count;i++) {
                Stop stop=route.getOrderedStops().get(i);
                int y=22+i*ROW;
                g.setColor(i==0 ? theme.left() : i==count-1 ? theme.right() : DashboardTheme.MINT);
                g.fillOval(7,y-5,11,11);
                g.setColor(Ocean.TEXT);
                g.setFont(banner.getFont());
                g.drawString(stop.getName(),30,y+2);
                if (i<count-1) {
                    g.setColor(Ocean.MUTED);
                    g.setFont(banner.getFont().deriveFont(Font.PLAIN,12f));
                    g.drawString(route.getSelectedEdges().get(i).getTravelMinutes()+" min",30,y+18);
                }
            }
            g.dispose();
        }
    }

    private JPanel comparison(String name,RouteResult route,long visited,long max,Color color) {
        JPanel card = metric(name,route.getStatus()==RouteStatus.FOUND ? route.getTotalMinutes()+" min" : "No route");
        card.add(Ocean.label(name.equals("BFS") ? "Fewest links" : "Fastest route",13,true));
        card.add(Ocean.label(route.getLinkCount()+" links",14,false));
        card.add(Ocean.label(visited+" visited",14,false));
        for (Stop stop : route.getOrderedStops()) card.add(Ocean.label(stop.getId(),14,true));
        JProgressBar bar = new JProgressBar();
        bars.put(bar,max==0 ? 0 : (int)(100.0*route.getTotalMinutes()/max));
        bar.setBackground(Ocean.NAVY);
        bar.setForeground(color);
        card.add(bar);
        return card;
    }

    private JPanel metric(String label,String value) {
        JPanel card = new Ocean.Glass();
        card.setLayout(new BoxLayout(card,BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(8,10,8,10));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE,Integer.MAX_VALUE));
        JLabel caption=Ocean.label(label,13,false);
        if (label.equals("Travel time") || label.equals("Links"))
            caption.setIcon(new TransitIcon(label,label.equals("Links") ? Ocean.GREEN : Ocean.BLUE,16));
        card.add(caption);
        card.add(Ocean.label(value,24,true));
        return card;
    }
    private void line(String label,String value) { content.add(Ocean.label(label+"   "+value,14,true)); }
    private void refresh() {
        for (Component child : content.getComponents())
            if (child instanceof JComponent c) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.revalidate();
        content.repaint();
    }
    public String getBannerText() { return banner.getText(); }
    public String getDetailsText() { return details; }
}
