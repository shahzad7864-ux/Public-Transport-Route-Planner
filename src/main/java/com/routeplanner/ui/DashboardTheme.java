package com.routeplanner.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.prefs.Preferences;
import javax.swing.*;

enum DashboardTheme {
    OCEAN("Ocean Glass"), LAGOON("Deep Lagoon");

    static final Color BASE=c(0x071426), GLASS=c(0x132B46), GLASS_ALT=c(0x0F2038),
            INPUT=c(0x0F2038), TEXT=c(0xF8FAFC), SECONDARY_TEXT=c(0x94A3B8),
            MUTED=c(0x94A3B8), BLUE_ACCENT=c(0x3B82F6), EMERALD=c(0x10B981),
            TURQUOISE=c(0x22D3EE), SUCCESS=EMERALD, ERROR=c(0xDC3545),
            VIOLET=c(0x818CF8), MINT=c(0xD4FFEF), ICY=TEXT, GRAPHITE=BASE,
            DEEP_EMERALD=c(0x0F4841), DEEP_BLUE=c(0x193767), PALE_MINT=MINT;
    private final String title;
    DashboardTheme(String title) { this.title=title; }
    public String toString() { return title; }

    static Color c(int rgb) { return new Color(rgb); }
    static Color alpha(Color color,int opacity) {
        return new Color(color.getRed(),color.getGreen(),color.getBlue(),opacity);
    }
    static Color mix(Color a,Color b,double t) {
        return new Color((int)Math.round(a.getRed()+(b.getRed()-a.getRed())*t),
                (int)Math.round(a.getGreen()+(b.getGreen()-a.getGreen())*t),
                (int)Math.round(a.getBlue()+(b.getBlue()-a.getBlue())*t));
    }
    static DashboardTheme of(Component component) {
        JRootPane root=SwingUtilities.getRootPane(component);
        return root!=null && root.getClientProperty("theme") instanceof DashboardTheme theme ? theme : OCEAN;
    }
    static DashboardTheme saved() {
        String value=Preferences.userNodeForPackage(GuiMain.class).get("theme",OCEAN.name());
        for (var theme:values()) if (theme.name().equals(value)) return theme;
        return OCEAN;
    }
    void save() { Preferences.userNodeForPackage(GuiMain.class).put("theme",name()); }
    Color base() { return this==LAGOON ? c(0x072129) : c(0x071426); }
    Color surface() { return this==LAGOON ? c(0x113B40) : c(0x132B46); }
    Color left() { return this==LAGOON ? c(0x22D3EE) : c(0x3B82F6); }
    Color right() { return EMERALD; }
    Paint border(int width,int opacity) {
        return new LinearGradientPaint(0,0,Math.max(1,width),0,new float[]{0,.5f,1},
                new Color[]{alpha(left(),opacity),alpha(TEXT,38),alpha(right(),opacity)});
    }

    // Rasterize the soft lights once. Placement and breathing use inexpensive image transforms.
    private BufferedImage[] lights;
    void atmosphere(Graphics2D g,int w,int h,boolean motion) {
        if (lights==null) {
            Color[] colors={left(),right(),TURQUOISE};
            lights=new BufferedImage[3];
            for (int i=0;i<3;i++) {
                lights[i]=new BufferedImage(192,192,BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D glow=lights[i].createGraphics();
                glow.setPaint(new RadialGradientPaint(96,96,96,new float[]{0,1},
                        new Color[]{alpha(colors[i],i==2 ? 26 : 62),alpha(colors[i],0)}));
                glow.fillRect(0,0,192,192);
                glow.dispose();
            }
        }
        double t=motion ? System.nanoTime()/1e9*2*Math.PI : 0;
        g.setColor(base());
        g.fillRect(0,0,w,h);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        light(g,0,w*.06+30*Math.sin(t/29),h*.04+18*Math.sin(t/29),550);
        light(g,1,w*.95,h*.94+35*Math.sin(t/33),600);
        light(g,2,w*.51,h*.48,500+18*Math.sin(t/24));
    }
    private void light(Graphics2D g,int i,double x,double y,double radius) {
        g.drawImage(lights[i],(int)(x-radius),(int)(y-radius),(int)(2*radius),(int)(2*radius),null);
    }
}
