package MTSSynthesis.controller.gr.time.model.schedulers;

import MTSSynthesis.controller.gr.time.model.Choice;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * @author ezecastellano
 * @param <EnvironmentState> refers to the type of the states of the LTS that will be used to generate the choices.
 * @param <Alphabet> is the common alphabet of the two LTSs.
 * @param <ControllerState> refers to the type of the states of the LTS in which we will apply the choices.
* */

public abstract class GenericChooser<EnvironmentState, Alphabet, ControllerState> {
	
	Map<EnvironmentState, Choice<Alphabet>> choices;

	
	public GenericChooser(){
		this.choices = new HashMap<EnvironmentState, Choice<Alphabet>>();
	}
	
	public void setChoice(EnvironmentState environmentState, Choice<Alphabet> c){
		if(c == null){
			throw new RuntimeException("Don't set null as a choice!");
		}
		this.choices.put(environmentState, c);
	}

	protected abstract Set<Alphabet> getControllableActions();

	public Choice<Alphabet> getChoice(EnvironmentState environmentState){
		return this.choices.get(environmentState);
	}

	 protected boolean isDefined(EnvironmentState environmentState){
		return this.choices.keySet().contains(environmentState) && this.choices.get(environmentState)!=null;
	}


	public Set<EnvironmentState> getStates(){
		return this.choices.keySet();
	}

	public LTS<ControllerState, Alphabet> applyTo(final LTS<ControllerState, Alphabet> lts){
		LTS<ControllerState, Alphabet> result = new LTSImpl<ControllerState, Alphabet>(lts.getInitialState());
		result.addStates(lts.getStates());
		result.addActions(lts.getActions());
		for (ControllerState s : result.getStates()) {
			applyToState(s,lts,result);//,translator);
		}
		result.removeUnreachableStates();
		return result;
	}

	protected  abstract EnvironmentState getKey(ControllerState controllerState);

	private void applyToState(ControllerState controllerState, LTS<ControllerState, Alphabet> lts, LTS<ControllerState, Alphabet> result){//, Translator<EnvironmentState, ControllerState> translator) {
		BinaryRelation<Alphabet, ControllerState> transitions = lts.getTransitions(controllerState);
		EnvironmentState environmentState = getKey(controllerState);
		//The state may not be defined for this scheduler if it'environmentState not reachable for every mts after applying the scheduler.
		if(isDefined(environmentState)){
			Choice<Alphabet> c = this.choices.get(environmentState);
			//If the choice is not controllable then is uncontrollable or ends that must be enabled.
			if(c.getSortedChoices().isEmpty()){
				for(Alphabet label : c.getUnsortedChoices()){
					addTransitions(controllerState, result, transitions, label);
				}
			}
			else{
				//The order of the controllable actions matters.
				boolean chosen = false;
				for(Alphabet k : c.getSortedChoices()){
					if(!transitions.getImage(k).isEmpty()){
						addTransitions(controllerState, result, transitions, k);
						chosen = true;
						break;
					}
				}
				//If no controllable action was chosen we choose the alternative uncontrollable choice.
				if(!chosen){
					for(Alphabet label : c.getUnsortedChoices()){
						addTransitions(controllerState, result, transitions, label);
					}
				}
			}
		}		
	}

	private void addTransitions(ControllerState s, LTS<ControllerState, Alphabet> result, BinaryRelation<Alphabet, ControllerState> transitions, Alphabet label) {
		for(ControllerState to: transitions.getImage(label)){
			result.addTransition(s, label, to);
		}
	}
	
	@Override
	public boolean equals(Object obj) {
		if(obj instanceof GenericChooser<?, ?, ?>){
			GenericChooser<?, ?, ?> gc = (GenericChooser<?, ?, ?>) obj;
			return this.choices.equals(gc.choices);
		}
		else
			return false;
	}
	
	
	@Override
	public int hashCode() {
		return choices.hashCode();
	}

	@Override
	public String toString() {
		return choices.toString();
	}

}
