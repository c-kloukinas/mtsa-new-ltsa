package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.MLTransition;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.Transition;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DirectedControllerSynthesisBatches<State, Action> extends DirectedControllerSynthesisGR1<State, Action>{
    Set<Compostate<State, Action>> exploredStates;
    float threshold;

    @Override
    public LTS<Long,Action> synthesize(
            List<LTS<State, Action>> ltss,
            Set<Action> controllable,
            boolean reachability,
            HashMap<Integer, Integer> guarantees,
            HashMap<Integer, Integer> assumptions)
    {
        exploredStates = new HashSet<>();
        threshold = 0.85f;
        return super.synthesize(ltss, controllable, reachability, guarantees, assumptions);
    }

    @Override
    protected void explore(Compostate<State, Action> parent,
                         HAction<Action> action,
                         Compostate<State, Action> child) {
        assert(!isError(parent) && !isGoal(parent));  //the parent should be NONE, otherwise exploring is useless
        logger.fine(parent.toString() + " -> " + action.toString() + " -> " + child.toString());

        // save the transition to the exploration trace
        Transition<State, Action> t = new Transition<>(parent, action, child);
        explorationTrace.add(t.toString());

        // add the states to the explored states
        exploredStates.add(parent);
        exploredStates.add(child);

        // get the probability of this transition being part of the controller from the heuristic
        //int predictedRanking = (int) (predictedValue * 10000);
        int predictedRanking = ((MLTransition) ((OpenSetExplorationHeuristic) heuristic).abstraction).predictRanking(t);
        float predictedValue = predictedRanking / 10000f;

        if(threshold < predictedValue){
            // explore while the probability of being part of the controller is bigger than the threshold
            heuristic.notifyExpansionDidntFindAnything(parent, action, child);
        }
        else {
            // otherwise gather all states and check for goals and errors
            Set<Compostate<State, Action>> c = findNewGoals();
            if(c.isEmpty()){
                c = findNewErrors();
                if(!c.isEmpty() && !isError(initial)) propagateError(c, null);
            }else{
                propagateGoal(c, null);
            }

            // if we didn't reach a conclusion (initial state is still NONE), we need to move the threshold and keep exploring
            if(initial.isStatus(Status.NONE)){
                threshold -= 0.1f;
            }
        }

        clearLoopDetection();
    }
}
