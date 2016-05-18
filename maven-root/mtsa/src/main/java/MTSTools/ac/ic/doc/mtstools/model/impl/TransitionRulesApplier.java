package MTSTools.ac.ic.doc.mtstools.model.impl;

import java.util.List;
import java.util.Vector;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;

public interface TransitionRulesApplier {

	TransitionType applyCompositionRules(Pair<Long, TransitionType> transitionOnActualAction,
										 Pair<Vector<Long>, TransitionType> acumulatedState);

	TransitionType applyCompositionRules(TransitionType transitionType);
	
	<State, Action> boolean composableModels(List<MTS<State, Action>> mtss);
	<State, Action> boolean composableStates(List<MTS<State, Action>> mtss, CompositionState state);
	<State, Action> void cleanUp(MTS<State, Action> mts);
}