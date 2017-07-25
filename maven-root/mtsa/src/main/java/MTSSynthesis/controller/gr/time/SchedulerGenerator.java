package MTSSynthesis.controller.gr.time;

import MTSSynthesis.controller.gr.time.model.ActivityDefinitions;
import MTSSynthesis.controller.gr.time.model.Choice;
import MTSSynthesis.controller.gr.time.model.EnvScheduler;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import com.google.common.collect.Sets;
import org.apache.commons.lang.math.RandomUtils;

import java.util.*;
/**
 * @author ezecastellano
 * This class is used to generated choices (i.e.: schedulers) that will be applied on a state machine that has
 * state type Pair<S,S>. For instance, if we could generate the schedulers from the environment and then apply them to
 * the composition of the environment and the controller.
 * For the sake of efficiency, we assign integers to each choice
 * @see MTSSynthesis.controller.gr.time.Generator for details.
 * @param <S> refers to the type of the states of the LTS that will be used to generate the choices.
 * @param <A> is the common alphabet of the two LTSs.
 * */

public class SchedulerGenerator<S,A> extends Generator<S,A,S> implements SkeletonBuilder<S,A,Pair<S,S>>{
	Set<Map<S, Integer>> generated;
	Map<S,Integer> result;
	Set<Map<S,Integer>> lasts;
	ActivityDefinitions<A> activityDefinitions;
	Set<A> uncontrollableActions;


	public SchedulerGenerator(LTS<S,A> environment, Set<A> controllableActions, ActivityDefinitions<A> activityDefinitions) {
		super(environment,controllableActions);
		this.generated = new HashSet<Map<S, Integer>>();
		this.activityDefinitions = activityDefinitions;
		this.uncontrollableActions = Sets.difference(environment.getActions(),controllableActions);
		this.choices = new SchedulerChoicesBuilder<S,A>(environment,controllableActions, activityDefinitions).getAllChoices();
	}

	public Set<Map<S,Integer>> next(int cant){
		int i = 0;
		this.lasts  = new HashSet<Map<S,Integer>>();
		if(result!=null){
			this.lasts.add(result);
			i++;
		}
		while(next()!=null && i<cant){
			this.lasts.add(result);
			i++;
		}
		return this.lasts;
	}
	
	public GenericChooser<S, A, Pair<S,S>> get() {
		return build(result);
	}

	public Set<Map<S, Integer>> getLasts(){
		return this.lasts;
	}
	
	public Map<S,Integer> next(){
		int i = 0;
		result = null; 
		while(i < limit){
			Map<S,Integer> skeleton = new HashMap<S,Integer>();
			chooseActions(skeleton,lts.getInitialState(), new HashSet<S>());
			if(generated.contains(skeleton)){
				i++;
			}else{
				generated.add(skeleton);
				result = skeleton;
				break;
			}
		}
		return result;
	}
	
	public GenericChooser<S, A, Pair<S, S>> build(Map<S, Integer> skeleton) {
		EnvScheduler<S,A> result = new EnvScheduler<S,A>(controllableActions);
		for (S s: skeleton.keySet()) {
			result.setChoice(s, choices.get(s).get(skeleton.get(s)));
		}
		return result;
	}

	public Set<Map<S,Integer>> getGenerated() {
		return generated;
	}
	
	private void chooseActions(Map<S, Integer> skeleton, S initial, Set<S> visited) {
		Set<S> added = new HashSet<S>();
		Queue<S> pending  = new LinkedList<S>();
		Set<A> terminatingActivitiesActions = new HashSet<A>(); // This set is used to keep the schedulers consistent with respect to the final events of the activities.
		pending.add(initial);
		added.add(initial);
		while(!pending.isEmpty()){
			S state = pending.poll();
			List<Integer> virtual_ids = getChoices(state, terminatingActivitiesActions);
			if(!virtual_ids.isEmpty()){
				int virtual_id = RandomUtils.nextInt(virtual_ids.size());
				int real_id = virtual_ids.get(virtual_id);
				Choice<A> choice = this.choices.get(state).get(real_id);
				//Add terminatingActivitiesActions to be consistent.
				for (A label : uncontrollableActions) {
					if(choice.getAlternative().contains(label) || choice.getChoice().contains(label)){
						terminatingActivitiesActions.add(label);
					}
				}
				skeleton.put(state, real_id);
				addSuccessors(state, added, pending, choice);
			}
		}
	}
	
	private List<Integer> getChoices(S state, Set<A> uncontrollableChoices) {
		List<Integer> filteredChoices = new ArrayList<Integer>();
		List<Choice<A>> actualChoices = choices.get(state);
		for(int i=0; i < actualChoices.size(); i++){
			if(isCompatible(actualChoices.get(i), uncontrollableChoices)){
				filteredChoices.add(i);
			}
		}
		return filteredChoices;
	}

	public GenericChooser<S, A, Pair<S, S>> getScheduler(){
		Map<S,Integer> tmp = this.next();
		if(tmp != null)
			return 	this.build(tmp);
		return null;
	}

	protected boolean isCompatible(Choice<A> choice, Set<A> uncontrollableChoices) {
		return compatibleLabel(uncontrollableChoices, choice.getChoice())
				&& compatibleLabel(uncontrollableChoices, choice.getAlternative());
	}

	protected boolean compatibleLabel(Set<A> uncontrollableChoices, Set<A> labels) {
		for(A label: labels){
			if(activityDefinitions.isTerminatingAction(label) && activityDefinitions.hasRelatedActions(label)){
				for(A related: activityDefinitions.getRelatedActions(label)){
					if(!related.equals(label) && uncontrollableChoices.contains(related)){
						return false;
					}
				}
			}
		}
		return true;
	}

}

