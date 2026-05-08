package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.*;

import java.util.*;

public class TransitionsExplorationHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {
    /**
     * Same as OpenSetExplorationHeuristic but we always have all states in the open queue,
     * even if they have a successor that is being explored.
     * Thus comparing all "best transition" from all states at all times
     * */
    /** Queue of open states, the most promising state should be expanded first. */
    Queue<Compostate<State, Action>> open;

    /** Abstraction used to rank the transitions from a state. */
    public OneCompostateAbstraction<State,Action> abstraction;

    DirectedControllerSynthesisGR1<State,Action> dcs;

    private List<Set<State>> knownMarked;
    private List<Set<State>> goals;

    public TransitionsExplorationHeuristic(
            DirectedControllerSynthesisGR1<State,Action> dcs,
            AbstractionMode mode) {

        Comparator<Compostate<State, Action>> compostateRanker = new DefaultCompostateRanker<>();
        this.dcs = dcs;
        this.knownMarked = new ArrayList<>(dcs.ltssSize); // TODO check if this is correct
        this.goals = new ArrayList<>(dcs.ltssSize);
        for (int lts = 0; lts < dcs.ltssSize; ++lts){
            this.knownMarked.add(new HashSet<>());
            this.goals.add(new HashSet<>());
        }

        switch (mode){
            case Monotonic:
                abstraction = new MonotonicAbstraction<>(dcs);
                System.err.println("Using MonotonicAbstraction");
                break;
            case Ready:
                abstraction = new ReadyAbstraction<>(dcs.ltss, dcs.defaultTargets, dcs.alphabet);
                compostateRanker = new ReadyAbstraction.CompostateRanker<>();
                System.err.println("Using ReadyAbstraction");
                break;
            case Debugging:
                abstraction = new DebuggingAbstraction<>();
                System.err.println("Using DebuggingAbstraction");
                break;
            case Random:
                abstraction = new RandomAbstraction<>(dcs.seed);
                System.err.println("Using RandomAbstraction with seed: " + dcs.seed);
                break;
        }
        open = new PriorityQueue<>(compostateRanker);
    }

    public TransitionsExplorationHeuristic(DirectedControllerSynthesisGR1<State, Action> dcs,
                                           String mlModelPath, AbstractionMode mode) {

        this(dcs, mode);
        switch (mode){
            case ML_compostateConcrete:
                abstraction = new MLCompostateConcrete<>(dcs, mlModelPath);
                System.err.println("Using MLCompostateConcrete with model: " + mlModelPath);
                break;
            case ML_compostateFeatures:
                abstraction = new MLCompostateFeatures<>(dcs, mlModelPath);
                System.err.println("Using MLCompostateFeatures with model: " + mlModelPath);
                break;
            case ML_transition:
                abstraction = new MLTransition<>(dcs, mlModelPath);
                System.err.println("Using MLTransition with model: " + mlModelPath);
                break;
            case ML_RA:
                abstraction = new ML_RA(dcs, mlModelPath);
                System.err.println("Using ML_RA with model: " + mlModelPath);
                break;
            default:
                throw new IllegalArgumentException("Invalid abstraction mode for ML model: " + mode);
        }

    }

    public Pair<Compostate<State,Action>, HAction<Action>> getNextStep() {
        Compostate<State,Action> state = getNextState();
        Recommendation<State, Action> recommendation = state.nextRecommendation();
        // evaluate the child if it was not evaluated yet, this is necessary to get the correct recommendation for the next step
        if (recommendation.getChild() != null && !recommendation.getChild().isEvaluated()) { // RA does not set child
            abstraction.eval(recommendation.getChild());
        }
        return new Pair<>(state, recommendation.getAction());
    }

    public Compostate<State,Action> getNextState() {
        while (!open.isEmpty()) {
            Compostate<State,Action> candidate = open.remove();
            candidate.inExplorationList = false;

            if (candidate.isExpandable()) {
                return candidate;
            }
        }
        return null;
    }

    public boolean somethingLeftToExplore() {
        return !open.isEmpty();
    }

    /** Adds this state to the open queue (reopening it if was previously closed). */
    public boolean open(Compostate<State,Action> state) {
        // System.err.println("opening" + state);
        boolean result = false;

        if(!state.isStatus(Status.NONE))
            return false;

        state.live = true;
        if (!state.inExplorationList) {
            result = addToOpen(state);

            // we are reopening a state, thus we reestablish it's exploredChildren *too*
            if (state.hasStatusChild(Status.NONE)) {
                for (Pair<HAction<Action>, Compostate<State, Action>> transition : state.getExploredChildren()) {
                    Compostate<State, Action> child = transition.getSecond();

                    if (!child.isEvaluated())
                        abstraction.eval(child);

                    if (child.isExpandable())
                        result |= open(child);
                }
            }
        }
        return result;
    }

    public boolean addToOpen(Compostate<State, Action> state) {
        // do not add states that are not NONE
        if(!state.isStatus(Status.NONE))
            return false;

        state.inExplorationList = true;
        return open.add(state);
    }

    public void setInitialState(Compostate<State, Action> state) {
        newState(state);
        open(state);
    }

    public void newState(Compostate<State, Action> state) {
        abstraction.eval(state);
    }

    public void notifyStateIsNone(Compostate<State, Action> state) {
        if(!state.isEvaluated()){
            abstraction.eval(state);
        }

        if(!fullyExplored(state)){
            open(state);
        }
    }

    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.live = false;
        // lazy deletion from the open queue, we will remove it when we pop it from the queue in getNextState
        state.inExplorationList = false;
    }

    public void expansionDone(Compostate<State, Action> state, HAction<Action> action, Compostate<State, Action> child) {
        if (state.isStatus(Status.NONE)) {
            notifyStateIsNone(state);
        }

        if (child.isStatus(Status.NONE)) {
            notifyStateIsNone(child);
        }
    }

    public void notifyExpansionDidntFindAnything(Compostate<State, Action> state, HAction<Action> action, Compostate<State, Action> child) {
        if (state.isStatus(Status.NONE)) {
            notifyStateIsNone(state);
        }

        if (child.isStatus(Status.NONE)) {
            notifyStateIsNone(child);
        }
    }

    public boolean fullyExplored(Compostate<State, Action> state) {
        return state.isEvaluated() && !state.hasValidRecommendation();
    }
}
