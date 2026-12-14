package com.routeplanner;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Unmodifiable transport network owning stops and outgoing adjacency lists.
 * Outgoing neighbours for every stop are kept in ascending stop-ID order.
 */
public final class TransportGraph {

    private final Map<String, Stop> stops;
    private final Map<String, List<Edge>> adjacencyLists;
    private final int directedEdgeCount;

    private TransportGraph(Map<String, Stop> stops, Map<String, List<Edge>> adjacencyLists, int directedEdgeCount) {
        this.stops = stops;
        this.adjacencyLists = adjacencyLists;
        this.directedEdgeCount = directedEdgeCount;
    }

    /**
     * Creates a new builder for constructing a validated TransportGraph.
     *
     * @return a fresh Builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    public boolean hasStop(String stopId) {
        if (stopId == null || stopId.isBlank()) {
            return false;
        }
        return stops.containsKey(stopId.trim());
    }

    public Stop getStop(String stopId) {
        if (stopId == null || stopId.isBlank()) {
            throw new IllegalArgumentException("Stop ID must not be null or blank.");
        }
        String trimmed = stopId.trim();
        Stop stop = stops.get(trimmed);
        if (stop == null) {
            throw new IllegalArgumentException("Unknown stop ID: '" + trimmed + "'.");
        }
        return stop;
    }

    public Collection<Stop> getStops() {
        return Collections.unmodifiableCollection(stops.values());
    }

    public int getStopCount() {
        return stops.size();
    }

    public int getDirectedEdgeCount() {
        return directedEdgeCount;
    }

    /**
     * Returns an unmodifiable list of outgoing edges from the given stop,
     * ordered by destination stop ID ascending.
     *
     * @param stopId valid stop ID in this graph
     * @return unmodifiable list of outgoing edges
     */
    public List<Edge> getOutgoingEdges(String stopId) {
        Stop stop = getStop(stopId);
        return adjacencyLists.get(stop.getId());
    }

    /**
     * Returns all directed edges stored in this graph in deterministic stop-ID order.
     *
     * @return unmodifiable list of all directed edges
     */
    public List<Edge> getAllEdges() {
        List<Edge> allEdges = new ArrayList<>(directedEdgeCount);
        for (List<Edge> edges : adjacencyLists.values()) {
            allEdges.addAll(edges);
        }
        return Collections.unmodifiableList(allEdges);
    }

    /**
     * Validates and builds a TransportGraph atomically.
     * Stops must be added before edges. Any validation failure invalidates the builder
     * so a partially loaded graph can never be built or queried.
     */
    public static final class Builder {

        private final Map<String, Stop> stops = new TreeMap<>();
        private final Map<String, List<Edge>> outgoingByStop = new TreeMap<>();
        private boolean edgesStarted = false;
        private boolean invalidated = false;
        private String failureReason = null;

        private void ensureUsable() {
            if (invalidated) {
                throw new IllegalStateException(
                        "Graph loading previously failed and cannot continue: " + failureReason);
            }
        }

        private RuntimeException fail(String message) {
            this.invalidated = true;
            this.failureReason = message;
            return new IllegalArgumentException(message);
        }

        /**
         * Adds a stop before any edges are added.
         *
         * @param id   unique non-blank stop ID
         * @param name non-blank stop display name
         * @return this builder
         */
        public Builder addStop(String id, String name) {
            ensureUsable();
            if (edgesStarted) {
                throw fail("Stops must be loaded before edges. Offending stop record: '" + id + "'.");
            }
            Stop stop;
            try {
                stop = new Stop(id, name);
            } catch (IllegalArgumentException ex) {
                throw fail("Invalid stop record (" + id + ", " + name + "): " + ex.getMessage());
            }
            if (stops.containsKey(stop.getId())) {
                throw fail("Duplicate stop ID '" + stop.getId() + "' in stop record (" + id + ", " + name + ").");
            }
            stops.put(stop.getId(), stop);
            outgoingByStop.put(stop.getId(), new ArrayList<>());
            return this;
        }

        /**
         * Adds a single directed connection from sourceId to destinationId.
         *
         * @param sourceId      existing source stop ID
         * @param destinationId existing destination stop ID
         * @param travelMinutes nonnegative travel time in minutes
         * @return this builder
         */
        public Builder addDirectedConnection(String sourceId, String destinationId, long travelMinutes) {
            ensureUsable();
            edgesStarted = true;

            String recordLabel = "'" + sourceId + " -> " + destinationId + " (" + travelMinutes + " min)'";
            if (sourceId == null || sourceId.isBlank() || destinationId == null || destinationId.isBlank()) {
                throw fail("Malformed connection record " + recordLabel + ": endpoint IDs must not be blank.");
            }
            String src = sourceId.trim();
            String dst = destinationId.trim();

            if (!stops.containsKey(src)) {
                throw fail("Unknown source stop '" + src + "' in connection record " + recordLabel + ".");
            }
            if (!stops.containsKey(dst)) {
                throw fail("Unknown destination stop '" + dst + "' in connection record " + recordLabel + ".");
            }
            if (src.equals(dst)) {
                throw fail("Self-link is not allowed in connection record " + recordLabel + ".");
            }
            if (travelMinutes < 0) {
                throw fail("Negative travel time is not allowed in connection record " + recordLabel + ".");
            }

            List<Edge> outgoing = outgoingByStop.get(src);
            for (Edge existing : outgoing) {
                if (existing.getDestinationId().equals(dst)) {
                    throw fail("Duplicate directed connection '" + src + " -> " + dst
                            + "' in connection record " + recordLabel + ".");
                }
            }

            String edgeId = src + "->" + dst;
            Edge edge = new Edge(edgeId, src, dst, travelMinutes);
            outgoing.add(edge);
            return this;
        }

        /**
         * Adds a bidirectional connection as two directed edges with equal travel time.
         *
         * @param stopAId       first stop ID
         * @param stopBId       second stop ID
         * @param travelMinutes nonnegative travel time in minutes
         * @return this builder
         */
        public Builder addBidirectionalConnection(String stopAId, String stopBId, long travelMinutes) {
            addDirectedConnection(stopAId, stopBId, travelMinutes);
            addDirectedConnection(stopBId, stopAId, travelMinutes);
            return this;
        }

        /**
         * Finalizes and returns an unmodifiable TransportGraph.
         *
         * @return validated TransportGraph
         */
        public TransportGraph build() {
            ensureUsable();

            Map<String, Stop> frozenStops = Collections.unmodifiableMap(new LinkedHashMap<>(stops));
            Map<String, List<Edge>> frozenAdjacency = new LinkedHashMap<>();
            int edgeCount = 0;

            for (Map.Entry<String, List<Edge>> entry : outgoingByStop.entrySet()) {
                List<Edge> sortedEdges = new ArrayList<>(entry.getValue());
                sortedEdges.sort(Comparator.comparing(Edge::getDestinationId));
                edgeCount += sortedEdges.size();
                frozenAdjacency.put(entry.getKey(), Collections.unmodifiableList(sortedEdges));
            }

            return new TransportGraph(
                    frozenStops,
                    Collections.unmodifiableMap(frozenAdjacency),
                    edgeCount);
        }
    }
}
