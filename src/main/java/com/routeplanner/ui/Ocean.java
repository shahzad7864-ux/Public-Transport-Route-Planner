package com.routeplanner.ui;

import java.awt.*;
import javax.swing.*;

final class Ocean {
    static final Color DEEP = new Color(0x071426), NAVY = new Color(0x0F2038),
            SURFACE = new Color(0x132B46), TEXT = new Color(0xF8FAFC), MUTED = new Color(0x94A3B8),
            BLUE = new Color(0x3B82F6), GREEN = new Color(0x10B981), CYAN = new Color(0x22D3EE),
            BORDER = new Color(255,255,255,38);

    static boolean motion(Component component) {
        JRootPane root = SwingUtilities.getRootPane(component);
        return root == null || !Boolean.TRUE.equals(root.getClientProperty("reducedMotion"));
    }

    static JLabel label(String text, int size, boolean bold) {
        JLabel label = new JLabel(text);
        label.setForeground(bold ? TEXT : MUTED);
        label.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        return label;
    }

    static class Glass extends JPanel {
        Glass() { setOpaque(false); }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0,0,new Color(32,63,88,215),getWidth(),getHeight(),new Color(19,43,70,166)));
            g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,22,22);
            g.setColor(BORDER);
            g.drawRoundRect(0,0,getWidth()-1,getHeight()-1,22,22);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    static JButton button(String text, boolean primary) {
        JButton button = new JButton(text) {
            private float hover;
            private long lastPaint;
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color start = primary ? new Color(0x235DAE) : SURFACE;
                Color end = primary ? new Color(0x06735F) : NAVY;
                float target = getModel().isRollover() || isFocusOwner() ? 1f : 0f;
                long now = System.nanoTime();
                float increment = (float)Math.min(.25,(now-lastPaint)/180000000.0);
                lastPaint = now;
                hover = motion(this) ? hover + Math.max(-increment,Math.min(increment,target-hover)) : target;
                if (hover != target) repaint(16);
                start = new Color((int)(start.getRed()+24*hover),(int)(start.getGreen()+24*hover),
                        (int)(start.getBlue()+24*hover));
                if (getModel().isPressed()) start = start.darker();
                g.setPaint(new GradientPaint(0,0,start,getWidth(),getHeight(),end));
                g.fillRoundRect(0,0,getWidth(),getHeight(),16,16);
                g.setColor(isFocusOwner() ? CYAN : BORDER);
                g.drawRoundRect(0,0,getWidth()-1,getHeight()-1,16,16);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setContentAreaFilled(false);
        button.setBorder(BorderFactory.createEmptyBorder(7,12,7,12));
        button.setForeground(TEXT);
        button.setFont(new Font("Segoe UI", Font.BOLD, primary ? 17 : 14));
        return button;
    }
}
