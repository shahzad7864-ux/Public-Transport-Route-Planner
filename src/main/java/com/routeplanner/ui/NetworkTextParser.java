package com.routeplanner.ui;

import com.routeplanner.Edge;
import com.routeplanner.SampleNetwork;
import com.routeplanner.Stop;
import com.routeplanner.TransportGraph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Parses and formats multi-line stop and connection text for the UI network editor,
 * delegating validation to SampleNetwork and TransportGraph.
 */
public final class NetworkTextParser {

    private NetworkTextParser() {
        // Utility class
    }

    /**
     * Parses raw text from the Stops and Connections text areas into a validated TransportGraph.
     */
    public static TransportGraph parse(String stopsText, String connectionsText) {
        List<String> stopLines = splitNonBlankLines(stopsText);
        if (stopLines.isEmpty()) {
            throw new IllegalArgumentException("At least one stop record (ID,Name) is required.");
        }
        List<String> connectionLines = splitNonBlankLines(connectionsText);
        return SampleNetwork.loadFromLines(stopLines, connectionLines);
    }

    /**
     * Serializes an existing TransportGraph into Stops text (ID,Name lines).
     */
    public static String formatStops(TransportGraph graph) {
        StringBuilder sb = new StringBuilder();
        for (Stop stop : graph.getStops()) {
            sb.append(stop.getId()).append(",").append(stop.getName()).append("\n");
        }
        return sb.toString().stripTrailing();
    }

    /**
     * Serializes an existing TransportGraph into Connections text,
     * collapsing symmetric bidirectional pairs into BIDIRECTIONAL lines.
     */
    public static String formatConnections(TransportGraph graph) {
        Map<String, Edge> edgeLookup = new HashMap<>();
        for (Edge edge : graph.getAllEdges()) {
            edgeLookup.put(edge.getSourceId() + "->" + edge.getDestinationId(), edge);
        }

        Set<String> emittedPairs = new HashSet<>();
        StringBuilder sb = new StringBuilder();

        for (Edge edge : graph.getAllEdges()) {
            String src = edge.getSourceId();
            String dst = edge.getDestinationId();
            Edge reverse = edgeLookup.get(dst + "->" + src);

            boolean symmetric = reverse != null && reverse.getTravelMinutes() == edge.getTravelMinutes();
            if (symmetric) {
                String canonical = src.compareTo(dst) < 0 ? src + "--" + dst : dst + "--" + src;
                if (!emittedPairs.add(canonical)) {
                    continue;
                }
                sb.append(src).append(",").append(dst).append(",")
                        .append(edge.getTravelMinutes()).append(",BIDIRECTIONAL\n");
            } else {
                sb.append(src).append(",").append(dst).append(",")
                        .append(edge.getTravelMinutes()).append(",ONE_WAY\n");
            }
        }
        return sb.toString().stripTrailing();
    }

    public static String defaultStopsText() {
        return """
                A,Central Terminal
                B,Market Square
                C,City Hospital
                D,Railway Junction
                E,University Gate""";
    }

    public static String defaultConnectionsText() {
        return """
                A,B,4,BIDIRECTIONAL
                A,C,2,BIDIRECTIONAL
                B,C,1,BIDIRECTIONAL
                B,D,5,BIDIRECTIONAL
                B,E,12,BIDIRECTIONAL
                C,D,8,BIDIRECTIONAL
                D,E,2,BIDIRECTIONAL""";
    }

    public static String isolatedStopPresetStopsText() {
        return defaultStopsText() + "\nF,Isolated Depot";
    }

    public static String oneWayPresetStopsText() {
        return """
                A,Central Terminal
                B,Market Square""";
    }

    public static String oneWayPresetConnectionsText() {
        return "A,B,5,ONE_WAY";
    }

    private static List<String> splitNonBlankLines(String text) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return lines;
        }
        for (String rawLine : text.split("\\R")) {
            String trimmed = rawLine.trim();
            if (!trimmed.isEmpty()) {
                lines.add(trimmed);
            }
        }
        return lines;
    }
}
