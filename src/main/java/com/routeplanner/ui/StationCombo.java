package com.routeplanner.ui;

import javax.swing.*;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.*;

final class StationCombo<T> extends JComboBox<T> {
    StationCombo() { this(null); }
    StationCombo(T[] items) {
        super();
        if (items!=null) for (T item : items) addItem(item);
        setOpaque(false);
        setForeground(Ocean.TEXT);
        setBackground(Ocean.NAVY);
        setBorder(BorderFactory.createEmptyBorder(1,6,1,1));
        setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton arrow = new JButton(new TransitIcon("Chevron",Ocean.CYAN,16));
                arrow.setOpaque(false);
                arrow.setContentAreaFilled(false);
                arrow.setBorder(BorderFactory.createEmptyBorder());
                arrow.setFocusable(false);
                return arrow;
            }
            @Override public void paintCurrentValueBackground(Graphics g,Rectangle bounds,boolean focus) { }
            @Override protected ComboPopup createPopup() {
                return new BasicComboPopup(comboBox) {
                    private long opened;
                    @Override public void show() { opened = System.nanoTime(); super.show(); }
                    @Override public void paint(Graphics graphics) {
                        Graphics2D g = (Graphics2D)graphics.create();
                        float t = Ocean.motion(StationCombo.this)
                                ? Math.min(1,(System.nanoTime()-opened)/200000000f) : 1;
                        g.setComposite(AlphaComposite.SrcOver.derive(.65f+.35f*t));
                        super.paint(g);
                        g.dispose();
                        if (t<1) repaint(16);
                    }
                };
            }
        });
        setRenderer(new DefaultListCellRenderer() {
            public Component getListCellRendererComponent(JList<?> list,Object value,int index,
                                                           boolean selected,boolean focus) {
                super.getListCellRendererComponent(list,value,index,selected,focus);
                setOpaque(index>=0);
                setBackground(selected ? Ocean.BLUE.darker() : Ocean.SURFACE);
                setForeground(Ocean.TEXT);
                setBorder(BorderFactory.createEmptyBorder(6,6,6,6));
                return this;
            }
        });
    }

    private float focus;
    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        float target = hasFocus() || isPopupVisible() ? 1 : 0;
        focus = Ocean.motion(this) ? focus + Math.max(-.13f,Math.min(.13f,target-focus)) : target;
        g.setColor(Ocean.NAVY);
        g.fillRoundRect(0,0,getWidth(),getHeight(),16,16);
        g.setColor(Ocean.BORDER);
        g.drawRoundRect(0,0,getWidth()-1,getHeight()-1,16,16);
        g.setComposite(AlphaComposite.SrcOver.derive(focus));
        g.setColor(Ocean.CYAN);
        g.drawRoundRect(0,0,getWidth()-1,getHeight()-1,16,16);
        g.dispose();
        super.paintComponent(graphics);
        if (focus!=target) repaint(20);
    }
}
