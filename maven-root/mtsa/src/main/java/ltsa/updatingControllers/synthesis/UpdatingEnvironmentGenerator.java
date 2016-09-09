package ltsa.updatingControllers.synthesis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import ltsa.control.util.ControllerUtils;
import ltsa.lts.LTSOutput;

import MTSTools.ac.ic.doc.mtstools.model.impl.LTKS;

import ltsa.updatingControllers.UpdateConstants;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import ltsa.updatingControllers.structures.MappingRule;
import ltsa.updatingControllers.structures.PropositionMapping;

public class UpdatingEnvironmentGenerator {

	private MTS<Pair<Long, Long>, String> oldPart;
	private MTS<Long, String> oldController;
    private LTKS oldEnvironment;
    private LTKS newEnvironment;
    private LTKS updatingEnvironment;
	private Long lastState;
	private Set<Long> eParallelCStates; // used for relabeling actions
	private Set<Long> oldEnvironmentStates;
	private HashMap<Long, Long> newEnvToThis;
    private PropositionMapping mapping;
    private LTSOutput output;

	public UpdatingEnvironmentGenerator(MTS<Long, String> oldController, MTS<Long, String> oldEnvironment, Set<Fluent> oldPropositions,
        		MTS<Long, String> newEnvironment, Set<Fluent> newPropositions, PropositionMapping mapping, LTSOutput output) {

		this.oldController = oldController;
        this.oldEnvironment = new LTKS(oldEnvironment, oldPropositions);
        this.newEnvironment = new LTKS(newEnvironment, newPropositions);

		this.mapping = mapping;
		this.newEnvToThis = null;

		updatingEnvironment = new LTKS();
		Pair<Long, Long> initialState = new Pair<Long, Long>(new Long(0), new Long(0));
		oldPart = new MTSImpl<Pair<Long, Long>, String>(initialState);

		lastState = new Long(0);

		eParallelCStates = new HashSet<Long>();
		oldEnvironmentStates = new HashSet<Long>();
        this.output = output;
	}

	public void generateEnvironment(Set<String> controllableActions, LTSOutput output) {
		
		this.checkLTKS(oldEnvironment, "old environment");
        this.checkLTKS(newEnvironment, "new environment");
        //this.embed();
		this.generateOldPart();
		this.completeWithOldEnvironment();
        // here oldPart is E||C -> E
        this.changePairsToLong(); // should be an Util. Maybe it already exists
        // here updatingEnvironment is E||C -> E
		//mapping = new PropositionMapping(updatingEnvironment, newEnvironment);
		this.newEnvToThis = this.linkStatesWithSameFluentValues();
		this.completeWithNewEnvironment(newEnvToThis);
	}

    private void checkLTKS(LTKS ltks, String name) {

        Set<Set<Fluent>> visitedValuations = new HashSet<Set<Fluent>>();
        for (Long state : ltks.getStates()){
            Set<Fluent> stateValuation = ltks.getValuation(state);
            if (visitedValuations.contains(stateValuation)){
                output.outln("WARNING two states with the same valuation in "+ name + ":");
				String message = "{";
				if (stateValuation.size() == 0){
					message = "{}";
				} else {
					for (Fluent fl : stateValuation){
						message = message.concat(fl.getName()+ ",");
					}
					message = message.substring(0, message.length()-1).concat("}");
				}
                output.outln(message);
            } else {
				visitedValuations.add(stateValuation);
			}
        }
	}

    private void embed() {

		oldEnvironment.addActions(newEnvironment.getActions());
		newEnvironment.addActions(oldEnvironment.getActions());

        oldEnvironment.addPropositions(newEnvironment.getPropositions());
        newEnvironment.addPropositions(oldEnvironment.getPropositions());

    }

    /////////////////////////////////// begin update link //////////////////////////////////////////////


    private void generateOldPart() {

		oldPart.addAction(UpdateConstants.BEGIN_UPDATE);

		// add beginUpdate transition and the new state from (0,0)
		addBeginUpdateTransition(oldPart.getInitialState());

		// BFS
		Queue<Pair<Long, Long>> toVisit = new LinkedList<Pair<Long, Long>>();
		Pair<Long, Long> firstState = new Pair<Long, Long>(oldController.getInitialState(), oldEnvironment.getInitialState());
		toVisit.add(firstState);
		ArrayList<Pair<Long, Long>> discovered = new ArrayList<Pair<Long, Long>>();

		while (!toVisit.isEmpty()) {
			Pair<Long, Long> actual = toVisit.remove();
			if (!discovered.contains(actual)) {
				discovered.add(actual);
				for (Pair<String, Long> action_toState : oldController.getTransitions(actual.getFirst(), MTS
					.TransitionType.REQUIRED)) {
					toVisit.addAll(nextToVisitInParallelComposition(actual, action_toState));
				}
			}
		}
	}

	private ArrayList<Pair<Long, Long>> nextToVisitInParallelComposition(Pair<Long, Long> actual, Pair<String, Long>
		transition) {

		ArrayList<Pair<Long, Long>> toVisit = new ArrayList<Pair<Long, Long>>();

		for (Pair<String, Long> action_toStateEnvironment : oldEnvironment.getTransitionsFrom(actual.getSecond())) {

			String action = action_toStateEnvironment.getFirst();
			Long toState = action_toStateEnvironment.getSecond();

			if (transition.getFirst().equals(action)) {

				//action = action.concat(UpdateControllerSolver.label); // rename the actions so as to
				// distinguish from the controllable in the new problem controller
				oldPart.addAction(action); // actions is a Set. it Avoids duplicated actions
				Pair<Long, Long> newState = new Pair<Long, Long>(transition.getSecond(), toState);
				oldPart.addState(newState);

				addBeginUpdateTransition(newState);
				oldPart.addRequired(new Pair<Long, Long>(actual.getFirst(), actual.getSecond()), action, newState);
				toVisit.add(new Pair<Long, Long>(transition.getSecond(), toState));
			}
		}

		return toVisit;
	}

	private void addBeginUpdateTransition(Pair<Long, Long> newState) {

		oldPart.addState(new Pair<Long, Long>(new Long(-1), newState.getSecond()));
		oldPart.addRequired(newState, UpdateConstants.BEGIN_UPDATE, new Pair<Long, Long>(new Long(-1), newState
			.getSecond()));
	}

	private void completeWithOldEnvironment() {
		for (Long state : oldEnvironment.getStates()) {

			for (Pair<String, Long> action_toState : oldEnvironment.getTransitionsFrom(state)) {

				String action = action_toState.getFirst();
				Long toState = action_toState.getSecond();
				Pair<Long, Long> newState = new Pair<Long, Long>(new Long(-1), toState);
				oldPart.addState(newState);
				oldPart.addAction(action);
				Pair<Long, Long> currentState = new Pair<Long, Long>(new Long(-1), state);
				oldPart.addState(currentState); // caution with this
				oldPart.addRequired(currentState, action, newState);
			}
		}
	}

	private void changePairsToLong() {

        updatingEnvironment.setPropositions(oldEnvironment.getPropositions());
		Map<Pair<Long, Long>, Long> visited = new HashMap<Pair<Long, Long>, Long>();

		// set first the state (0,0) to 0
		Pair<Long, Long> initialPair = new Pair<Long, Long>(new Long(0), new Long(0));
		Long initialState = this.getState(visited, initialPair);
        updatingEnvironment.setInitialState(initialState);
        this.copyActions(visited, initialState, initialPair);

		for (Pair<Long, Long> pairState : oldPart.getStates()) {

			Long from = this.getState(visited, pairState);
			this.copyActions(visited, from, pairState);

            Long envState = pairState.getSecond(); // oldEnvironment state (is never -1)
            updatingEnvironment.setValuation(from, oldEnvironment.getValuation(envState));
		}
    }

    private Long getState(Map<Pair<Long, Long>, Long> visited, Pair<Long, Long> pairState) {
		Long state = null;
		if (visited.containsKey(pairState)) {
			state = visited.get(pairState);
		} else {
			visited.put(pairState, lastState);
			state = lastState;
			updatingEnvironment.addState(state);
			lastState++;
		}
		return state;
	}

	private void copyActions(Map<Pair<Long, Long>, Long> visited, Long longState, Pair<Long, Long> pairState) {

		for (Pair<String, Pair<Long, Long>> action_toState : oldPart.getTransitions(pairState, TransitionType.REQUIRED)) {

			String action = action_toState.getFirst();
			Pair<Long, Long> toPairState = action_toState.getSecond();
			updatingEnvironment.addAction(action);
			
			Long to = getState(visited, toPairState);
			updatingEnvironment.addTransition(longState, action, to);
            
		}
	}

    /////////////////////////////////// reconfigure link //////////////////////////////////////////////

    private void setStatesForEachPart() {

        Set<Fluent> fluentSet = new HashSet<Fluent>();
        fluentSet.add(UpdatingControllersUtils.beginFluent);

        FluentStateValuation<Long> valuationAfterBeginUpdate = FluentUtils.getInstance().buildValuation(ControllerUtils.LTKS2MTS(updatingEnvironment), fluentSet);

        for (Long state : updatingEnvironment.getStates()) {
            if (valuationAfterBeginUpdate.isTrue(state, UpdatingControllersUtils.beginFluent)) {
                addStopOldAndStartNewSpecActions(state);
                oldEnvironmentStates.add(state);
            } else {
                eParallelCStates.add(state);
            }
        }
    }

    private void addStopOldAndStartNewSpecActions(Long state) {
        updatingEnvironment.addAction(UpdateConstants.STOP_OLD_SPEC);
        updatingEnvironment.addAction(UpdateConstants.START_NEW_SPEC);
        updatingEnvironment.addTransition(state, UpdateConstants.STOP_OLD_SPEC, state);
        updatingEnvironment.addTransition(state, UpdateConstants.START_NEW_SPEC, state);
    }

	private HashMap<Long, Long> linkStatesWithSameFluentValues() {

		setStatesForEachPart();

		updatingEnvironment.addAction(UpdateConstants.RECONFIGURE);

		HashMap<Long, Long> newEnvToUpdEnv = new HashMap<Long, Long>();
        for (Long oldEnvState : oldEnvironmentStates){

            Set<Fluent> oldValuation = updatingEnvironment.getValuation(oldEnvState);

            for (Long newEnvironmentState : newEnvironment.getStates()){
                Set<Fluent> newValuation = newEnvironment.getValuation(newEnvironmentState);

                if (sameValuation(oldValuation, newValuation) && dontBrakeMappingRules(oldValuation, newValuation)){
					addReconfigureAction(newEnvToUpdEnv, oldEnvState, newEnvironmentState);
				}
            }
        }

//        for (ArrayList<Boolean> oldValuation : mapping.valuationsOld()) {
//			for (Long oldEnvState : mapping.getOldStates(oldValuation)) {
//				//Build a no deterministic MTS
//				if (mapping.containsNewValuation(oldValuation) && oldEnvironmentStates.contains(oldEnvState)) {
//					for (Long newEnvironmentState : mapping.getNewStates(oldValuation)) {
//						addReconfigureAction(newEnvToUpdEnv, oldEnvState, newEnvironmentState);
//					}
//				}
//			}
//		}
		return newEnvToUpdEnv;
	}

    private boolean sameValuation(Set<Fluent> oldValuation, Set<Fluent> newValuation) {

        oldValuation.retainAll(newEnvironment.getPropositions());
        newValuation.retainAll(oldEnvironment.getPropositions());
        return oldValuation.equals(newValuation);
    }

    private boolean dontBrakeMappingRules(Set<Fluent> oldValuation, Set<Fluent> newValuation) {

        for (MappingRule rule : mapping.getRules()){
            if (! rule.valuate(oldValuation, newValuation)){
                return false;
            }
        }
        return true;
    }

    private void addReconfigureAction(HashMap<Long, Long> newEnvToUpdEnv, Long oldEnvState, Long newEnvironmentState) {
		if (newEnvToUpdEnv.containsKey(newEnvironmentState)) {
            Long toState = newEnvToUpdEnv.get(newEnvironmentState);
            updatingEnvironment.addTransition(oldEnvState, UpdateConstants.RECONFIGURE, toState);
        } else {
            Long newState = new Long(lastState);
            updatingEnvironment.addState(newState);
            updatingEnvironment.addTransition(oldEnvState, UpdateConstants.RECONFIGURE, newState);

            newEnvToUpdEnv.put(newEnvironmentState, newState);
            lastState++;
        }
	}

	private void completeWithNewEnvironment(HashMap<Long, Long> newEnvToUpdEnv) {

		for (Long state : newEnvironment.getStates()) {

			for (Pair<String, Long> action_toState : newEnvironment.getTransitionsFrom(state)) {

				if (newEnvToUpdEnv.containsKey(state)) {

					Long updEnvState = newEnvToUpdEnv.get(state);
					addTransitionCreatingNewStates(action_toState, updEnvState, newEnvToUpdEnv);
					addStopOldAndStartNewSpecActions(updEnvState);
				} else {

					Long updEnvState = addState(state, newEnvToUpdEnv);
					addTransitionCreatingNewStates(action_toState, updEnvState, newEnvToUpdEnv);
					addStopOldAndStartNewSpecActions(updEnvState);
				}
			}
		}
	}

	private void addTransitionCreatingNewStates(Pair<String, Long> action_toState, Long state, HashMap<Long, Long>
		newEnvToUpdEnv) {

		updatingEnvironment.addAction(action_toState.getFirst());
		if (!newEnvToUpdEnv.containsKey(action_toState.getSecond())) {

			Long newState = addState(action_toState.getSecond(), newEnvToUpdEnv);
			updatingEnvironment.addTransition(state, action_toState.getFirst(), newState);
		} else {
			updatingEnvironment.addTransition(state, action_toState.getFirst(), newEnvToUpdEnv.get(action_toState.getSecond()));
		}
	}

	private Long addState(Long originalState, HashMap<Long, Long> newEnvToUpdEnv) {

		Long newState = new Long(lastState);
		updatingEnvironment.addState(newState);
		newEnvToUpdEnv.put(originalState, newState);
		lastState++;
		return newState;
	}

	public MTS<Long, String> getUpdEnv(){
		return ControllerUtils.LTKS2MTS(updatingEnvironment);
	}

}