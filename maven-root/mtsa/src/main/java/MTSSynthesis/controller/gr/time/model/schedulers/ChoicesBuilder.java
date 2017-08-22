package MTSSynthesis.controller.gr.time.model.schedulers;

import MTSSynthesis.controller.gr.time.model.Choice;
import MTSSynthesis.controller.gr.time.model.ChoiceType;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.*;

/**
 * Created by ezecastellano on 09/05/16.
 */
public abstract class ChoicesBuilder<S, A> {
    protected Map<S, Map<ChoiceType, Set<A>>> actionsByType;

    public ChoicesBuilder() {
        this.actionsByType = new HashMap<S,Map<ChoiceType, Set<A>>>();
    }

    protected void identifyTransitionType(BinaryRelation<A, S> stateTransitions, S state){
        Map<ChoiceType, Set<A>> groupedActions = new HashMap<>();
        for(Pair<A, S> transition : stateTransitions){
            A label = transition.getFirst();
            ChoiceType type = getChoiceType(label);
            if(groupedActions.containsKey(type)){
                groupedActions.get(type).add(label);
            }else{
                Set<A> actions = new HashSet<>();
                actions.add(label);
                groupedActions.put(type,actions);
            }
        }
        actionsByType.put(state, groupedActions);
    }

    protected Set<A> getActions(S state, ChoiceType type){
        if(actionsByType.containsKey(state) && actionsByType.get(state) != null && actionsByType.get(state).get(type) != null){
            return actionsByType.get(state).get(type);
        }else{
            return new HashSet<>();
        }
    }

    protected  abstract ChoiceType getChoiceType(A label);


    public abstract List<Choice<A>> generateChoices(S state);


    public Map<S , List<Choice<A>>> getAllChoices(){
        Map<S , List<Choice<A>>>  result = new HashMap<S , List<Choice<A>>>();
        for (S st : actionsByType.keySet()) {
            List<Choice<A>> choices = this.generateChoices(st);
            result.put(st, choices);
        }
        return result;
    }
}
