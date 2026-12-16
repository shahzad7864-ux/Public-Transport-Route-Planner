package com.routeplanner.ui;

import com.routeplanner.SampleNetwork;
import org.junit.jupiter.api.Test;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class DashboardTest {
    @Test void borderlessWindowUsesMonitorWorkAreaAndRestoresBounds() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = GuiMain.createFrame(SampleNetwork.createDefaultGraph());
            try {
                assertTrue(frame.isUndecorated());
                Rectangle original = frame.getBounds();
                Component grip = frame.getGlassPane();
                grip.setSize(original.getSize());
                assertTrue(grip.contains(0,0));
                assertFalse(grip.contains(100,100));
                JButton maximize = windowButton(frame,"Maximize");
                assertNotNull(maximize);
                maximize.doClick(0);
                GraphicsConfiguration monitor = frame.getGraphicsConfiguration();
                Rectangle work = monitor.getBounds();
                Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(monitor);
                assertEquals(new Rectangle(work.x+insets.left,work.y+insets.top,
                        work.width-insets.left-insets.right,work.height-insets.top-insets.bottom),frame.getBounds());
                assertFalse(grip.contains(0,0));
                assertEquals("Restore",maximize.getToolTipText());
                maximize.doClick(0);
                assertEquals(original,frame.getBounds());
            } finally { frame.dispose(); }
        });
    }

    private static JButton windowButton(Container parent,String name) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JButton b && name.equals(b.getToolTipText())) return b;
            if (c instanceof Container container) {
                JButton found=windowButton(container,name);
                if (found!=null) return found;
            }
        }
        return null;
    }

    @Test void resetInterruptsPlaybackAndPendingQuery() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        var window = new AtomicReference<JFrame>();
        SwingUtilities.invokeAndWait(() -> window.set(GuiMain.createFrame(SampleNetwork.createDefaultGraph())));
        JFrame frame = window.get();
        try {
            SwingUtilities.invokeAndWait(() -> button(frame,"Animate Steps").doClick(0));
            GraphPanel canvas = find(frame,GraphPanel.class,null);
            long end = System.nanoTime()+8_000_000_000L;
            var kind = new AtomicReference<GraphHighlight.HighlightKind>();
            do {
                SwingUtilities.invokeAndWait(() -> kind.set(canvas.getHighlight().getKind()));
                if (kind.get()!=GraphHighlight.HighlightKind.NONE) break;
                Thread.sleep(25);
            } while (System.nanoTime()<end);
            assertEquals(GraphHighlight.HighlightKind.BFS_ROUTE,kind.get());
            SwingUtilities.invokeAndWait(() -> {
                button(frame,"Reset").doClick(0);
                button(frame,"Run Query").doClick(0);
                button(frame,"Reset").doClick(0);
            });
            Thread.sleep(700);
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(GraphHighlight.HighlightKind.NONE,canvas.getHighlight().getKind());
                assertEquals("Ready",find(frame,ResultPanel.class,null).getBannerText());
            });
        } finally { SwingUtilities.invokeAndWait(frame::dispose); }
    }

    private static JButton button(Container parent,String name) { return find(parent,JButton.class,name); }

    private static <T> T find(Container parent,Class<T> type,String name) {
        for (Component c : parent.getComponents()) {
            if (type.isInstance(c) && (name==null || name.equals(((JButton)c).getText()))) return type.cast(c);
            if (c instanceof Container container) {
                T found = find(container,type,name);
                if (found!=null) return found;
            }
        }
        return null;
    }
}
