package com.routeplanner.ui;

import com.routeplanner.Edge;
import java.awt.*;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static com.routeplanner.ui.DashboardTheme.*;

/** Project one route-wide color ramp onto each visible shaft, in travel order. */
final class RouteRibbon {
    record Segment(Edge edge,double x,double y,double ux,double uy,double length,double offset,
                   Paint gradient, Color badge) {}
    private List<Edge> edges=List.of();
    private final java.util.Set<String> edgeKeys=new java.util.HashSet<>();
    private Map<String,Point> layout=Map.of();
    private DashboardTheme palette;
    private final List<Segment> segments=new ArrayList<>();
    private double total;
    private long started;

    void set(List<Edge> route) {
        edges=List.copyOf(route);
        edgeKeys.clear();
        for (Edge e:edges) edgeKeys.add(GraphHighlight.edgeKey(e.getSourceId(),e.getDestinationId()));
        layout=Map.of();
        segments.clear();
        started=System.nanoTime();
    }
    boolean contains(String src,String dst) {
        return edgeKeys.contains(GraphHighlight.edgeKey(src,dst));
    }
    List<Segment> layout(Map<String,Point> positions,int radius,DashboardTheme theme) {
        if (positions.equals(layout) && theme==palette) return segments;
        layout=Map.copyOf(positions);
        palette=theme;
        total=0;
        segments.clear();
        for (Edge e:edges) total+=length(e,radius);
        double offset=0;
        for (Edge e:edges) {
            double length=length(e,radius);
            if (length<=0) continue;
            Point a=layout.get(e.getSourceId()), b=layout.get(e.getDestinationId());
            double d=a.distance(b), ux=(b.x-a.x)/d, uy=(b.y-a.y)/d;
            double x=a.x+ux*radius,y=a.y+uy*radius;
            Paint paint=theme.right();
            Color badge=theme.right();
            segments.add(new Segment(e,x,y,ux,uy,length,offset,paint,badge));
            offset+=length;
        }
        return segments;
    }
    private double length(Edge edge,int radius) {
        Point a=layout.get(edge.getSourceId()), b=layout.get(edge.getDestinationId());
        return a==null || b==null ? 0 : Math.max(0,a.distance(b)-2*radius);
    }
    boolean paint(Graphics2D g, Segment s,boolean motion) {
        double seconds=(System.nanoTime()-started)/1e9;
        double progress=motion ? Math.min(1,seconds/Math.max(.5,Math.min(3,edges.size()*.5))) : 1;
        double visible=Math.min(s.length(),Math.max(0,total*progress-s.offset()));
        Line2D shaft=new Line2D.Double(s.x(),s.y(),s.x()+s.ux()*s.length(),s.y()+s.uy()*s.length());
        g.setColor(alpha(MUTED,110));
        g.setStroke(new BasicStroke(2));
        g.draw(shaft);
        if (visible<=0) return false;
        shaft.setLine(s.x(),s.y(),s.x()+s.ux()*visible,s.y()+s.uy()*visible);
        g.setPaint(s.gradient());
        Composite original=g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(.15f));
        g.setStroke(new BasicStroke(14,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(shaft);
        g.setComposite(original);
        g.setStroke(new BasicStroke(4.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(shaft);
        if (motion) {
            double first=(seconds*88-s.offset())%86;
            if (first<0) first+=86;
            g.setColor(ICY);
            for (double p=first;p<visible;p+=86)
                g.fillOval((int)(s.x()+p*s.ux())-2,(int)(s.y()+p*s.uy())-2,5,5);
        }
        return visible>=s.length();
    }
}
