package com.routeplanner.ui;

import com.routeplanner.Edge;
import com.routeplanner.ReachabilityResult;
import com.routeplanner.RoutePlanner;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;

/** Recover the DFS tree branch from the observer's actual visit events. */
final class DfsDiscovery {
    static List<Edge> path(List<RoutePlanner.Step> steps, ReachabilityResult result) {
        if (!result.isDestinationReachable()) return List.of();
        var parents=new HashMap<String,Edge>();
        for (var step:steps)
            if (step.action().equals("Visit") && step.edge()!=null) parents.put(step.current(),step.edge());
        var branch=new ArrayDeque<Edge>();
        String stop=result.getDestinationStop().getId();
        while (!stop.equals(result.getSourceStop().getId())) {
            Edge parent=parents.get(stop);
            if (parent==null) return List.of();
            branch.addFirst(parent);
            stop=parent.getSourceId();
        }
        return List.copyOf(branch);
    }
}
