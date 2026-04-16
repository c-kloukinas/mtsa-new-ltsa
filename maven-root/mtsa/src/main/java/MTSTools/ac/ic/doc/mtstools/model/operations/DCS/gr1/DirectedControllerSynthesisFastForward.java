package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.MLTransition;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.Transition;

import java.util.*;

import static org.junit.Assert.assertFalse;

public class DirectedControllerSynthesisFastForward<State, Action> extends DirectedControllerSynthesisGR1<State, Action>{
    Set<Compostate<State, Action>> exploredStates;
    Set<Transition<State, Action>> exploredTransitions;
    float threshold;
    private MLTransition mlTransitionHeuristic;

    @Override
    public LTS<Long,Action> synthesize(
            List<LTS<State, Action>> ltss,
            Set<Action> controllable,
            boolean reachability,
            HashMap<Integer, Integer> guarantees,
            HashMap<Integer, Integer> assumptions)
    {
        verbose = true;
        setUpLogger();
        setUpAuxiliaryStructures(ltss, controllable, guarantees, assumptions);

        exploredStates = new HashSet<>();
        exploredTransitions = new HashSet<>();
        threshold = 0.85f;

        setupHeuristic();
//        mlTransitionHeuristic = ((MLTransition) ((TransitionsExplorationHeuristic) heuristic).abstraction);
        // we want to predict the probability of "being part of the controller", which is class 1 in our model

        open = new PriorityQueue<>();

        initial = buildInitialState();
        this.heuristic.setInitialState(initial);

        while(this.heuristic.somethingLeftToExplore() && initial.isStatus(Status.NONE)) {
            Pair<Compostate<State, Action>, HAction<Action>> next = this.heuristic.getNextStep();

            expand(next.getFirst(), next.getSecond());
        }

        assertFalse("Finished because open was empty, shouldn't be the case", initial.isStatus(Status.NONE));

        statistics.end();

        LTS<Long,Action> result;

        if(isGoal(initial)){
            result = buildController();
        } else {
            result = null;
        }

        saveExplorationTraceToAFile();

        return result;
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

        if(exploredTransitions.contains(t)){
            logger.warning("Already explored transition!! " + t.toString());
        }
        exploredTransitions.add(t);

        // add the states to the explored states
        exploredStates.add(parent);
        exploredStates.add(child);

        // get the probability of this transition being part of the controller from the heuristic
//        float predictedProba = mlTransitionHeuristic.getInControllerProbability(t);
        float predictedProba;
        // parent has any child that is expandable, or not evaluated
        boolean successorsNotFullyExplored = false;
        for(Pair<HAction<Action>, Compostate<State, Action>> transition : parent.getExploredChildren()){
            Compostate<State, Action> successor = transition.getSecond();
            if(successor.hasValidRecommendation() || !successor.isEvaluated()){
                successorsNotFullyExplored = true;
                break;
            }
        }
        if(heuristic.somethingLeftToExplore() || parent.isExpandable() || successorsNotFullyExplored){
            predictedProba = 1f;
        } else {
            predictedProba = 0f;
        }

        if(threshold < predictedProba){
            // explore while the probability of being part of the controller is bigger than the threshold
            heuristic.notifyExpansionDidntFindAnything(parent, action, child);
        }
        else {
            // otherwise gather all states and check for goals and errors
            // TODO could we remove the states that are already marked as GOAL or ERROR from exploredStates?
            //  or gatherLoopStates from initial

            // check for GOALS
            loop = new HashSet<>(exploredStates);
            Set<Compostate<State, Action>> c = findNewGoals();
            if(!c.isEmpty())
                propagateGoal(c, null);
            clearLoopDetection();

            // check for ERRORS
            loop = new HashSet<>(exploredStates);
            c = findNewErrors();
            if(!c.isEmpty() && !isError(initial))
                propagateError(c, null);
            clearLoopDetection();

            // if we didn't reach a conclusion (initial state is still NONE), we need to move the threshold and keep exploring
            if(initial.isStatus(Status.NONE)){
                threshold -= 0.1f;
                heuristic.notifyExpansionDidntFindAnything(parent, action, child);
            }
        }

    }
}
