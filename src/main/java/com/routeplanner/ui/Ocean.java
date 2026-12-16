package com.routeplanner.ui;

import java.awt.*;
import static com.routeplanner.ui.DashboardTheme.*;
import javax.swing.*;

final class Ocean {
    static final Color DEEP = BASE, NAVY = GLASS_ALT, SURFACE = GLASS,
            TEXT = DashboardTheme.TEXT, MUTED = SECONDARY_TEXT, BLUE = BLUE_ACCENT,
            GREEN = EMERALD, CYAN = TURQUOISE, BORDER = alpha(TEXT,38);

    static boolean motion(Component component) {
        JRootPane root = SwingUtilities.getRootPane(component);
        return root == null || !Boolean.TRUE.equals(root.getClientProperty("reducedMotion"));
    }

    static JLabel label(String text, int size, boolean bold) {
        JLabel label = new JLabel(text);
        label.setForeground(bold ? TEXT : MUTED);
        label.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE,label.getFontMetrics(label.getFont()).getHeight()+4));
        return label;
    }

    static void styleScroll(JScrollPane pane) {
        for (JScrollBar bar : new JScrollBar[]{pane.getVerticalScrollBar(),pane.getHorizontalScrollBar()}) {
            if (bar==null) continue;
            bar.setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
                protected void configureScrollBarColors() { trackColor=INPUT; thumbColor=alpha(MUTED,110); }
                protected JButton createDecreaseButton(int direction) { return spacer(); }
                protected JButton createIncreaseButton(int direction) { return spacer(); }
                private JButton spacer() {
                    JButton b=new JButton();
                    b.setPreferredSize(new Dimension(0,0));
                    return b;
                }
            });
        }
        JPanel corner=new JPanel();
        corner.setBackground(INPUT);
        pane.setCorner(ScrollPaneConstants.LOWER_RIGHT_CORNER,corner);
    }
    static class Glass extends JPanel {
        private int paintedWidth=-1,paintedHeight;
        private DashboardTheme paintedTheme;
        private Paint fill,reflection,outline;
        Glass() { setOpaque(false); }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            var theme = of(this);
            if (theme!=paintedTheme || getWidth()!=paintedWidth || getHeight()!=paintedHeight) {
                paintedTheme=theme;
                paintedWidth=getWidth();
                paintedHeight=getHeight();
                fill=new GradientPaint(0,0,new Color(32,63,88,215),paintedWidth,paintedHeight,alpha(theme.surface(),166));
                reflection=new GradientPaint(0,0,alpha(TEXT,17),0,Math.max(1,paintedHeight/3),alpha(TEXT,0));
                outline=BORDER;
            }
            g.setPaint(fill);
            g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,36,36);
            g.setPaint(reflection);
            g.fillRoundRect(1,1,getWidth()-3,getHeight()-3,36,36);
            g.setPaint(outline);
            g.drawRoundRect(0,0,getWidth()-1,getHeight()-1,36,36);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    static JButton button(String text, boolean primary) {
        JButton button = new JButton(text) {
            private float hover, press;
            private long lastPaint;
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                var theme = of(this);
                float target = getModel().isRollover() || isFocusOwner() ? 1f : 0f;
                long now = System.nanoTime();
                float delta = Math.min(1,(now-lastPaint)/150000000f);
                hover = motion(this) ? hover+Math.max(-delta,Math.min(delta,target-hover)) : target;
                float pressed = getModel().isPressed() ? 1 : 0;
                press = motion(this) ? press+Math.max(-delta*1.5f,Math.min(delta*1.5f,pressed-press)) : pressed;
                lastPaint=now;
                int w=getWidth()-1, h=getHeight()-1;
                int y=Math.round(2-hover+press);
                if (primary) {
                    g.setColor(alpha(theme.right(),45));
                    g.fillRoundRect(0,y,w,h-y,28,28);
                    g.setPaint(new LinearGradientPaint(1,0,Math.max(2,w),0,new float[]{0,.52f,1},
                            new Color[]{c(0x235DAE),mix(c(0x235DAE),c(0x06735F),.5),c(0x06735F)}));
                } else {
                    g.setPaint(new GradientPaint(0,0,alpha(mix(theme.surface(),theme.left(),hover*.12),185),
                            w,h,alpha(theme.surface(),145)));
                }
                g.fillRoundRect(2,y+1,w-4,h-y-3,primary ? 26 : 16,primary ? 26 : 16);
                g.setPaint(isFocusOwner() ? theme.right() : theme.border(w,120));
                g.drawRoundRect(2,y+1,w-4,h-y-3,primary ? 26 : 16,primary ? 26 : 16);
                if (primary && hover>0 && hover<1) {
                    int x=(int)((w+48)*hover)-48;
                    g.setPaint(new GradientPaint(x,0,alpha(TEXT,0),x+24,0,alpha(TEXT,64),true));
                    g.fillRoundRect(Math.max(3,x),y+5,Math.min(24,Math.max(0,w-x-4)),h-y-12,8,8);
                }
                if (hover!=target || press!=pressed) repaint(16);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setContentAreaFilled(false);
        button.setBorder(BorderFactory.createEmptyBorder(7,12,7,12));
        button.setForeground(TEXT);
        button.setRolloverEnabled(true);
        button.setFont(new Font("Segoe UI", Font.BOLD, primary ? 18 : 14));
        return button;
    }
}
