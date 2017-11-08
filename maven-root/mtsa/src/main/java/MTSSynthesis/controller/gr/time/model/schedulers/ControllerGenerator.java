package MTSSynthesis.controller.gr.time.model.schedulers;

import MTSSynthesis.controller.gr.time.model.Choice;
import MTSSynthesis.controller.gr.time.model.schedulers.ChoicesBuilder;
import MTSSynthesis.controller.gr.time.model.schedulers.ControllerChoicesBuilder;
import MTSSynthesis.controller.gr.time.model.schedulers.ControllerChooser;
import MTSSynthesis.controller.gr.time.model.schedulers.Generator;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import org.apache.commons.lang.math.RandomUtils;

import java.util.*;

/**
 * @author ezecastellano
 * This class is used to generated choices that will be applied on the same type of state as the machine that is used
 * to create them. For instance, if we want to generate all the possible schedules of a controller.
 * @see Generator for details.
 * @param <State> refers to the type of the states of the LTS that will be used to generate the choices.
 * @param <Alphabet> is the common alphabet of the two LTSs.
 * */

public class ControllerGenerator<State, Alphabet> extends Generator<State, Alphabet, State>{
	private Set<ControllerChooser<State, Alphabet>> generated;
	private ControllerChooser<State, Alphabet> result;
	private Set<ControllerChooser<State, Alphabet>> lasts;

	public ControllerGenerator(LTS<State, Alphabet> controller, Set<Alphabet> controllableActions, Set<State> finalStates) {
		super(controller, controllableActions);
		this.generated = new HashSet<ControllerChooser<State, Alphabet>>();
		ChoicesBuilder<State, Alphabet> choicesBuilder = new ControllerChoicesBuilder<State, Alphabet>(controller,controllableActions,finalStates);
		this.choices = choicesBuilder.getAllChoices();
	}

	public Set<ControllerChooser<State, Alphabet>> getLasts(){
		return this.lasts;
	}

	public Set<ControllerChooser<State, Alphabet>> next(int cant){
		int i = 0;
		this.lasts  = new HashSet<ControllerChooser<State, Alphabet>>();
		if(get()!=null){
			this.lasts.add(get());
			i++;
		}
		while(next()!=null && i<cant){
			this.lasts.add(get());
			i++;
		}
		return this.lasts;
	}

	public Set<ControllerChooser<State,Alphabet>> all(){
		while(next() != null){
			this.lasts.add(get());
		}
		return lasts;
	}

	public ControllerChooser<State, Alphabet> next(){
		int i = 0;
		result = null;
		while(i < limit){
			result = new ControllerChooser<State, Alphabet>(controllableActions);
			chooseActions(result,lts.getInitialState(), new HashSet<State>());
			if(generated.contains(result)){
				i++;
				result = null;
			}else{
				generated.add(result);
				return result;
			}
		}
		return result;
	}

	public ControllerChooser<State, Alphabet> get() {
		return result;
	}

	public Set<ControllerChooser<State, Alphabet>> getGenerated() {
		return generated;
	}

	private void  chooseActions(ControllerChooser<State, Alphabet> scheduler, State initial, Set<State> visited) {
		Set<State> added = new HashSet<State>();
		Queue<State> pending  = new LinkedList<State>();
		pending.add(initial);
		added.add(initial);
		while(!pending.isEmpty()){
			State state = pending.poll();
			List<Choice<Alphabet>> choices = getChoices(state);
			if(!choices.isEmpty()){
				Choice<Alphabet> choice = choices.get(RandomUtils.nextInt(choices.size()));
				scheduler.setChoice(state, choice);
				this.addSuccessors(state, added, pending, choice);
			}
		}
	}

	private List<Choice<Alphabet>> getChoices(State state) {
		return choices.get(state);
	}

}

