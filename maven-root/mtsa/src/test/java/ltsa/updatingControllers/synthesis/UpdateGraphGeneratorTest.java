package ltsa.updatingControllers.synthesis;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.Test;
import org.mockito.Mockito;
import org.testng.Assert;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;

import MTSTools.ac.ic.doc.mtstools.model.impl.ControllerUpdateMTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.updatingControllers.UpdateConstants;
import ltsa.updatingControllers.structures.graph.UpdateGraph;
import ltsa.updatingControllers.structures.graph.UpdateNode;
import ltsa.updatingControllers.structures.graph.UpdateTransition;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyLong;
import static org.mockito.Matchers.anySet;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

public class UpdateGraphGeneratorTest {

	UpdateGraphGenerator generator = spy(new UpdateGraphGenerator());

	@Test
	public void mapUpdateControllers_shouldFillAllMappings() {
		UpdateGraph updateGraph = setUpGraphTest();
		generator.mapUpdateControllers(updateGraph);

		Collection<UpdateTransition> allEdges = updateGraph.getEdges();
		for (UpdateTransition edge : allEdges) {
			UpdateNode dest = updateGraph.getDest(edge);
			Collection<UpdateTransition> outEdges = updateGraph.getOutEdges(dest);
			Assert.assertTrue(outEdges.stream().allMatch(e -> edge.getMapping(e) != null));
			Stream<UpdateTransition> notAdjacentEdges = allEdges.stream().filter(e -> !outEdges.contains(e));
			Assert.assertTrue(notAdjacentEdges.allMatch(e -> edge.getMapping(e) == null));
		}
	}

	@Test
	public void mapAllStatesByTrace_shouldMapAllUpdateFinishedStates() {
		MTSImpl<Integer, String> from = new MTSImpl(0);
		MTSImpl<Integer, String> to = new MTSImpl(0);

		setUpMts(from, to);

		HashSet<Integer> updateNotStartedStates1 = Sets.newHashSet(0, 1, 2);
		HashSet<Integer> updateFinishedStates1 = Sets.newHashSet(7, 8, 9);
		HashSet<Integer> updateNotStartedStates2 = Sets.newHashSet(0, 1, 2, 3);
		HashSet<Integer> updateFinishedStates2 = Sets.newHashSet(7, 8);
		ControllerUpdateMTS<Integer> fromUpdtC = new ControllerUpdateMTS<>(from, 0, updateNotStartedStates1, updateFinishedStates1);
		ControllerUpdateMTS<Integer> toUpdtC = new ControllerUpdateMTS<>(to, 0, updateNotStartedStates2, updateFinishedStates2);

		StateMapping<Integer> map = generator.mapReachableStatesByTrace(fromUpdtC, Sets.newHashSet(7), toUpdtC, toUpdtC.getInitialState());
		assertEquals(Sets.newHashSet(0, 3), map.getAllMappedTo(7));
		assertEquals(Sets.newHashSet(1), map.getAllMappedTo(8));
		assertEquals(Sets.newHashSet(2), map.getAllMappedTo(9));
		assertEquals(map.getAllMapped(), updateFinishedStates1);
		assertTrue(updateNotStartedStates2.containsAll(
				map.getAllMapped().stream().map(k -> map.getAllMappedTo(k)).flatMap(s -> s.stream()).collect(Collectors.toSet())));
	}

	private UpdateGraph setUpGraphTest() {
		UpdateGraph updateGraph = mock(UpdateGraph.class);
		UpdateNode initialNode = mock(UpdateNode.class);
		ArrayList<UpdateTransition>[] edgesFromNode = new ArrayList[6];

		UpdateTransition zeroOne = mock(UpdateTransition.class);
		UpdateTransition zeroTwo = mock(UpdateTransition.class);
		UpdateTransition oneThree = mock(UpdateTransition.class);
		UpdateTransition twoFour = mock(UpdateTransition.class);
		UpdateTransition twoZero = mock(UpdateTransition.class);
		UpdateTransition fourFive = mock(UpdateTransition.class);

		UpdateNode node1 = mock(UpdateNode.class);
		UpdateNode node2 = mock(UpdateNode.class);
		UpdateNode node3 = mock(UpdateNode.class);
		UpdateNode node4 = mock(UpdateNode.class);
		UpdateNode node5 = mock(UpdateNode.class);

		for (int i = 0; i < edgesFromNode.length; i++) {
			edgesFromNode[i] = new ArrayList<>();
		}

		edgesFromNode[0].add(zeroOne);
		edgesFromNode[0].add(zeroTwo);
		edgesFromNode[1].add(oneThree);
		edgesFromNode[2].add(twoFour);
		edgesFromNode[2].add(twoZero);
		edgesFromNode[4].add(fourFive);

		when(updateGraph.getInitialState()).thenReturn(initialNode);

		when(updateGraph.getOutEdges(Mockito.refEq(initialNode))).thenReturn(edgesFromNode[0]);
		when(updateGraph.getOutEdges(Mockito.refEq(node1))).thenReturn(edgesFromNode[1]);
		when(updateGraph.getOutEdges(Mockito.refEq(node2))).thenReturn(edgesFromNode[2]);
		when(updateGraph.getOutEdges(Mockito.refEq(node3))).thenReturn(edgesFromNode[3]);
		when(updateGraph.getOutEdges(Mockito.refEq(node4))).thenReturn(edgesFromNode[4]);
		when(updateGraph.getOutEdges(Mockito.refEq(node5))).thenReturn(edgesFromNode[5]);

		when(updateGraph.getDest(Mockito.refEq(zeroOne))).thenReturn(node1);
		when(updateGraph.getDest(Mockito.refEq(zeroTwo))).thenReturn(node2);
		when(updateGraph.getDest(Mockito.refEq(oneThree))).thenReturn(node3);
		when(updateGraph.getDest(Mockito.refEq(twoFour))).thenReturn(node4);
		when(updateGraph.getDest(Mockito.refEq(twoZero))).thenReturn(initialNode);
		when(updateGraph.getDest(Mockito.refEq(fourFive))).thenReturn(node5);

		for (int i = 0; i < edgesFromNode.length; i++) {
			for (UpdateTransition updateTransition : edgesFromNode[i]) {
				doReturn(mock(ControllerUpdateMTS.class)).when(updateTransition).getUpdateController();
			}
		}

		StateMapping<Integer> map = new StateMapping<>();
		doReturn(map).when(generator).mapReachableStatesByTrace(any(ControllerUpdateMTS.class), anySet(), any(ControllerUpdateMTS.class), anyLong());
		doReturn(Sets.newHashSet(99l)).when(generator).<Set<Long>>guessSecondInitialState(any(ControllerUpdateMTS.class));
		return updateGraph;
	}

	private void setUpMts(MTSImpl<Integer, String> from, MTSImpl<Integer, String> to) {
		List<String> actions = Lists.newArrayList("1", "2", "3");
		List<String> actions2 = Lists.newArrayList("a", "b", "c", "d");
		List<Integer> statesFrom = Lists.newArrayList(0, 1, 2, 3, 4, 5, 6, 7, 8, 9);
		List<Integer> statesTo = Lists.newArrayList(0, 1, 2, 3, 4, 5, 6, 7, 8);

		actions.stream().forEach(a -> from.addAction(a));
		actions2.stream().forEach(a -> from.addAction(a));
		UpdateConstants.UPDATE_ACTIONS.stream().forEach(a -> from.addAction(a));
		statesFrom.stream().forEach(s -> from.addState(s));

		from.addRequired(0, actions.get(0), 1);
		from.addRequired(1, actions.get(1), 2);
		from.addRequired(2, actions.get(2), 0);
		from.addRequired(0, UpdateConstants.BEGIN_UPDATE, 4);
		from.addRequired(1, UpdateConstants.BEGIN_UPDATE, 4);
		from.addRequired(2, UpdateConstants.BEGIN_UPDATE, 4);
		from.addRequired(3, UpdateConstants.BEGIN_UPDATE, 4);
		from.addRequired(4, UpdateConstants.STOP_OLD_SPEC, 5);
		from.addRequired(5, UpdateConstants.RECONFIGURE, 6);
		from.addRequired(6, UpdateConstants.START_NEW_SPEC, 7);
		from.addRequired(7, actions2.get(0), 8);
		from.addRequired(8, actions2.get(1), 9);
		from.addRequired(9, actions2.get(2), 7);
		from.addRequired(9, actions2.get(3), 8);

		actions.stream().forEach(a -> to.addAction(a));
		actions2.stream().forEach(a -> to.addAction(a));
		UpdateConstants.UPDATE_ACTIONS.stream().forEach(a -> to.addAction(a));
		statesTo.stream().forEach(s -> to.addState(s));

		to.addRequired(0, actions2.get(0), 1);
		to.addRequired(1, actions2.get(1), 2);
		to.addRequired(2, actions2.get(2), 3);
		to.addRequired(3, actions2.get(0), 1);
		to.addRequired(2, actions2.get(3), 1);
		to.addRequired(0, UpdateConstants.BEGIN_UPDATE, 4);
		to.addRequired(1, UpdateConstants.BEGIN_UPDATE, 4);
		to.addRequired(2, UpdateConstants.BEGIN_UPDATE, 4);
		to.addRequired(3, UpdateConstants.BEGIN_UPDATE, 4);
		to.addRequired(4, UpdateConstants.STOP_OLD_SPEC, 5);
		to.addRequired(5, UpdateConstants.RECONFIGURE, 6);
		to.addRequired(6, UpdateConstants.START_NEW_SPEC, 7);
		to.addRequired(7, actions.get(0), 8);
		to.addRequired(8, actions.get(2), 7);
	}
}
