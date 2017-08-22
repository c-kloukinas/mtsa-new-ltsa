package MTSSynthesis.controller.gr.time.model.schedulers;

import MTSSynthesis.controller.gr.time.model.schedulers.ChoicesBuilder;
import MTSSynthesis.controller.gr.time.model.Choice;
import MTSSynthesis.controller.gr.time.model.ChoiceType;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Created by ezecastellano on 09/05/16.
 * These class generates Choices or Schedules for a controller.
 * We are using it to explore the different alternatives that can be derived from the heuristic solution that can have
 * more than one controllable transition enabled.
 * Hence, it cannot disable the uncontrollable transitions, and the choices can be:
 * - A controllable action + All the uncontrollable events.
 * - All the uncontrollable events (only when it does not have controllable actions.
 * Since we are focusing on reachability we are not generating choices for the final states.
 */
public class SolutionsChoicesBuilder<S,A> extends ChoicesBuilder<S,A> {
    //TODO: Maybe we should move the final-states check outside.
    private Set<S> finalStates;
    private Set<A> controllableActions;

    public SolutionsChoicesBuilder(LTS<S, A> lts, Set<A> controllableActions, Set<S> finalStates) {
        this.controllableActions = controllableActions;
        this.finalStates = finalStates;
        for(S state : lts.getStates()){
            identifyTransitionType(lts.getTransitions(state), state);
        }
    }

    @Override
    protected ChoiceType getChoiceType(A label) {
        if(controllableActions.contains(label)){
            return ChoiceType.CONTROLLABLE;
        }else{
            return ChoiceType.UNCONTROLLABLE;
        }
    }

    @Override
    public List<Choice<A>> generateChoices(S state){
        List<Choice<A>> choices;
        if(!finalStates.contains(state)){
            Set<A> controllableActions = getActions(state,ChoiceType.CONTROLLABLE);
            Set<A> uncontrollableAction = getActions(state,ChoiceType.UNCONTROLLABLE);
            choices = (this.getChoices(controllableActions,uncontrollableAction));
        }else{
            choices = new ArrayList<Choice<A>>();
            choices.add(new Choice<A>());
        }
        return choices;
    }

    //@ezecastellano: We are generating controllers with one or zero controllable actions enabled in each state.
    protected List<Choice<A>> getChoices(Set<A> controllableActions, Set<A> uncontrollableActions){
        List<Choice<A>> choices = new ArrayList<Choice<A>>();

        for (A c : controllableActions) {
            Set<A> choice  = new HashSet<A>();
            choice.add(c);
            choice.addAll(uncontrollableActions);
            choices.add(new Choice<A>(choice));
        }

        if(controllableActions.isEmpty()){
            choices.add(new Choice<A>(uncontrollableActions));
        }

        return choices;
    }


}
