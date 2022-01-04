package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.abstraction.HeuristicMode;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.abstraction.Recommendation;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class OpenSetExplorationHeuristic implements ExplorationHeuristic<State, Action> {
    public <Action, State> OpenSetExplorationHeuristic(DirectedControllerSynthesisBlocking<State, Action> stateActionDirectedControllerSynthesisBlocking, HeuristicMode mode) {
    }

    /** Evaluates through the heuristic the next state to be opened (if necessary). */
    private void evaluate(Compostate<State, Action> compostate) {
        if (compostate.isLive()) //FIXME PONER UN ASSERT
            abstraction.eval(compostate);
    }


    /** Expands the next recommendation of an open state and opens its child.
     *  If no further recommendations are available the state is marked as an
     *  error, and the error is propagated to its ancestors.
     *  If the state is controllable and has further recommendations the parent
     *  state is left open and competes with its exploredChildren in the open queue.
     *  This avoids a DFS type of search. On the other hand, uncontrollable
     *  states are never left opened since all its exploredChildren need to be explored
     *  eventually, thus a DFS to a failure is used instead. */
    private void doOpen(Compostate<State, Action> compostate) {
        compostate.inOpen = false;
        if (!compostate.isLive() || compostate.getStates() == null) {
            return;
        }
        assertTrue("compostate to open doesn't have valid recommendation", compostate.hasValidRecommendation());
        if (compostate.hasValidRecommendation()) {
            Recommendation<Action> recommendation = compostate.nextRecommendation();
            expand(compostate, recommendation);
            if (compostate.isControlled() && compostate.hasValidRecommendation() && compostate.isStatus(Status.NONE))
                compostate.open();
        }
    }

    /** Adds this state to the open queue (reopening it if was previously closed). */
    public boolean open() {
        assertSame("reopening compostate " + toString() + " with status != NONE", status, Status.NONE);
        boolean result = false;
        live = true;
        if (!inOpen) {
            if (inOpen = !hasStatusChild(Status.NONE)) {
                result = dcs.open.add(this);
            } else { // we are reopening a state, thus we reestablish it's exploredChildren instead
                for (Pair<HAction<Action>, Compostate<State, Action>> transition : getExploredChildren()) {
                    Compostate<State, Action> child = transition.getSecond();
                    if (child.isStatus(Status.NONE) && child.hasValidRecommendation()){
                        if (!child.isLive())// || (!child.inOpen && !transition.getFirst().isControllable()))
                            result |= child.open();
                    }
                }
                if (inOpen = (!result || isControlled()))
                    result = dcs.open.add(this);
            }
        }
        return result;
    }
}
