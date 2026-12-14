package com.routeplanner;

import java.util.List;

/**
 * Loads the bundled sample transport network and parses structured stop/connection records.
 */
public final class SampleNetwork {

    private SampleNetwork() {
        // Utility class
    }

    /**
     * Loads the exact five-stop, seven-bidirectional-connection (14 directed edges) sample network.
     *
     * @return validated TransportGraph for the sample dataset
     */
    public static TransportGraph createDefaultGraph() {
        return TransportGraph.builder()
                .addStop("A", "Central Terminal")
                .addStop("B", "Market Square")
                .addStop("C", "City Hospital")
                .addStop("D", "Railway Junction")
                .addStop("E", "University Gate")
                .addBidirectionalConnection("A", "B", 4)
                .addBidirectionalConnection("A", "C", 2)
                .addBidirectionalConnection("B", "C", 1)
                .addBidirectionalConnection("B", "D", 5)
                .addBidirectionalConnection("B", "E", 12)
                .addBidirectionalConnection("C", "D", 8)
                .addBidirectionalConnection("D", "E", 2)
                .build();
    }

    /**
     * Parses stop and connection lines into a TransportGraph.
     * Stop format: "ID,Name"
     * Connection format: "SourceID,DestinationID,Minutes,ONE_WAY|BIDIRECTIONAL"
     *
     * @param stopLines       list of stop record strings
     * @param connectionLines list of connection record strings
     * @return validated TransportGraph
     */
    public static TransportGraph loadFromLines(List<String> stopLines, List<String> connectionLines) {
        if (stopLines == null || connectionLines == null) {
            throw new IllegalArgumentException("Stop and connection lists must not be null.");
        }

        TransportGraph.Builder builder = TransportGraph.builder();

        for (int i = 0; i < stopLines.size(); i++) {
            String line = stopLines.get(i);
            if (line == null || line.isBlank()) {
                throw new IllegalArgumentException("Malformed stop record at line " + (i + 1) + ": blank line.");
            }
            String[] parts = line.split(",", -1);
            if (parts.length != 2) {
                throw new IllegalArgumentException(
                        "Malformed stop record at line " + (i + 1) + ": '" + line + "'. Expected 'ID,Name'.");
            }
            builder.addStop(parts[0], parts[1]);
        }

        for (int i = 0; i < connectionLines.size(); i++) {
            String line = connectionLines.get(i);
            if (line == null || line.isBlank()) {
                throw new IllegalArgumentException("Malformed connection record at line " + (i + 1) + ": blank line.");
            }
            String[] parts = line.split(",", -1);
            if (parts.length != 4) {
                throw new IllegalArgumentException(
                        "Malformed connection record at line " + (i + 1) + ": '" + line
                                + "'. Expected 'SourceID,DestinationID,Minutes,ONE_WAY|BIDIRECTIONAL'.");
            }
            long minutes;
            try {
                minutes = Long.parseLong(parts[2].trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(
                        "Malformed travel time at connection line " + (i + 1) + ": '" + line + "'.");
            }
            String mode = parts[3].trim().toUpperCase();
            if ("BIDIRECTIONAL".equals(mode)) {
                builder.addBidirectionalConnection(parts[0], parts[1], minutes);
            } else if ("ONE_WAY".equals(mode)) {
                builder.addDirectedConnection(parts[0], parts[1], minutes);
            } else {
                throw new IllegalArgumentException(
                        "Malformed direction mode at connection line " + (i + 1) + ": '" + line
                                + "'. Expected ONE_WAY or BIDIRECTIONAL.");
            }
        }

        return builder.build();
    }
}
