package com.routeplanner;

import java.util.Objects;

/**
 * Immutable representation of a public transport stop.
 */
public final class Stop {

    private final String id;
    private final String name;

    /**
     * Creates a validated Stop.
     *
     * @param id   unique non-blank stop identifier
     * @param name non-blank human-readable stop name
     */
    public Stop(String id, String name) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Stop ID must not be null or blank.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Stop name must not be null or blank for stop ID: " + id);
        }
        this.id = id.trim();
        this.name = name.trim();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Stop)) {
            return false;
        }
        Stop otherStop = (Stop) other;
        return id.equals(otherStop.id) && name.equals(otherStop.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name);
    }

    @Override
    public String toString() {
        return id + " (" + name + ")";
    }
}
