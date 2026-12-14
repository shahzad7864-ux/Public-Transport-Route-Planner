package com.routeplanner.ui;

import com.routeplanner.Stop;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes 2D canvas coordinates for transport stops.
 * Uses a balanced preset layout for the default A-E network (with optional F)
 * and falls back to an evenly spaced circular layout for custom datasets.
 */
public final class StopLayout {

    private static final Map<String, double[]> SAMPLE_NORMALIZED_POSITIONS = Map.of(
            "A", new double[]{0.14, 0.50},
            "C", new double[]{0.42, 0.20},
            "B", new double[]{0.42, 0.78},
            "D", new double[]{0.70, 0.26},
            "E", new double[]{0.86, 0.66},
            "F", new double[]{0.86, 0.20}
    );

    private StopLayout() {
        // Utility class
    }

    /**
     * Computes pixel coordinates for each stop within the given canvas bounds.
     *
     * @param stops   stops to position
     * @param width   canvas width in pixels
     * @param height  canvas height in pixels
     * @param padding minimum margin around the perimeter in pixels
     * @return unmodifiable map from stop ID to Point
     */
    public static Map<String, Point> computePositions(
            Collection<Stop> stops,
            int width,
            int height,
            int padding) {

        if (stops == null || stops.isEmpty()) {
            return Collections.emptyMap();
        }

        int safeWidth = Math.max(width, padding * 2 + 100);
        int safeHeight = Math.max(height, padding * 2 + 100);
        int usableWidth = safeWidth - (padding * 2);
        int usableHeight = safeHeight - (padding * 2);

        boolean allMatchPreset = true;
        for (Stop stop : stops) {
            if (!SAMPLE_NORMALIZED_POSITIONS.containsKey(stop.getId())) {
                allMatchPreset = false;
                break;
            }
        }

        Map<String, Point> positions = new LinkedHashMap<>();
        if (allMatchPreset) {
            for (Stop stop : stops) {
                double[] coords = SAMPLE_NORMALIZED_POSITIONS.get(stop.getId());
                int x = padding + (int) Math.round(coords[0] * usableWidth);
                int y = padding + (int) Math.round(coords[1] * usableHeight);
                positions.put(stop.getId(), new Point(x, y));
            }
            return Collections.unmodifiableMap(positions);
        }

        List<Stop> stopList = new ArrayList<>(stops);
        int count = stopList.size();
        double centerX = safeWidth / 2.0;
        double centerY = safeHeight / 2.0;
        double radiusX = Math.max(40.0, usableWidth / 2.0);
        double radiusY = Math.max(40.0, usableHeight / 2.0);

        for (int i = 0; i < count; i++) {
            double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i) / count;
            int x = (int) Math.round(centerX + radiusX * Math.cos(angle));
            int y = (int) Math.round(centerY + radiusY * Math.sin(angle));
            positions.put(stopList.get(i).getId(), new Point(x, y));
        }

        return Collections.unmodifiableMap(positions);
    }
}
