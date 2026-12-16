package com.routeplanner.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import static com.routeplanner.ui.DashboardTheme.alpha;

final class GlowRenderer {
    private static final Map<Color,BufferedImage> halos=new HashMap<>();
    static void halo(Graphics2D g,int x,int y,int radius,Color color,float intensity) {
        BufferedImage image=halos.computeIfAbsent(color,GlowRenderer::rasterize);
        int size=radius+18;
        Composite saved=g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(intensity));
        g.drawImage(image,x-size,y-size,size*2,size*2,null);
        g.setComposite(saved);
    }
    private static BufferedImage rasterize(Color color) {
        BufferedImage image=new BufferedImage(128,128,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=image.createGraphics();
        g.setPaint(new RadialGradientPaint(64,64,64,new float[]{0,.66f,.76f,1},
                new Color[]{alpha(color,0),color,alpha(color,98),alpha(color,0)}));
        g.fillRect(0,0,128,128);
        g.dispose();
        return image;
    }
}
