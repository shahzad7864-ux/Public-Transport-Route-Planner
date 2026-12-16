package com.routeplanner;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;

/**
 * Validates routing requests and executes BFS, DFS, and Dijkstra queries
 * without mutating the underlying TransportGraph or retaining query state.
 */
public final class RoutePlanner {

    private final TransportGraph graph;

    public record Step(String current, Edge edge, String action, String frontier, Map<String, Long> values,
                       List<String> pending) {
        private Step(String current, Edge edge, String action, String frontier, Map<String,Long> values) {
            this(current,edge,action,frontier,values,List.of());
        }
    }

    private final java.util.function.Consumer<Step> observer;

    public RoutePlanner(TransportGraph graph) {
        this(graph, null);
    }

    public RoutePlanner(TransportGraph graph, java.util.function.Consumer<Step> observer) {
        this.observer = observer;
        this.graph = Objects.requireNonNull(graph, "graph must not be null");
    }

    /**
     * Finds a route with the fewest links using Breadth-First Search (BFS).
     *
     * @param sourceId      starting stop ID
     * @param destinationId target stop ID
     * @return RouteResult with status FOUND or UNREACHABLE
     */
    public RouteResult findFewestLinksRoute(String sourceId, String destinationId) {
        Stop source = graph.getStop(sourceId);
        Stop destination = graph.getStop(destinationId);

        if (source.getId().equals(destination.getId())) {
            if (observer != null) observer.accept(new Step(sourceId, null, "Visit", "[]", Map.of(sourceId, 0L)));
            return RouteResult.found(source, destination, List.of(source), List.of(), 0L, 0);
        }

        Queue<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        Map<String, Edge> predecessorEdge = new HashMap<>();

        visited.add(source.getId());
        queue.add(source.getId());
        Map<String, Long> levels = new HashMap<>();
        if (observer != null) levels.put(sourceId, 0L);

        boolean found = false;
        while (!queue.isEmpty()) {
            String currentId = queue.poll();
            if (observer != null) observer.accept(new Step(currentId, null, "Visit level " + levels.get(currentId), "Queue " + queue, Map.of(),List.copyOf(queue)));
            if (currentId.equals(destination.getId())) {
                found = true;
                break;
            }
            for (Edge edge : graph.getOutgoingEdges(currentId)) {
                String neighborId = edge.getDestinationId();
                if (!visited.contains(neighborId)) {
                    visited.add(neighborId);
                    predecessorEdge.put(neighborId, edge);
                    queue.add(neighborId);
                    if (observer != null) {
                        levels.put(neighborId, levels.get(currentId) + 1);
                        observer.accept(new Step(neighborId, edge, "Discover level " + levels.get(neighborId), "Queue " + queue, Map.of(),List.copyOf(queue)));
                    }
                }
            }
        }

        if (!found) {
            return RouteResult.unreachable(source, destination, 0);
        }
        return reconstructRoute(source, destination, predecessorEdge, 0);
    }

    /**
     * Explores all stops reachable from sourceId using an explicit-stack DFS
     * and checks whether destinationId is among them.
     *
     * @param sourceId      starting stop ID
     * @param destinationId target stop ID to check for reachability
     * @return ReachabilityResult containing reachable stops, exploration order, and destination flag
     */
    public ReachabilityResult findReachableStops(String sourceId, String destinationId) {
        Stop source = graph.getStop(sourceId);
        Stop destination = graph.getStop(destinationId);

        Deque<String> stack = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        Set<Stop> reachableStops = new LinkedHashSet<>();
        List<Stop> explorationOrder = new ArrayList<>();

        visited.add(source.getId());
        stack.push(source.getId());
        Map<String, Edge> parents = new HashMap<>();
        Deque<String> branch = new ArrayDeque<>();

        while (!stack.isEmpty()) {
            String currentId = stack.pop();
            if (observer != null) {
                Edge parent = parents.get(currentId);
                while (parent != null && !branch.isEmpty() && !branch.peek().equals(parent.getSourceId())) {
                    observer.accept(new Step(branch.pop(), null, "Backtrack", "Stack " + stack, Map.of(),List.copyOf(stack)));
                }
                branch.push(currentId);
                observer.accept(new Step(currentId, parent, "Visit", "Stack " + stack, Map.of(),List.copyOf(stack)));
            }
            Stop currentStop = graph.getStop(currentId);
            reachableStops.add(currentStop);
            explorationOrder.add(currentStop);

            List<Edge> outgoing = graph.getOutgoingEdges(currentId);
            for (int i = outgoing.size() - 1; i >= 0; i--) {
                String neighborId = outgoing.get(i).getDestinationId();
                if (!visited.contains(neighborId)) {
                    visited.add(neighborId);
                    stack.push(neighborId);
                    if (observer != null) {
                        parents.put(neighborId, outgoing.get(i));
                        observer.accept(new Step(neighborId, null, "Push", "Stack " + stack, Map.of(),List.copyOf(stack)));
                    }
                }
            }
        }

        boolean destinationReachable = reachableStops.contains(destination);
        return new ReachabilityResult(source, destination, destinationReachable, reachableStops, explorationOrder);
    }

    /**
     * Finds a route with the lowest total travel time using Dijkstra's algorithm.
     *
     * @param sourceId      starting stop ID
     * @param destinationId target stop ID
     * @return RouteResult with status FOUND or UNREACHABLE
     */
    public RouteResult findMinimumTimeRoute(String sourceId, String destinationId) {
        Stop source = graph.getStop(sourceId);
        Stop destination = graph.getStop(destinationId);

        if (source.getId().equals(destination.getId())) {
            if (observer != null) observer.accept(new Step(sourceId, null, "Visit", "[]", Map.of(sourceId, 0L)));
            return RouteResult.found(source, destination, List.of(source), List.of(), 0L, 0);
        }

        Map<String, Long> bestMinutes = new HashMap<>();
        Map<String, Edge> predecessorEdge = new HashMap<>();
        PriorityQueue<DijkstraNode> pq = new PriorityQueue<>(
                Comparator.comparingLong(DijkstraNode::minutes)
                        .thenComparing(DijkstraNode::stopId));

        bestMinutes.put(source.getId(), 0L);
        pq.add(new DijkstraNode(source.getId(), 0L));

        int staleEntriesSkipped = 0;
        boolean found = false;

        while (!pq.isEmpty()) {
            DijkstraNode current = pq.poll();
            Long currentBest = bestMinutes.get(current.stopId());
            if (currentBest == null || current.minutes() > currentBest) {
                staleEntriesSkipped++;
                continue;
            }
            if (observer != null) observer.accept(new Step(current.stopId(), null, "Settle", frontier(pq), Map.copyOf(bestMinutes)));
            if (current.stopId().equals(destination.getId())) {
                found = true;
                break;
            }

            for (Edge edge : graph.getOutgoingEdges(current.stopId())) {
                long candidateMinutes;
                try {
                    candidateMinutes = Math.addExact(current.minutes(), edge.getTravelMinutes());
                } catch (ArithmeticException ex) {
                    throw new ArithmeticException(
                            "Travel time overflow while evaluating connection " + edge.getId()
                                    + " (" + current.minutes() + " + " + edge.getTravelMinutes() + ").");
                }

                String neighborId = edge.getDestinationId();
                Long neighborBest = bestMinutes.get(neighborId);
                if (neighborBest == null || candidateMinutes < neighborBest) {
                    bestMinutes.put(neighborId, candidateMinutes);
                    predecessorEdge.put(neighborId, edge);
                    pq.add(new DijkstraNode(neighborId, candidateMinutes));
                    if (observer != null) observer.accept(new Step(neighborId, edge, "Relax", frontier(pq), Map.copyOf(bestMinutes)));
                }
            }
        }

        if (!found) {
            return RouteResult.unreachable(source, destination, staleEntriesSkipped);
        }
        return reconstructRoute(source, destination, predecessorEdge, staleEntriesSkipped);
    }

    /**
     * Reconstructs and validates a route from predecessor edges for BFS and Dijkstra.
     */
    private RouteResult reconstructRoute(
            Stop source,
            Stop destination,
            Map<String, Edge> predecessorEdge,
            int staleEntriesSkipped) {

        if (!predecessorEdge.containsKey(destination.getId())) {
            return RouteResult.unreachable(source, destination, staleEntriesSkipped);
        }

        List<Edge> reversedEdges = new ArrayList<>();
        Set<String> visitedInBacktrack = new HashSet<>();
        String currentId = destination.getId();

        while (!currentId.equals(source.getId())) {
            if (!visitedInBacktrack.add(currentId)) {
                throw new IllegalStateException(
                        "Cycle detected during route reconstruction at stop '" + currentId + "'.");
            }
            Edge edge = predecessorEdge.get(currentId);
            if (edge == null) {
                throw new IllegalStateException(
                        "Missing predecessor edge for stop '" + currentId + "' during route reconstruction.");
            }
            if (!edge.getDestinationId().equals(currentId)) {
                throw new IllegalStateException(
                        "Predecessor edge '" + edge.getId() + "' does not point to '" + currentId + "'.");
            }
            if (!graph.getOutgoingEdges(edge.getSourceId()).contains(edge)) {
                throw new IllegalStateException(
                        "Selected edge '" + edge.getId() + "' is not a member of the transport graph.");
            }
            reversedEdges.add(edge);
            currentId = edge.getSourceId();
        }

        Collections.reverse(reversedEdges);

        List<Stop> orderedStops = new ArrayList<>(reversedEdges.size() + 1);
        orderedStops.add(source);
        String expectedSourceId = source.getId();
        long totalMinutes = 0L;

        for (Edge edge : reversedEdges) {
            if (!edge.getSourceId().equals(expectedSourceId)) {
                throw new IllegalStateException(
                        "Discontinuous route: expected edge starting at '" + expectedSourceId
                                + "', found '" + edge.getId() + "'.");
            }
            orderedStops.add(graph.getStop(edge.getDestinationId()));
            totalMinutes = Math.addExact(totalMinutes, edge.getTravelMinutes());
            expectedSourceId = edge.getDestinationId();
        }

        if (!expectedSourceId.equals(destination.getId())) {
            throw new IllegalStateException(
                    "Reconstructed route does not end at destination '" + destination.getId() + "'.");
        }

        return RouteResult.found(
                source,
                destination,
                orderedStops,
                reversedEdges,
                totalMinutes,
                staleEntriesSkipped);
    }

    private static String frontier(PriorityQueue<DijkstraNode> queue) {
        return "Priority queue " + queue.stream().sorted(queue.comparator())
                .map(node -> node.stopId() + "=" + node.minutes()).toList();
    }

    private record DijkstraNode(String stopId, long minutes) {
    }
}
