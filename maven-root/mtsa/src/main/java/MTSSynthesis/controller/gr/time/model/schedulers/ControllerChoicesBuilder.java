package MTSSynthesis.controller.gr.time.model.schedulers;

import MTSSynthesis.controller.gr.time.model.Choice;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.List;
import java.util.Set;

/**
 * Created by ezecastellano on 09/05/16.
 * These class generates Choices or Schedules for a controller.
 * Hence, it cannot disable the uncontrollable transitions, and the choices can be:
 * - A controllable action + All the uncontrollable events.
 * - All the uncontrollable events.
 * Since we are focusing on reachability we are not generating choices for the final states.
 */
public class ControllerChoicesBuilder<S,A> extends SolutionsChoicesBuilder<S,A> {

    public ControllerChoicesBuilder(LTS<S, A> lts, Set<A> controllableActions, Set<S> finalStates) {
        super(lts, controllableActions, finalStates);
    }

    //@ezecastellano: We are generating controllers with one or zero controllable actions enabled in each state.
    protected List<Choice<A>> getChoices(Set<A> controllableActions, Set<A> uncontrollableActions){
        List<Choice<A>> choices = super.getChoices(controllableActions, uncontrollableActions);

        //If the controllable actions are empty the uncontrollable only choice is added by the superclass.
//        if(!controllableActions.isEmpty() && !uncontrollableActions.isEmpty()){
//            choices.add(new Choice<A>(uncontrollableActions));
//        }

        return choices;
    }


}
