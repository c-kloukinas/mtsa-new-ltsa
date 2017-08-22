package MTSTools.ac.ic.doc.mtstools.model.operations;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.DoubleDictionary;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

public class ParallelComposer<S,A,D> {
	LTS <S,A> environment;
	LTS <D,A> controller;
	public ParallelComposer(LTS<S,A> env, LTS<D,A> controller) {
		this.environment = env;
		this.controller = controller;
	}
	
	
	/** 
	 * This implementation of parallel composition assumes that 
	 * controllers is an LTS that has the same alphabet as environment and 
	 * the environment can always simulate the controller.
	 * The first element of the pair is the environment state,
	 * and the second one the controller state.
	 **/
	public LTS<Pair<S,D>,A> compose() {
		if(!environment.getActions().equals(controller.getActions())){
			for (A a : controller.getActions()) {
				if(!environment.getActions().contains(a) && !"-1".equals(a)){
					throw new RuntimeException("This implementation of parallel composition assumes that you are composing a controller with the associated environment. The environment does not have the action " +  a +". This are the complete set of actios of the environment: " + environment.getActions() +" and the controller: "+ controller.getActions());
				}
			}
		}
		
		Pair<S,D> initialState = new Pair<S,D>(environment.getInitialState(), controller.getInitialState());
		LTS<Pair<S,D>,A> result =  new LTSImpl<Pair<S,D>, A>(initialState);
		result.addActions(environment.getActions());
		DoubleDictionary<S, D, Pair<S,D>> states = new DoubleDictionary<S, D, Pair<S,D>>();
		Set<Pair<S,D>> visited = new HashSet<Pair<S,D>>();
		Queue<Pair<S,D>> pending = new LinkedList<Pair<S,D>>();
		
		states.put(environment.getInitialState(), controller.getInitialState(), initialState);
		pending.add(initialState);
		
		while(!pending.isEmpty()){
			Pair<S,D> state = pending.poll();
			visited.add(state);
			BinaryRelation<A,S> eTransitions  = environment.getTransitions(state.getFirst()); 
			BinaryRelation<A,D> cTransitions  = controller.getTransitions(state.getSecond());
			for (Pair<A, D> cTrans : cTransitions) {
				A controllerAction = cTrans.getFirst();
				D controllerState = cTrans.getSecond();
				Set<S> envSuccessors = eTransitions.getImage(controllerAction);
				if(envSuccessors == null || envSuccessors.isEmpty()){
					throw new RuntimeException("The environment couldn't imitate the taking the transition " + controllerAction.toString() + " at the state " + controllerState.toString());
				}else{
					for (S envState : envSuccessors) {
						Pair<S,D> successor;
						if(!states.contains(envState,controllerState)){
							successor = new Pair<S,D>(envState,controllerState);
							states.put(envState, controllerState, successor);
							result.addState(successor);
						}else{
							successor = states.get(envState, controllerState);
						}
						result.addTransition(state, controllerAction, successor);
						if(!visited.contains(successor)){
							pending.add(successor);
						}
					}
				}
				
			}
		}

		result.removeUnreachableStates();

		return result;
	}

}
