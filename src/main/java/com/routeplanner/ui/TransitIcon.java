package com.routeplanner.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Small line icons drawn in logical pixels so Swing can scale them for the display. */
final class TransitIcon implements Icon {
    private final String symbol;
    private final Color color;
    private final int size;
    double angle;

    TransitIcon(String symbol, Color color, int size) {
        this.symbol=symbol; this.color=color; this.size=size;
    }
    public int getIconWidth() { return size; }
    public int getIconHeight() { return size; }
    public void paintIcon(Component c,Graphics graphics,int x,int y) {
        Graphics2D g = (Graphics2D)graphics.create();
        g.translate(x,y);
        g.scale(size/24.0,size/24.0);
        g.rotate(angle,12,12);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        switch (symbol) {
            case "Chevron" -> path(g,6,9,12,15,18,9);
            case "Settings" -> {
                g.drawOval(5,5,14,14); g.drawOval(9,9,6,6);
                for (int i=0;i<8;i++) { path(g,12,2,12,5); g.rotate(Math.PI/4,12,12); }
            }
            case "From", "To" -> {
                g.drawOval(5,2,14,14); g.fillOval(10,7,4,4);
                path(g,6,13,12,22,18,13);
            }
            case "Run Query", "Animate Steps" -> path(g,7,4,20,12,7,20,7,4);
            case "Swap" -> { path(g,3,8,21,8,17,4); path(g,21,16,3,16,7,20); }
            case "Reset","Restore Default Sample" -> {
                g.drawArc(4,4,16,16,35,275); path(g,3,4,3,10,9,10);
            }
            case "Load Custom Network" -> path(g,2,19,2,6,9,6,11,9,22,9,20,19,2,19);
            case "Compare BFS vs Dijkstra" -> { path(g,3,8,17,8,20,5); path(g,3,16,17,16,20,19); }
            default -> {
                path(g,5,17,10,6,19,13,5,17);
                for (int[] p : new int[][]{{5,17},{10,6},{19,13}}) {
                    g.setColor(Ocean.NAVY); g.fillOval(p[0]-3,p[1]-3,6,6);
                    g.setColor(color); g.drawOval(p[0]-3,p[1]-3,6,6);
                }
            }
        }
        g.dispose();
    }

    private static void path(Graphics2D g,int... coords) {
        Path2D path = new Path2D.Float();
        path.moveTo(coords[0],coords[1]);
        for (int i=2;i<coords.length;i+=2) path.lineTo(coords[i],coords[i+1]);
        g.draw(path);
    }
}
