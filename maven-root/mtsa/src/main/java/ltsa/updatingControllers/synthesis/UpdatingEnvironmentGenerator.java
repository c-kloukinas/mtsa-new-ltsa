package ltsa.updatingControllers.synthesis;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.UpdatingEnvironment;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.LTSOutput;
import ltsa.updatingControllers.UpdateConstants;

import java.util.*;

public class UpdatingEnvironmentGenerator {

    private final MTS<Long, String> oldController;
    private final MTS<Long, String> mapping;
    private final Set<Fluent> fluents;
    private UpdatingEnvironment updEnv;
	private ArrayList<Long> eParallelCStates; // used for relabeling actions
	private Set<Long> oldEnvironmentStates;
    private LTSOutput output;

	public UpdatingEnvironmentGenerator(MTS<Long, String> oldController, MTS<Long, String> mapping, Set<Fluent> updateFluents,
        		LTSOutput output) {

        this.oldController = oldController;
        this.mapping = mapping;
        fluents = updateFluents;
        this.output = output;

        updEnv = new UpdatingEnvironment(oldController);
		eParallelCStates = new ArrayList<Long>(updEnv.getStates());
		oldEnvironmentStates = new HashSet<Long>();

	}

	public void generateEnvironment(Set<String> controllableActions, LTSOutput output) {

        Map<Long, Long> oldEnvToUpdEnv = linkOldStatesWithBeginUpdate();
        completeWithOldEnvironment(oldEnvToUpdEnv);
        // here updEnv is E||C -> E
//		Map<Long, Long> newEnvToUpdEnv = this.linkStatesWithReconfigure(oldEnvToUpdEnv);
//      Map<Long, Long> newEnvToUpdEnv = this.linkStatesWithReconfigure(null);
//		this.completeWithNewEnvironment(newEnvToUpdEnv);
        // here updEnv is E||C -> E -> E'
	}

    /////////////////////////////////// begin update link //////////////////////////////////////////////


    private Map<Long, Long> linkOldStatesWithBeginUpdate() {

        updEnv.addAction(UpdateConstants.BEGIN_UPDATE);
        Map<Long, Long> oldEnvToUpdEnv = new HashMap<Long, Long>();
        addBeginUpdateTransition(updEnv.getInitialState(), oldEnvToUpdEnv, mapping.getInitialState());
        eParallelCStates.add(updEnv.getInitialState());

        // BFS
		Queue<Pair<Long,Long>> toVisit = new LinkedList<Pair<Long,Long>>();
		Pair<Long, Long> firstState = new Pair(new Long(oldController.getInitialState()), new Long(mapping.getInitialState()));
		toVisit.add(firstState);
		ArrayList<Pair<Long, Long>> discovered = new ArrayList<Pair<Long, Long>>();

		while (!toVisit.isEmpty()) {
			Pair<Long, Long> actual = toVisit.remove();
			if (!discovered.contains(actual)) {
				discovered.add(actual);
				for (Pair<String, Long> action_toState : oldController.getTransitions(actual.getFirst(), MTS.TransitionType.REQUIRED)) {
					toVisit.addAll(nextToVisitInParallelComposition(actual, action_toState, oldEnvToUpdEnv));
				}
			}
		}
        return oldEnvToUpdEnv;

    }

	private ArrayList<Pair<Long, Long>> nextToVisitInParallelComposition(Pair<Long, Long> actual, Pair<String, Long> transition, Map<Long, Long> oldEnvToUpdEnv) {

		ArrayList<Pair<Long, Long>> toVisit = new ArrayList<Pair<Long, Long>>();

		for (Pair<String, Long> action_toStateInMapping : mapping.getTransitions(actual.getSecond(), MTS.TransitionType.REQUIRED)) {

			String actionInMapping = action_toStateInMapping.getFirst();
			Long toStateInMapping = action_toStateInMapping.getSecond();

			if (transition.getFirst().equals(actionInMapping)) {

                //action = action.concat(UpdateControllerSolver.label); // rename the actions so as to
				// distinguish from the controllable in the new problem controller
                eParallelCStates.add(transition.getSecond());

                addBeginUpdateTransition(transition.getSecond(), oldEnvToUpdEnv, toStateInMapping);
				toVisit.add(new Pair<Long, Long>(transition.getSecond(), toStateInMapping));
			}
		}

		return toVisit;
	}

	private void addBeginUpdateTransition(Long from, Map<Long,Long> oldEnvToUpdEnv, Long originalOldEnvState) {

        if (oldEnvToUpdEnv.containsKey(originalOldEnvState)) {
            Long toState = oldEnvToUpdEnv.get(originalOldEnvState);
            updEnv.addTransition(from, UpdateConstants.BEGIN_UPDATE, toState);
        } else {
            Long freshState = updEnv.newState();
            updEnv.addState(freshState);
            updEnv.addTransition(from, UpdateConstants.BEGIN_UPDATE, freshState);

            oldEnvToUpdEnv.put(originalOldEnvState, freshState);
            oldEnvironmentStates.add(freshState);
            addStopOldAndStartNewSpecActions(freshState);
        }
    }

	private void completeWithOldEnvironment(Map<Long, Long> oldEnvToUpdEnv) {

        for (Long originalOldEnvState : mapping.getStates()) {

            for (Pair<String, Long> action_toState : mapping.getTransitions(originalOldEnvState, MTS.TransitionType.REQUIRED)) {

                if (oldEnvToUpdEnv.containsKey(originalOldEnvState)) {

                    Long updEnvState = oldEnvToUpdEnv.get(originalOldEnvState);
                    Set<Long> freshState = addTransitionCreatingNewStates(action_toState, updEnvState, oldEnvToUpdEnv);
                    oldEnvironmentStates.addAll(freshState);
                    addStopOldAndStartNewSpecActions(freshState);
                } else {

                    Long freshUpdEnvState = addState(originalOldEnvState, oldEnvToUpdEnv);
                    oldEnvironmentStates.add(freshUpdEnvState);
                    addStopOldAndStartNewSpecActions(freshUpdEnvState);
                    Set<Long> freshState = addTransitionCreatingNewStates(action_toState, freshUpdEnvState, oldEnvToUpdEnv);
                    oldEnvironmentStates.addAll(freshState);
                    addStopOldAndStartNewSpecActions(freshState);

                }
            }
        }
	}

//	private void changePairsToLong() {
//
//        updEnv.setPropositions(oldEnvironment.getPropositions());
//		Map<Pair<Long, Long>, Long> visited = new HashMap<Pair<Long, Long>, Long>();
//
//		// set first the state (0,0) to 0
//		Pair<Long, Long> initialPair = new Pair<Long, Long>(new Long(0), new Long(0));
//		Long initialState = this.getState(visited, initialPair);
//        updEnv.setInitialState(initialState);
//        this.copyActions(visited, initialState, initialPair);
//
//		for (Pair<Long, Long> pairState : oldPart.getStates()) {
//
//			Long from = this.getState(visited, pairState);
//			this.copyActions(visited, from, pairState);
//
//            Long envState = pairState.getSecond(); // oldEnvironment state (is never -1)
//            updEnv.setValuation(from, oldEnvironment.getValuation(envState));
//		}
//    }

//    private Long getState(Map<Pair<Long, Long>, Long> visited, Pair<Long, Long> pairState) {
//		Long state = null;
//		if (visited.containsKey(pairState)) {
//			state = visited.get(pairState);
//		} else {
//			visited.put(pairState, lastState);
//			state = lastState;
//			updEnv.addState(state);
//			lastState++;
//		}
//		return state;
//	}

//	private void copyActions(Map<Pair<Long, Long>, Long> visited, Long longState, Pair<Long, Long> pairState) {
//
//		for (Pair<String, Pair<Long, Long>> action_toState : oldPart.getTransitions(pairState, TransitionType.REQUIRED)) {
//
//			String action = action_toState.getFirst();
//			Pair<Long, Long> toPairState = action_toState.getSecond();
//			updEnv.addAction(action);
//
//			Long to = getState(visited, toPairState);
//			updEnv.addTransition(longState, action, to);
//
//		}
//	}

    /////////////////////////////////// reconfigure link //////////////////////////////////////////////

    private void checkSplittedStates() {

        for (Long state : oldEnvironmentStates){
            if (eParallelCStates.contains(state)){
                output.outln("ERRRRROOOOOOOOOOORRRRRR 1");
            }
        }
        for (Long state : eParallelCStates){
            if (oldEnvironmentStates.contains(state)){
                output.outln("ERRRRROOOOOOOOOOORRRRRR 2");
            }
        }

    }

    private void addStopOldAndStartNewSpecActions(Set<Long> freshState) {
        if (freshState.isEmpty()) return;
        addStopOldAndStartNewSpecActions(freshState.iterator().next());
    }

    private void addStopOldAndStartNewSpecActions(Long state) {
        updEnv.addAction(UpdateConstants.STOP_OLD_SPEC);
        updEnv.addAction(UpdateConstants.START_NEW_SPEC);
        updEnv.addTransition(state, UpdateConstants.STOP_OLD_SPEC, state);
        updEnv.addTransition(state, UpdateConstants.START_NEW_SPEC, state);
    }

//	private HashMap<Long, Long> linkStatesWithReconfigure(Map<Long, Long> oldEnvToUpdEnv) {
//
//		checkSplittedStates();
//
//		updEnv.addAction(UpdateConstants.RECONFIGURE);
//
//		HashMap<Long, Long> newEnvToUpdEnv = new HashMap<Long, Long>();
//        for (Long oldEnvState : oldEnvironment.getStates()){
//
//            Set<Fluent> oldValuation = oldEnvironment.getValuation(oldEnvState);
//
//            for (Long newEnvironmentState : newEnvironment.getStates()){
//                Set<Fluent> newValuation = newEnvironment.getValuation(newEnvironmentState);
//
//                if (sameValuation(oldValuation, newValuation)){
////					addReconfigureAction(newEnvToUpdEnv, oldEnvToUpdEnv.get(oldEnvState), newEnvironmentState);
//                    addReconfigureAction(newEnvToUpdEnv, oldEnvState, newEnvironmentState);
//				}
//            }
//        }
//
//		return newEnvToUpdEnv;
//	}

//    private boolean sameValuation(Set<Fluent> oldValuation, Set<Fluent> newValuation) {
//
//        oldValuation.retainAll(newEnvironment.getPropositions());
//        return oldValuation.equals(newValuation);
//    }

//    private void addReconfigureAction(HashMap<Long, Long> newEnvToUpdEnv, Long oldEnvState, Long newEnvironmentState) {
//		if (newEnvToUpdEnv.containsKey(newEnvironmentState)) {
//            Long toState = newEnvToUpdEnv.get(newEnvironmentState);
//            updEnv.addTransition(oldEnvState, UpdateConstants.RECONFIGURE, toState);
//        } else {
//            Long newState = new Long(lastState + 1);
//            updEnv.addState(newState);
//            updEnv.addTransition(oldEnvState, UpdateConstants.RECONFIGURE, newState);
//
//            newEnvToUpdEnv.put(newEnvironmentState, newState);
//            lastState++;
//        }
//	}

//	private void completeWithNewEnvironment(Map<Long, Long> newEnvToUpdEnv) {
//
//		for (Long state : newEnvironment.getStates()) {
//
//			for (Pair<String, Long> action_toState : newEnvironment.getTransitionsFrom(state)) {
//
//				if (newEnvToUpdEnv.containsKey(state)) {
//
//					Long updEnvState = newEnvToUpdEnv.get(state);
//					addTransitionCreatingNewStates(action_toState, updEnvState, newEnvToUpdEnv);
//					//addStopOldAndStartNewSpecActions(updEnvState);
//				} else {
//
//					Long updEnvState = addState(state, newEnvToUpdEnv);
//					addTransitionCreatingNewStates(action_toState, updEnvState, newEnvToUpdEnv);
//				//	addStopOldAndStartNewSpecActions(updEnvState);
//				}
//			}
//		}
//	}

    /**
     *
     * @param action_toState
     * @param state
     * @param envToUpdEnv
     * @return empty set if not fresh state was created. A set with the new state if a fresh state was created
     */
	private Set<Long> addTransitionCreatingNewStates(Pair<String, Long> action_toState, Long state, Map<Long, Long> envToUpdEnv) {

        Set<Long> result = new HashSet<Long>();
		updEnv.addAction(action_toState.getFirst());
		if (!envToUpdEnv.containsKey(action_toState.getSecond())) {

			Long freshUpdEnvState = addState(action_toState.getSecond(), envToUpdEnv);
			updEnv.addTransition(state, action_toState.getFirst(), freshUpdEnvState);
            result.add(freshUpdEnvState);

		} else {
			updEnv.addTransition(state, action_toState.getFirst(), envToUpdEnv.get(action_toState.getSecond()));
		}
        return result;
	}

	private Long addState(Long originalState, Map<Long, Long> envToUpdEnv) {

		Long newState = updEnv.newState();
		updEnv.addState(newState);
		envToUpdEnv.put(originalState, newState);
		return newState;
	}

	public MTS<Long, String> getUpdEnv(){
		return ControllerUtils.UpdateEnvironment2MTS(updEnv);
	}

//    public MTS<Long, String> getOldEnvironment(){
//        return ControllerUtils.UpdateEnvironment2MTS(oldEnvironment);
//    }
//
//    public MTS<Long, String> getNewEnvironment(){
//        return ControllerUtils.UpdateEnvironment2MTS(newEnvironment);
//    }

}