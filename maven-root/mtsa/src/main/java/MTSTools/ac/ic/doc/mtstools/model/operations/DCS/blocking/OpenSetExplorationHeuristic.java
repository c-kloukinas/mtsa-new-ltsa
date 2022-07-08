package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking;

import MTSTools.ac.ic.doc.commons.collections.BidirectionalMap;
import MTSTools.ac.ic.doc.commons.collections.InitMap;
import MTSTools.ac.ic.doc.commons.collections.QueueSet;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.abstraction.HeuristicMode;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.abstraction.*;

import java.util.*;

import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

import static java.util.Collections.emptyList;

public class OpenSetExplorationHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {

    /** Queue of open states, the most promising state should be expanded first.
     *  Key:index of LTS with marked states -> Value: Queue for that color */
    HashMap<Integer, Queue<Compostate<State, Action>>> opens;

    /** Abstraction used to rank the transitions from a state.
    *  Key:index of LTS with marked states -> Value: Queue for that color */
    HashMap<Integer, Abstraction<State,Action>> abstractions;

    DirectedControllerSynthesisBlocking<State,Action> dcs;

    /** Contains the marked states per color per LTS. */
    /** FIXME: a diferencia del 'markedStates', este tiene
     * en cuenta los distintos tipos de colores, y considera
     * completamente pintados de un color "c" a todos los LTSs
     * que no representen la guarantee "c".
     * Reconsiderar fuertemente renombrar esto y 'markedStates'.
     * */
    public Map<Integer, List<Set<State>>> defaultTargets;

    /** the target we are currently aiming the exploration to */
    Integer currentTargetColor = 0;
    Integer currentTargetLTSIndex;

    /** has the LTSIndex of all guarantees and assumptions */
    List<Integer> objectivesIndex;

    /** Initially dcs.guarantees. Updated to dcs.assumptions when it is clear there is no way to win by guarantees*/
    HashMap<Integer, Integer> currentObjectives;

    /** save the abstraction mode in case we need to reset for assumptions*/
    HeuristicMode mode;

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
        this.mode = mode;
        opens = new HashMap<>();
        abstractions = new HashMap<>();
        objectivesIndex = new ArrayList<>();
        objectivesIndex.addAll(dcs.guarantees.values());
        objectivesIndex.addAll(dcs.assumptions.values());
        currentTargetLTSIndex = dcs.guarantees.get(currentTargetColor); //get index of guarantee 0
        defaultTargets = buildDefaultTargets();
        currentObjectives = dcs.guarantees;

        //FIXME, this is only done here until it can be chosen from the FSP instead of hardcoded
        switch (mode){
            case Monotonic:
                System.err.println("Heuristic mode: MA");
                for (Integer color : objectivesIndex) {
                    //MA still isn't updated to handle multiple objectives
                    abstractions.put(color, new MonotonicAbstraction<State, Action>(/*color,*/ dcs.ltss, defaultTargets.get(color), dcs.base, dcs.alphabet));
                    opens.put(color, new PriorityQueue<>(new DefaultCompostateRanker<>()));
                    
                }
                break;
            case Ready:
                for (Integer color : objectivesIndex) {
                    abstractions.put(color, new ReadyAbstraction<>(color, dcs.ltss, defaultTargets.get(color), dcs.alphabet));
                    opens.put(color, new PriorityQueue<>(new ReadyAbstraction.CompostateRanker<State, Action>(color)));

                }
                System.err.println("Heuristic mode: RA");
                break;
            default:
                logger.severe("Mode desconocido: " + mode);
                break;
        }
    }

    /*this assumes updateOpen was called just before, so getNextState returns an action that was not previously explored*/
    public Pair<Compostate<State,Action>, HAction<Action>> getNextAction() {
        assert(!opens.get(currentTargetLTSIndex).isEmpty());
        Compostate<State,Action> state = getNextState(currentTargetLTSIndex);
        Recommendation<Action> recommendation = state.nextRecommendation(currentTargetLTSIndex);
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
        boolean aColorIsUnreachable = false;

        for (Integer it = 0; it< currentObjectives.size(); ++it) {
            Integer ltsIndex = currentObjectives.get((currentTargetColor + it)%(currentObjectives.size()));
            Queue<Compostate<State, Action>> open = opens.get(ltsIndex);
            updateOpen(ltsIndex);
            if (open.isEmpty()){
                aColorIsUnreachable = true;
                break;
            }
        }
        if (!aColorIsUnreachable){
            return true;
        }

        //there is a color that we can never reach
        if(currentObjectives == dcs.guarantees){
            System.out.println("It is not possible to win by fulfilling guarantees, will attempt to prove the " +
                    "assumptions false");
            currentObjectives = dcs.assumptions;
            currentTargetColor = 0;
            currentTargetLTSIndex = dcs.assumptions.get(currentTargetColor); //get index of assumption 0
            return somethingLeftToExplore();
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
            while(state == null || fullyExplored(state) || !state.isLive() || state.cantWinColor(color)){
                if(open.isEmpty()) return;
                state = getNextState(color);
            }
            assert(state.isEvaluated(color));

            Recommendation<Action> recommendation = state.peekRecommendation(color);
            assert(recommendation != null);
            if(!state.getExploredActions().contains(recommendation.getAction())){
                addToOpen(color, state);
                return;
            }else{
                while(state.peekRecommendation(color) != null &&
                        state.getExploredActions().contains(state.peekRecommendation(color).getAction())){
                    state.updateRecommendation(color);
                }
                if(state.peekRecommendation(color) != null){
                    addToOpen(color, state);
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

    private Map<Integer, List<Set<State>>> buildDefaultTargets() {
        var result = new HashMap<Integer, List<Set<State>>>();
        for (Integer objectiveLTSIndex : objectivesIndex) {
            List<Set<State>> coloredPerLts = new ArrayList<>();
            for (int ltsIndex = 0; ltsIndex < dcs.ltssSize; ltsIndex++) {
                Set<State> colored;
                if (objectiveLTSIndex == ltsIndex) {
                    colored = dcs.markedStates.get(ltsIndex);
                } else {
                    // All colored if it's not the guarantee's LTS
                    colored = dcs.ltss.get(ltsIndex).getStates();
                }
                coloredPerLts.add(colored);
            }
            result.put(objectiveLTSIndex, coloredPerLts);
        }
        return result;
    }
    
    public boolean addToOpen(Integer color, Compostate<State, Action> state) {
        state.inOpen.put(color, true);
        return opens.get(color).add(state);
    }

    public void setInitialState(Compostate<State, Action> state) {
        open(state);
        newState(state, null);
    }

    public void notifyStateIsNone(Compostate<State, Action> state) {
        if(!fullyExplored(state))
            open(state);
    }

    public void newState(Compostate<State, Action> state, Compostate<State, Action> parent) {
        if(parent != null){
            state.setTargets(parent.getTargets());
        }
        state.addTargets(state); //we always call addTargets, if the state is not marked, it will not be added to any list

        for (Abstraction<State,Action> abstraction : abstractions.values()) {
            abstraction.eval(state);
        }
        state.clearRA();
        if(currentObjectives == dcs.guarantees){
            for (Integer color : currentObjectives.values()){
                if (state.peekRecommendation(color) == null){
                    //the state has no way of reaching a marked state for this color of guarantee, thus it can only win by assumptions
                    state.markLoserForGuarantees();
                    break;
                }
            }
        }

        //the new state is explored next, if it is marked with the current color, we look for the next color in the future
        if(currentObjectives.size()>1){
            Set<Integer> marked = new HashSet<>();
            if(currentObjectives == dcs.guarantees){
                for(Integer i : state.markedByGuarantee){
                    marked.add(currentObjectives.get(i));
                }
            }else{
                for(Integer i : state.markedByAssumption){
                    marked.add(currentObjectives.get(i));
                }
            }
            if(marked.size() < currentObjectives.size()){//if this state has all the colors, there is no point in looking for the next one
                while(marked.contains(currentTargetLTSIndex)){
                    currentTargetColor = (currentTargetColor + 1)%(currentObjectives.size());
                    currentTargetLTSIndex = currentObjectives.get(currentTargetColor);
                }
            }
        }
    }

    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.live = false;
        state.clearRecommendations();
    }

    public void notifyExpandingState(Compostate<State, Action> parent, HAction<Action> action, Compostate<State, Action> state) {
        if(state.wasExpanded()){ // todo: understand this, i am copying the behavior of the code pre refactor
            state.setTargets(parent.getTargets());
            state.addTargets(state); //we always call addTargets, if the state is not marked, it will not be added to any list
        }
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
        return (state.getExploredActions().size() + state.getDiscardedActions().size()) >= state.transitions.size();
        //puede ser que este cambio rompa casos si recommendation era null antes de ver todas las transiciones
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
        state.targets = emptyList();

        state.vertices = new HashSet<>();
        state.edges = new BidirectionalMap<>();
        state.gapCache = new InitMap<>(HashMap.class);
        state.readyInLTS = new InitMap<>(HashSet.class);
    }
}
