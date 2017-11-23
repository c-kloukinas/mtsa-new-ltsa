package MTSTools.ac.ic.doc.mtstools.utils;

import java.util.Collection;

import org.junit.Assert;
import org.junit.Test;

import MTSTools.ac.ic.doc.mtstools.model.GraphWithInitialNode;

public class GraphUtilsTest {

	@Test
	public void getNotReachableStates_connectedGraph_shouldReturnEmptyList() {
		GraphWithInitialNode<Integer, String> connected = generateGraph(1, new Integer[] {1, 2, 1}, new String[] {"a", "b", "c"}, new Integer[] {2, 3, 4});
		Collection<Integer> notReachableStates = GraphUtils.getNotReachableStates(connected);
		Assert.assertTrue(notReachableStates.isEmpty());
	}

	@Test
	public void getNotReachableStates_notConnectedGraph_shouldReturnNotReachableStates() {
		GraphWithInitialNode<Integer, Byte> connected = generateGraph(1, new Integer[] {1, 2, 4, 5}, new Byte[] {11, 12, 13, 14},
			new Integer[] {2, 3, 5, 3});
		Collection<Integer> notReachableStates = GraphUtils.getNotReachableStates(connected);
		Assert.assertThat(notReachableStates, org.hamcrest.CoreMatchers.hasItems(4, 5));
	}

	private <V, E> GraphWithInitialNode<V, E> generateGraph(V initialNode, V[] nodes1, E[] edges, V[] nodes2) {
		GraphWithInitialNode<V, E> graph = new GraphWithInitialNode<>();
		graph.setInitialState(initialNode);
		for (int i = 0; i < nodes1.length; i++) {
			V v = nodes1[i];
			V w = nodes2[i];
			graph.addVertex(v);
			graph.addVertex(w);
			graph.addEdge(edges[i], v, w);
		}
		return graph;
	}
}