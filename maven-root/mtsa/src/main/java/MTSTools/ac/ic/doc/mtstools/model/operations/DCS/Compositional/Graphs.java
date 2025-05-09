package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import java.util.*;

/**
 * Represents a weighted edge to a target node of type T.
 */
final class WeightEdge<T> {
    public final T target;
    public final int weight;

    public WeightEdge(final T target, final int weight) {
        this.target = target;
        this.weight = weight;
    }
}

/**
 * Generic weighted graph abstraction.
 */
abstract class WeightedGraph<T> {
    protected final Map<T, List<WeightEdge<T>>> adjList = new HashMap<>();

    /**
     * Ensures a node is present in the adjacency list.
     */
    public void addNode(final T node) {
        adjList.putIfAbsent(node, new ArrayList<>());
    }

    /**
     * Adds a directed weighted edge (to be implemented by subclasses).
     */
    public abstract void addEdge(final T from, final T to, final int weight);

    /**
     * Returns all nodes in the graph.
     */
    public Set<T> getNodes() {
        return Collections.unmodifiableSet(adjList.keySet());
    }

    /**
     * Returns a String representation of the graph.
     */
    public String printGraph() {
        StringBuilder sb = new StringBuilder();
        adjList.forEach((node, edges) -> {
            sb.append("Node ").append(node).append(" -> [");
            edges.forEach(e -> sb.append("{\"target\":\"").append(e.target)
                    .append("\", \"weight\":")
                    .append(e.weight).append("},"));
            sb.append("]\n");
        });
        return sb.toString();
    }
}

/**
 * Directed weighted graph implementation.
 */
class DiWeightGraph<T> extends WeightedGraph<T> {
    @Override
    public void addEdge(final T from, final T to, final int weight) {
        addNode(from);
        addNode(to);
        adjList.get(from).add(new WeightEdge<>(to, weight));
    }
}

/**
 * Undirected weighted graph with fast connected-components.
 */
class WeightGraph<T> extends WeightedGraph<T> {
    @Override
    public void addEdge(final T from, final T to, final int weight) {
        addNode(from);
        addNode(to);
        adjList.get(from).add(new WeightEdge<>(to, weight));
        adjList.get(to).add(new WeightEdge<>(from, weight));
    }

    /**
     * Computes connected components of graph.
     * @return Set of sets, each containing the nodes of one connected component.
     */
    public Set<Set<T>> getConnectedComponents() {
        final Set<T> visited = new HashSet<>(adjList.size());
        final Set<Set<T>> components = new HashSet<>();
        final Deque<T> stack = new ArrayDeque<>(adjList.size());

        for (T start : adjList.keySet()) {
            if (visited.add(start)) {
                final Set<T> component = new HashSet<>();
                stack.push(start);

                while (!stack.isEmpty()) {
                    T node = stack.pop();
                    component.add(node);

                    for (WeightEdge<T> edge : adjList.get(node)) {
                        T nbr = edge.target;
                        if (visited.add(nbr)) {
                            stack.push(nbr);
                        }
                    }
                }
                components.add(component);
            }
        }
        return components;
    }
}


public class Graphs {
}
