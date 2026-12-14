package com.routeplanner;

import java.util.Objects;

/**
 * Immutable directed connection between two stops with a nonnegative travel time in minutes.
 */
public final class Edge {

    private final String id;
    private final String sourceId;
    private final String destinationId;
    private final long travelMinutes;

    /**
     * Creates a validated directed Edge.
     *
     * @param id            stable non-blank edge identifier
     * @param sourceId      non-blank source stop ID
     * @param destinationId non-blank destination stop ID
     * @param travelMinutes nonnegative travel time in minutes (zero is allowed)
     */
    public Edge(String id, String sourceId, String destinationId, long travelMinutes) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Edge ID must not be null or blank.");
        }
        if (sourceId == null || sourceId.isBlank()) {
            throw new IllegalArgumentException("Edge source ID must not be null or blank for edge: " + id);
        }
        if (destinationId == null || destinationId.isBlank()) {
            throw new IllegalArgumentException("Edge destination ID must not be null or blank for edge: " + id);
        }
        String trimmedSource = sourceId.trim();
        String trimmedDestination = destinationId.trim();
        if (trimmedSource.equals(trimmedDestination)) {
            throw new IllegalArgumentException(
                    "Self-link is not allowed: " + trimmedSource + " -> " + trimmedDestination);
        }
        if (travelMinutes < 0) {
            throw new IllegalArgumentException(
                    "Negative travel time (" + travelMinutes + " min) is not allowed for edge: "
                            + trimmedSource + " -> " + trimmedDestination);
        }
        this.id = id.trim();
        this.sourceId = trimmedSource;
        this.destinationId = trimmedDestination;
        this.travelMinutes = travelMinutes;
    }

    public String getId() {
        return id;
    }

    public String getSourceId() {
        return sourceId;
    }

    public String getDestinationId() {
        return destinationId;
    }

    public long getTravelMinutes() {
        return travelMinutes;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Edge)) {
            return false;
        }
        Edge otherEdge = (Edge) other;
        return travelMinutes == otherEdge.travelMinutes
                && id.equals(otherEdge.id)
                && sourceId.equals(otherEdge.sourceId)
                && destinationId.equals(otherEdge.destinationId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, sourceId, destinationId, travelMinutes);
    }

    @Override
    public String toString() {
        return id + " (" + travelMinutes + " min)";
    }
}
