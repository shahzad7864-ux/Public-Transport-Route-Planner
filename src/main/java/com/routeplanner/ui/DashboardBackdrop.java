package com.routeplanner.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

final class DashboardBackdrop extends JPanel {
    private BufferedImage previous;
    private long changed;
    private boolean animated = true;
    private final Timer timer = new Timer(16,e -> repaint());

    DashboardBackdrop() { super(new BorderLayout(12,12)); }
    void setAnimated(boolean value) {
        animated=value;
        if (animated && isShowing()) timer.start(); else timer.stop();
        repaint();
    }
    public void addNotify() { super.addNotify(); if (animated) timer.start(); }
    public void removeNotify() { timer.stop(); previous=null; super.removeNotify(); }

    void select(DashboardTheme theme) {
        if (theme==DashboardTheme.of(this)) return;
        if (isShowing() && animated && getWidth()>0 && getHeight()>0) {
            BufferedImage snapshot=new BufferedImage(getWidth(),getHeight(),BufferedImage.TYPE_INT_RGB);
            Graphics2D g=snapshot.createGraphics();
            paint(g);
            g.dispose();
            previous=snapshot;
            changed=System.nanoTime();
        }
        getRootPane().putClientProperty("theme",theme);
        theme.save();
        repaint();
    }
    protected void paintComponent(Graphics graphics) {
        Graphics2D g=(Graphics2D)graphics.create();
        DashboardTheme.of(this).atmosphere(g,getWidth(),getHeight(),animated);
        g.dispose();
    }
    public void paint(Graphics graphics) {
        super.paint(graphics);
        if (previous==null) return;
        float t=Math.min(1,(System.nanoTime()-changed)/450000000f);
        if (t==1 || !animated) { previous=null; return; }
        Graphics2D g=(Graphics2D)graphics.create();
        g.setComposite(AlphaComposite.SrcOver.derive(1-t*t*(3-2*t)));
        g.drawImage(previous,0,0,getWidth(),getHeight(),null);
        g.dispose();
    }
}
