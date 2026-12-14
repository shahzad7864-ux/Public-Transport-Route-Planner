package com.routeplanner;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable result of a DFS reachability query.
 */
public final class ReachabilityResult {

    private final Stop sourceStop;
    private final Stop destinationStop;
    private final boolean destinationReachable;
    private final Set<Stop> reachableStops;
    private final List<Stop> explorationOrder;

    public ReachabilityResult(
            Stop sourceStop,
            Stop destinationStop,
            boolean destinationReachable,
            Set<Stop> reachableStops,
            List<Stop> explorationOrder) {
        this.sourceStop = Objects.requireNonNull(sourceStop, "sourceStop");
        this.destinationStop = Objects.requireNonNull(destinationStop, "destinationStop");
        this.destinationReachable = destinationReachable;
        this.reachableStops = Collections.unmodifiableSet(new LinkedHashSet<>(reachableStops));
        this.explorationOrder = Collections.unmodifiableList(List.copyOf(explorationOrder));
    }

    public Stop getSourceStop() {
        return sourceStop;
    }

    public Stop getDestinationStop() {
        return destinationStop;
    }

    public boolean isDestinationReachable() {
        return destinationReachable;
    }

    public Set<Stop> getReachableStops() {
        return reachableStops;
    }

    public List<Stop> getExplorationOrder() {
        return explorationOrder;
    }
}
