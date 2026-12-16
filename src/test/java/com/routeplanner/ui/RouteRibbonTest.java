package com.routeplanner.ui;

import com.routeplanner.RoutePlanner;
import com.routeplanner.SampleNetwork;
import java.awt.Point;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RouteRibbonTest {
    @Test void unequalEdgesKeepRouteColorAndOffsetsAfterResizing() {
        var route=new RoutePlanner(SampleNetwork.createDefaultGraph()).findFewestLinksRoute("A","E");
        var ribbon=new RouteRibbon();
        ribbon.set(route.getSelectedEdges());
        var points=Map.of("A",new Point(0,0),"B",new Point(100,0),"E",new Point(100,200));
        var segments=ribbon.layout(points,10,DashboardTheme.OCEAN);
        assertEquals(2,segments.size());
        assertEquals(80,segments.get(1).offset());
        assertEquals(DashboardTheme.OCEAN.right(),segments.get(0).badge());
        assertEquals(DashboardTheme.OCEAN.right(),segments.get(1).badge());
        var resized=Map.of("A",new Point(0,0),"B",new Point(200,0),"E",new Point(200,200));
        assertEquals(180,ribbon.layout(resized,10,DashboardTheme.OCEAN).get(1).offset());
    }
}
