package com.routeplanner.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/** Window gestures are confined to header labels and a narrow perimeter hit area. */
final class WindowControls {
    private final JFrame frame;
    private Rectangle restored;
    private final Control maximize = new Control("Maximize");

    WindowControls(JFrame frame, JPanel header, JPanel tools) {
        this.frame = frame;
        Control minimize = new Control("Minimize");
        minimize.addActionListener(e -> frame.setExtendedState(frame.getExtendedState() | Frame.ICONIFIED));
        maximize.addActionListener(e -> toggle());
        Control close = new Control("Close");
        close.addActionListener(e -> frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING)));
        JPanel group = new JPanel(new GridLayout(1,3,2,0));
        group.setOpaque(false);
        for (Control c : new Control[]{minimize,maximize,close}) group.add(c);
        tools.add(group);

        listenToHeader(header, new HeaderDrag());
        ResizeEdges edges = new ResizeEdges();
        frame.setGlassPane(edges);
        edges.setVisible(true);
    }

    private void toggle() {
        if (restored == null) {
            restored = frame.getBounds();
            GraphicsConfiguration monitor = frame.getGraphicsConfiguration();
            Rectangle work = monitor.getBounds();
            Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(monitor);
            frame.setBounds(work.x + insets.left, work.y + insets.top,
                    work.width - insets.left - insets.right, work.height - insets.top - insets.bottom);
        } else {
            frame.setBounds(restored);
            restored = null;
        }
        maximize.name(restored == null ? "Maximize" : "Restore");
    }

    private void listenToHeader(Component c, MouseAdapter drag) {
        if (!(c instanceof JPanel || c instanceof JLabel)) return;
        c.addMouseListener(drag);
        c.addMouseMotionListener(drag);
        if (c instanceof JPanel panel)
            for (Component child : panel.getComponents()) listenToHeader(child,drag);
    }

    private final class HeaderDrag extends MouseAdapter {
        private Point press;
        private Rectangle start;
        public void mouseClicked(MouseEvent e) {
            if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount()==2) toggle();
        }
        public void mousePressed(MouseEvent e) {
            if (!SwingUtilities.isLeftMouseButton(e)) return;
            press=e.getLocationOnScreen();
            start=frame.getBounds();
        }
        public void mouseReleased(MouseEvent e) { press=null; }
        public void mouseDragged(MouseEvent e) {
            if (press==null) return;
            Point now=e.getLocationOnScreen();
            if (restored!=null) {
                if (press.distance(now)<4) return;
                double fraction=(press.x-start.x)/(double)start.width;
                int offsetY=press.y-start.y;
                toggle();
                start=frame.getBounds();
                start.setLocation(now.x-(int)(fraction*start.width),now.y-offsetY);
                press=now;
            }
            frame.setLocation(start.x+now.x-press.x,start.y+now.y-press.y);
        }
    }

    private final class ResizeEdges extends JComponent {
        private static final int GRIP=6;
        private int horizontal,vertical;
        private Rectangle start;
        private Point press;

        public boolean contains(int x,int y) {
            return restored==null && frame.isResizable() && (x<GRIP || y<GRIP ||
                    x>=getWidth()-GRIP || y>=getHeight()-GRIP);
        }
        ResizeEdges() {
            MouseAdapter resize = new MouseAdapter() {
                public void mouseMoved(MouseEvent e) { direction(e); }
                public void mousePressed(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e)) return;
                    direction(e);
                    start=frame.getBounds();
                    press=e.getLocationOnScreen();
                }
                public void mouseReleased(MouseEvent e) { press=null; }
                public void mouseDragged(MouseEvent e) {
                    if (press==null) return;
                    int dx=e.getXOnScreen()-press.x, dy=e.getYOnScreen()-press.y;
                    int w=Math.max(frame.getMinimumSize().width,start.width+horizontal*dx);
                    int h=Math.max(frame.getMinimumSize().height,start.height+vertical*dy);
                    frame.setBounds(start.x+(horizontal<0 ? start.width-w : 0),
                            start.y+(vertical<0 ? start.height-h : 0),w,h);
                }
            };
            addMouseListener(resize);
            addMouseMotionListener(resize);
        }
        private void direction(MouseEvent e) {
            horizontal=e.getX()<GRIP ? -1 : e.getX()>=getWidth()-GRIP ? 1 : 0;
            vertical=e.getY()<GRIP ? -1 : e.getY()>=getHeight()-GRIP ? 1 : 0;
            int[][] cursors={{Cursor.NW_RESIZE_CURSOR,Cursor.N_RESIZE_CURSOR,Cursor.NE_RESIZE_CURSOR},
                    {Cursor.W_RESIZE_CURSOR,Cursor.DEFAULT_CURSOR,Cursor.E_RESIZE_CURSOR},
                    {Cursor.SW_RESIZE_CURSOR,Cursor.S_RESIZE_CURSOR,Cursor.SE_RESIZE_CURSOR}};
            setCursor(Cursor.getPredefinedCursor(cursors[vertical+1][horizontal+1]));
        }
    }

    private static final class Control extends JButton {
        private float hover,from,target;
        private long changed;
        Control(String action) {
            name(action);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setPreferredSize(new Dimension(38,32));
            setRolloverEnabled(true);
            getModel().addChangeListener(e -> {
                float next=getModel().isRollover() ? 1 : 0;
                if (next!=target) {
                    from=hover;
                    target=next;
                    changed=System.nanoTime();
                    repaint();
                }
            });
        }
        void name(String action) {
            setToolTipText(action);
            getAccessibleContext().setAccessibleName(action);
            repaint();
        }
        protected void paintComponent(Graphics graphics) {
            Graphics2D g=(Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            float t=Ocean.motion(this) ? Math.min(1,(System.nanoTime()-changed)/150000000f) : 1;
            hover=from+(target-from)*t*t*(3-2*t);
            String action=getToolTipText();
            var theme=DashboardTheme.of(this);
            Color color="Close".equals(action) ? DashboardTheme.ERROR
                    : "Minimize".equals(action) ? theme.left() : theme.right();
            g.setColor(new Color(color.getRed(),color.getGreen(),color.getBlue(),(int)(210*hover)));
            g.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
            g.setColor(Color.WHITE);
            if (isFocusOwner()) g.drawRoundRect(1,1,getWidth()-3,getHeight()-3,10,10);
            g.translate(getWidth()/2,getHeight()/2);
            g.setStroke(new BasicStroke(1.5f));
            switch (action) {
                case "Minimize" -> g.drawLine(-5,3,5,3);
                case "Maximize" -> g.drawRect(-5,-5,10,10);
                case "Restore" -> {
                    g.drawRect(-6,-3,9,9);
                    g.drawPolyline(new int[]{-3,-3,6,6,3},new int[]{-3,-6,-6,3,3},5);
                }
                case "Close" -> { g.drawLine(-5,-5,5,5); g.drawLine(-5,5,5,-5); }
            }
            g.dispose();
            if (t<1) repaint(15);
        }
    }
}
