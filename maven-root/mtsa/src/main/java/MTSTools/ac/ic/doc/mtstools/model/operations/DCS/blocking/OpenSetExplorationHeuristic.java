package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking;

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

    /** to easily access the LTSIndex of either guarantees of assumptions */
    HashMap<Integer, Integer> objectives;

    /** Only set to true after no way of winning by guarantees was found, and the abstractions were reset with assumptions. */
    Boolean checkingAssumptions = false;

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
        objectives = dcs.guarantees;
        currentTargetLTSIndex = objectives.get(currentTargetColor);
        defaultTargets = buildDefaultTargets();

        //FIXME, this is only done here until it can be chosen from the FSP instead of hardcoded
        switch (mode){
            case Monotonic:
                // System.err.println("Heuristic mode: MA");
                for (Integer color : objectives.values()) {
                    abstractions.put(color, new MonotonicAbstraction<State, Action>(/*color,*/ dcs.ltss, defaultTargets.get(color), dcs.base, dcs.alphabet));
                    opens.put(color, new PriorityQueue<>(new DefaultCompostateRanker<>()));
                    
                }
                break;
            case Ready:
                for (Integer color : objectives.values()) {
                    abstractions.put(color, new ReadyAbstraction<>(color, dcs.ltss, defaultTargets.get(color), dcs.alphabet));
                    opens.put(color, new PriorityQueue<>(new ReadyAbstraction.CompostateRanker<State, Action>(color)));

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

        for (Integer it = 0; it< opens.size(); ++it) {
            Integer color = (currentTargetColor + it)%(opens.size());
            Integer ltsIndex = objectives.get(color);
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
        if(!checkingAssumptions){
            System.out.println("It is not possible to win by fulfilling guarantees, will attempt to prove the " +
                    "assumptions false");
            setUpAssumptions();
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
            while(state == null || fullyExplored(state) || !state.isLive()){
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

    private void setUpAssumptions(){
        checkingAssumptions = true;
        objectives = dcs.assumptions;
        defaultTargets = buildDefaultTargets();
        for(Compostate<State,Action> s:dcs.compostates.values()){
            s.restartForOpenSet();
        }

        opens = new HashMap<>();
        abstractions = new HashMap<>();

        switch (mode){
            case Monotonic:
                // System.err.println("Heuristic mode: MA");
                for (Integer color : objectives.values()) {
                    abstractions.put(color, new MonotonicAbstraction<State, Action>(/*color,*/ dcs.ltss, defaultTargets.get(color), dcs.base, dcs.alphabet));
                    opens.put(color, new PriorityQueue<>(new DefaultCompostateRanker<>()));

                }
                break;
            case Ready:
                for (Integer color : objectives.values()) {
                    abstractions.put(color, new ReadyAbstraction<>(color, dcs.ltss, defaultTargets.get(color), dcs.alphabet));
                    opens.put(color, new PriorityQueue<>(new ReadyAbstraction.CompostateRanker<>(color)));

                }
                // System.err.println("Heuristic mode: RA");
                break;
            default:
                logger.severe("Mode desconocido: " + mode);
                break;
        }

        buildNewFrontierForASM();
    }

    private void buildNewFrontierForASM(){
        Set<Compostate<State,Action>> newFrontier = new HashSet<>();
        Compostate<State,Action> initial = dcs.getInitial();
        assert(initial.isStatus(Status.NONE)); //otherwise we shouldn't be exploring anymore
        newFrontier.add(initial);

        Queue<Compostate<State,Action>> toCheck = new ArrayDeque<>();
        toCheck.add(initial);
        while (!toCheck.isEmpty()){
            Compostate<State,Action> current = toCheck.remove();
            assert(current.isStatus(Status.NONE));
            newFrontier.add(current);
            for (Compostate<State, Action> child : current.getExploredChildrenCompostates()){
                if(child.isStatus(Status.NONE)){
                    toCheck.add(child);
                }
            }
        }

        for (Compostate<State,Action> s : newFrontier){
            newState(s); //evaluate all states that still need exploring with the new abstractions
        }
        open(initial); //open() recursively opens any needed states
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
        for (Integer g : objectives.keySet()) {
            List<Set<State>> coloredPerLts = new ArrayList<>();
            Integer guaranteeLtsIndex = objectives.get(g);
            for (int ltsIndex = 0; ltsIndex < dcs.ltssSize; ltsIndex++) {
                Set<State> colored;
                if (guaranteeLtsIndex == ltsIndex) {
                    colored = dcs.markedStates.get(ltsIndex);
                } else {
                    // All colored if it's not the guarantee's LTS
                    colored = dcs.ltss.get(ltsIndex).getStates();
                }
                coloredPerLts.add(colored);
            }
            result.put(guaranteeLtsIndex, coloredPerLts);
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
