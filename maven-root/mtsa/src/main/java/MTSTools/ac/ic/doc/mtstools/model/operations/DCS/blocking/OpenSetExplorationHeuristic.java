package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.abstraction.HeuristicMode;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.abstraction.*;

import java.util.Comparator;
import java.util.HashMap;
import java.util.PriorityQueue;
import java.util.Queue;

import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

import static java.util.Collections.emptyList;

public class OpenSetExplorationHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {

    /** Queue of open states, the most promising state should be expanded first. */
    HashMap<Integer, Queue<Compostate<State, Action>>> opens;

    /** Abstraction used to rank the transitions from a state. */
    HashMap<Integer, Abstraction<State,Action>> abstractions;

    DirectedControllerSynthesisBlocking<State,Action> dcs;

    Integer currentTargetColor = 0;

    private final Logger logger = Logger.getLogger(OpenSetExplorationHeuristic.class.getName());

    public OpenSetExplorationHeuristic(
            DirectedControllerSynthesisBlocking<State,Action> dcs,
            HeuristicMode mode) {

        //LOGGER
        //set logger formatter for more control over logs
        logger.setUseParentHandlers(false);
        ConsoleHandler handler = new ConsoleHandler();
        LogFormatter formatter = new LogFormatter();
        handler.setFormatter(formatter);
        logger.addHandler(handler);
        //Sets the minimum level required for messages to be logged
        // SEVERE > WARNING > INFO > CONFIG > FINE > FINER > FINEST
        // we use fine/finer/finest to log exploration info
        logger.setLevel(Level.FINEST);
        handler.setLevel(Level.FINEST);


        this.dcs = dcs;
        opens = new HashMap<>();
        abstractions = new HashMap<>();

        //FIXME, this is only done here until it can be chosen from the FSP instead of hardcoded
        switch (mode){
            case Monotonic:
                // System.err.println("Heuristic mode: MA");
                for (Integer color : dcs.guarantees.keySet()) {
                    abstractions.put(color, new MonotonicAbstraction<State, Action>(/*color,*/ dcs.ltss, dcs.defaultTargets.get(color), dcs.base, dcs.alphabet));
                    opens.put(color, new PriorityQueue<>(new DefaultCompostateRanker<>()));
                    
                }
                break;
            case Ready:
                for (Integer color : dcs.guarantees.keySet()) {
                    abstractions.put(color, new ReadyAbstraction<>(/*color,*/ dcs.ltss, dcs.defaultTargets.get(color), dcs.alphabet));
                    opens.put(color, new PriorityQueue<>(new ReadyAbstraction.CompostateRanker<>(/*color,*/)));

                }
                // System.err.println("Heuristic mode: RA");
                break;
            default:
                logger.severe("Mode desconocido: " + mode);
                break;
        }
    }

    /*this assumes updateOpen was called just before, so getNextState returns an action that was not previously explored*/
    public Pair<Compostate<State,Action>, HAction<Action>> getNextAction() {
        assert(!opens.get(currentTargetColor).isEmpty());
        Compostate<State,Action> state = getNextState(currentTargetColor);
        Recommendation<Action> recommendation = state.nextRecommendation(currentTargetColor);
        HAction<Action> action = recommendation.getAction();

        assert(!state.getExploredActions().contains(action));
        return new Pair<Compostate<State,Action>, HAction<Action>>(state, action);
    }

    public Compostate<State,Action> getNextState(Integer color) {
        Compostate<State,Action> state = opens.get(color).remove();
        state.inOpen.put(color, false);
        return state;
    }

    public boolean somethingLeftToExplore() {
        /*FIXME, hay que repensar que pasa cuando el currentColor open está vacío. Eso es que no se puede ganar por
        guarantees y hay que buscar ganar por assumptions? */
        for (Integer it = 0; it< opens.size(); ++it) {
            Integer color = (currentTargetColor + it)%(opens.size());
            Queue<Compostate<State, Action>> open = opens.get(color);
            updateOpen(color);
            if (!open.isEmpty()) {
                if(color.equals(currentTargetColor)){ //FIXME sacar cuando repensemos funcion?
                    return true;
                }
            }
        }
        return false;
    }

    /** removes from open the states and transitions that were already explored until the next state recommendation
     * is one that was never explored */
    private void updateOpen(Integer color){
        Queue<Compostate<State, Action>> open = opens.get(color);
        if(open.isEmpty()) return;

        Compostate<State,Action> state = null;

        while(true){
            while(state == null || fullyExplored(state) || !state.isLive()){
                if(open.isEmpty()) return;
                state = getNextState(color);
            }
            // TODO: esto de acá abajo no debería ser 'color' env ez de 'currentTargetColor'?
            assert(state.isEvaluated(currentTargetColor));

            Recommendation<Action> recommendation = state.peekRecommendation(currentTargetColor);
            assert(recommendation != null);
            if(!state.getExploredActions().contains(recommendation.getAction())){
                addToOpen(currentTargetColor, state);
                return;
            }else{
                while(state.peekRecommendation(currentTargetColor) != null &&
                        state.getExploredActions().contains(state.peekRecommendation(currentTargetColor).getAction())){
                    state.updateRecommendation(currentTargetColor);
                }
                if(state.peekRecommendation(currentTargetColor) != null){
                    addToOpen(currentTargetColor, state);
                } else {
                    System.out.println("CHECK! State was actually fullyExplored");
                }
            }
            state = null; //we dont want to check the same state again
        }
    }

    /** Adds this state to the open queue (reopening it if was previously closed). */
    public boolean open(Compostate<State,Action> state) {
        // System.err.println("opening" + state);
        boolean result = false;
        state.live = true;
        // TODO: considerar agregarlo solamente al open del color que se está explorando ahora.
        for (Integer color : opens.keySet()) {
            if (!state.inOpen.get(color)) {
                if (!state.hasStatusChild(Status.NONE)) {
                    result = addToOpen(color, state);
                } else { // we are reopening a state, thus we reestablish it's exploredChildren instead
                    for (Pair<HAction<Action>,Compostate<State, Action>> transition : state.getExploredChildren()) {
                        Compostate<State, Action> child = transition.getSecond();
                        if (!child.isLive() && child.isStatus(Status.NONE) && !fullyExplored(child)) // !isGoal(child)
                            result |= open(child);
                    }
                    if (!result || state.isControlled()){
                        result = addToOpen(color, state);
                    }
                }
            }
        }
        return result;
    }

    public boolean addToOpen(Integer color, Compostate<State, Action> state) {
        state.inOpen.put(color, true);
        return opens.get(color).add(state);
    }

    public void setInitialState(Compostate<State, Action> state) {
        //if (state.marked) //FIXME refactor comentado para compilar
        // TODO: revisar tema 'targets' cuando cambiamos la RA y compostates
            state.addTargets(state);

        newState(state);
        if(!fullyExplored(state))
            open(state);
    }

    public void notifyStateIsNone(Compostate<State, Action> state) {
        if(!fullyExplored(state))
            open(state);
    }

    public void newState(Compostate<State, Action> state) {
        for (Abstraction<State,Action> abstraction : abstractions.values()) {
            abstraction.eval(state);
        }
    }

    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.live = false;
        // state.clearRecommendations();
    }

    public void notifyExpandingState(Compostate<State, Action> compostate, HAction<Action> action, Compostate<State, Action> childCompostate) {
        // TODO: revisar tema 'targets' cuando cambiamos la RA y compostates
        childCompostate.setTargets(compostate.getTargets());
        //if (childCompostate.marked) //FIXME refactor comentado para compilar
            childCompostate.addTargets(childCompostate);
    }

    public void expansionDone(Compostate<State, Action> state, HAction<Action> action, Compostate<State, Action> child) {
        if (state.isControlled() && state.isStatus(Status.NONE) && !fullyExplored(state)) {
            open(state);
        }
    }

    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<Action> action, Compostate<State, Action> child) {
        if (!child.isLive() && !fullyExplored(child)) {
            open(child);
        }
    }

    public boolean fullyExplored(Compostate<State, Action> state) {
        return (state.getExploredActions().size() + state.getDiscardedActions().size()) == state.transitions.size();
        //puede ser que este cambio rompa casos si recommendation era null antes de ver todas las transiciones
        //return state.recommendations == null || state.recommendation == null;
    }
    
    public boolean hasUncontrollableUnexplored(Compostate<State, Action> state) {
        if (state.isControlled()) return false;
        return state.getExploredActions().size() < state.transitions.size();
        //uses that we remove controllable transitions from mixed states in buildTransitions
        //puede ser que este cambio rompa casos si recommendation era null antes de ver todas las transiciones
        //return state.recommendation != null && !state.recommendation.getAction().isControllable();
    }

    public void initialize(Compostate<State, Action> state) {
        state.live = false;
        for (Integer color : opens.keySet()) {
            state.inOpen.put(color, false);
        }
        // TODO no resolvimos targets
        state.targets = emptyList();
    }
}
