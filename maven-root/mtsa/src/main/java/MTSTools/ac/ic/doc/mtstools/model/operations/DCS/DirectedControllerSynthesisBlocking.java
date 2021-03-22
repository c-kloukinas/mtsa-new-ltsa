package MTSTools.ac.ic.doc.mtstools.model.operations.DCS;

import MTSTools.ac.ic.doc.commons.collections.BidirectionalMap;
import MTSTools.ac.ic.doc.commons.collections.InitMap;
import MTSTools.ac.ic.doc.commons.collections.InitMap.Factory;
import MTSTools.ac.ic.doc.commons.collections.QueueSet;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;

import java.util.*;
import java.util.Map.Entry;

import static java.util.Collections.*;
import static org.junit.Assert.*;

import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;


/** This class contains the logic to synthesize a controller for
 *  a deterministic environment using an informed search procedure. */
public class DirectedControllerSynthesisBlocking<State, Action> extends DirectedControllerSynthesis<State, Action>{

    /** Constant used to represent an infinite distance to the goal. */
    public static final int INF = Integer.MAX_VALUE;

    /** Constant used to represent an undefined distance to the goal. */
    public static final int UNDEF = -1;

    /** Indicates the abstraction to use in order to compute the heuristic. */
    public static AbstractionMode mode = AbstractionMode.Ready;

    /** List of LTS that compose the environment. Note that the marked ltss are a prefix of the list! */
    public List<LTS<State,Action>> ltss;

    /** The number of intervening LTSs. */
    public int ltssSize;

    /** Set of controllable actions. */
    public Set<Action> controllable;

    /** Environment alphabet (implements perfect hashing for actions). */
    public Alphabet<Action> alphabet;

    /** Set of transitions enabled by default by each LTS. */
    private TransitionSet base;

    /** Auxiliary transitions allowed by a given compostate. */
    public TransitionSet allowed;

    /** Last states used to update the allowed transitions. */
    public List<State> facilitators;

    /** Abstraction used to rank the transitions from a state. */
    private Abstraction<State, Action> abstraction;

    /** Cache of heuristic states ordered by creation order (used for perfect hashing). */
    public List<HState<State, Action>> stash;

    /** Cache of heuristic states used to reduce dynamic allocations. */
    private Map<Integer, HashMap<State, Integer>> cache;

    /** Queue of open states, the most promising state should be expanded first. */
    public Queue<Compostate<State, Action>> open;

    /** Cache of states mapped from their basic components. */
    public Map<List<State>,Compostate<State, Action>> compostates;

    /** List of reachable states after a transition (used during expansion). */
    private Deque<Set<State>> transitions;

    /** Set of visited during iteration. */
    private Set<Compostate<State, Action>> visited;

    //----------------***************

    private Set<Compostate<State, Action>> loop;

    /** HashMap < guaranteeNumber, ltsIndexInLtss > */
    public HashMap<Integer, Integer> guarantees;
    /** HashMap < assumptionNumber, ltsIndexInLtss > */
    public HashMap<Integer, Integer> assumptions;
    public List<Set<Compostate<State, Action>>> composByGuarantee;
    public List<Set<Compostate<State, Action>>> notComposByAssumption;

    /** The strategies we use to build the controller following Nir's triple fixpoint */
    /** HashMap<loopID, Y[j][r] -> Set<Compostate>  >*/
    private HashMap<Integer, HashMap<Integer, HashMap<Integer, Set<Compostate<State, Action>>>> > stratY;
    /** HashMap<loopID, X[j][r][i] -> Set<Compostate>  >*/
    private HashMap<Integer, HashMap<Integer, HashMap<Integer, HashMap<Integer, Set<Compostate<State, Action>>>>> > stratX;

    /** Used to identify each completely marked controlable loop. */
    private int loopID;
    //----------------***********

    /** Directed acyclic graph from a successor state to a precursor state. */
    private BidirectionalMap<Compostate<State, Action>, Compostate<State, Action>> dag;

    /** List of ancestor states considered during the construction of the dag. */
    private List<Compostate<State, Action>> auxiliarListStates;

    /** Contains the marked states per LTS. */
    public List<Set<State>> defaultTargets;

    /** Initial state. */
    private Compostate<State, Action> initial;

    /** Statistic information about the procedure. */
    private final Statistics statistics = new Statistics();

    /** Logger */
    private final Logger logger = Logger.getLogger(DirectedControllerSynthesisBlocking.class.getName());


    /** This method starts the directed synthesis of a controller.
     *  @param ltss, a list of MarkedLTSs that compose the environment.
     *  @param controllable, the set of controllable actions.
     *  @param reachability, a boolean indicating whether to pursue reachability or liveness.
     *  @param guarantees, a list of LTS Formulas representing guarantees
     *  @param assumptions, a list of LTS Formulas representing assumptions
     *  @return the controller for the environment in the form of an LTS that
     *      when composed with the environment reaches the goal, only by
     *      enabling or disabling controllable actions and monitoring
     *      uncontrollable actions. Or null if no such controller exists. */
    public LTS<Long,Action> synthesize(
        List<LTS<State, Action>> ltss,
        Set<Action> controllable,
        boolean reachability,
        HashMap<Integer, Integer> guarantees,
        HashMap<Integer, Integer> assumptions)
    {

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
        logger.setLevel(Level.WARNING);
        handler.setLevel(Level.WARNING);

        //
        this.ltss = ltss;
        this.ltssSize = ltss.size();
        this.controllable = controllable;
        /** Indicates whether the procedure tries to reach a goal state (by default we look for live controllers). */

        statistics.clear();
        statistics.start();

        open = new PriorityQueue<>();

        compostates = new HashMap<>();
        transitions = new ArrayDeque<>(ltss.size());
        visited = new HashSet<>();
        loop = new HashSet<>();
        dag = new BidirectionalMap<>();
        auxiliarListStates = new ArrayList<>();
        /** List of descendants of an state (used to close unnecessary descendants). */
        Deque<Compostate> descendants = new ArrayDeque<>();

        alphabet = new Alphabet(this, ltss);
        base = new TransitionSet(alphabet);
        this.guarantees = guarantees;
        this.assumptions = assumptions;
        checkGuarantees();
        allowed = base.clone();
        defaultTargets = buildDefaultTargets();
        composByGuarantee = new ArrayList<>();
        for (int i = 0; i < guarantees.size(); i++) {
            composByGuarantee.add(new HashSet<>());
        }
        notComposByAssumption = new ArrayList<>();
        for (int i = 0; i < assumptions.size(); i++) {
            notComposByAssumption.add(new HashSet<>());
        }
        loopID = 1;
        stratY = new HashMap<>();
        stratX = new HashMap<>();

        stash = new ArrayList<>(ltss.size());
        cache = new HashMap<>();
        // FIXME, this is only done here until it can be chosen from the FSP instead of hardcoded
        mode = AbstractionMode.Ready;
        abstraction = mode == AbstractionMode.Monotonic ? new MonotonicAbstraction() : new ReadyAbstraction();
        abstraction = new DebuggingAbstraction();

        initial = buildInitialState();
        if(initial.isStatus(Status.NONE)) initial.open();

        while (!open.isEmpty() && initial.isStatus(Status.NONE)) {

            Compostate next = open.remove();
            evaluate(next);
            doOpen(next);
        }

        assertFalse("Finished because open was empty, shouldn't be the case", initial.isStatus(Status.NONE));

        statistics.end();

        LTS<Long,Action> result;

        if(isGoal(initial)){
            result = buildController();
        } else {
            result = null;
        }

        return result;
    }

    private void checkGuarantees(){
        for(Integer gIndex : guarantees.values()){
            LTS<State, Action> lts = ltss.get(gIndex);
            assertNoAsterisk(lts);
        }
        for(Integer aIndex : assumptions.values()){
            LTS<State, Action> lts = ltss.get(aIndex);
            assertNoAsterisk(lts);
        }
    }

    private void assertNoAsterisk(LTS<State, Action> lts){
        for(State s : lts.getStates()) {
            for (Pair<Action, State> transition : lts.getTransitions(s)) {
                Action a = transition.getFirst();
                assertNotSame("guarantees and assumptions cant have asterisks", "*", a);
            }
        }
    }

    /** Returns a list of marked states per LTS. */
    private List<Set<State>> buildDefaultTargets() {
        List<Set<State>> result = new ArrayList<>();
        for (int i = 0; i < ltssSize; ++i) {
            LTS<State,Action> lts = ltss.get(i);
            Set<State> markedStates = new HashSet<>();
            if (lts instanceof MarkedLTSImpl) {
                markedStates.addAll(((MarkedLTSImpl<State,Action>)lts).getMarkedStates());
            } else {
                markedStates.addAll(lts.getStates());
                markedStates.remove(-1L); // -1 is never marked since it is used to represent errors
            }
            result.add(markedStates);
        }
        return result;
    }


    /** Returns the statistic information about the procedure. */
    public Statistics getStatistics() {
        return statistics;
    }


    /** Creates (or retrieves from cache) a state in the composition given
     *  a list with its base components.
     *  @param states, a list of states with one state per LTS in the
     *         environment, the position of each state in the list (its index)
     *         reflects to which LTS that state belongs. */
    private Compostate buildCompostate(List<State> states) {
        Compostate result = compostates.get(states);
        if (result == null) {
            result = new Compostate(this, states);
            compostates.put(states, result);
            statistics.incExpanded();
        }
        return result;
    }


    /** Creates the controller's initial state. */
    private Compostate buildInitialState() {
        List<State> states = new ArrayList<>(ltss.size());
        for (LTS<State,Action> lts : ltss)
            states.add(lts.getInitialState());
        Compostate initialComp = buildCompostate(states); // for non-deterministic LTS I need the tau-closure as a set of initial states
        if (initialComp.markedByGuarantee.size() > 0)
            initialComp.addTargets(initialComp);
        initialComp.setDepth(0);

        abstraction.eval(initialComp);
        if(isError(initialComp)){
            setError(initialComp);
            logger.finer("Initial compostate " + initialComp.toString() + " is an error");
        }

        return initialComp;
    }


    /** Evaluates through the heuristic the next state to be opened (if necessary). */
    private void evaluate(Compostate compostate) {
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
            Recommendation recommendation = compostate.nextRecommendation();
            expand(compostate, recommendation);
            if (compostate.isControlled() && compostate.hasValidRecommendation() && compostate.isStatus(Status.NONE))
                compostate.open();
        }
    }


    /** Expands a state following a given recommendation from a parent compostate.
     *  Internally this populates the transitions and expanded lists. */
    private void expand(Compostate compostate, Recommendation recommendation) {
        HAction action = recommendation.getAction();
        Compostate childCompostate = buildCompostate(getChildStates(compostate, action));
        compostate.addChild(action, childCompostate);
        childCompostate.addParent(action, compostate);

        childCompostate.setTargets(compostate.getTargets());
        if (childCompostate.markedByGuarantee.size() > 0)
            childCompostate.addTargets(childCompostate);
        if (!childCompostate.isEvaluated())
            abstraction.eval(childCompostate);
        if (isError(childCompostate)){
            setError(childCompostate);
            logger.finer("Expanding child compostate " + childCompostate.toString() + " is an error");
        }

        explore(compostate, recommendation, childCompostate);
    }

    private List<State> getChildStates(Compostate compostate, HAction<Action> action) {
        List<State> parentStates = compostate.getStates();
        int size = parentStates.size();
        for (int i = 0; i < size; ++i) {
            Set<State> image = ltss.get(i).getTransitions(parentStates.get(i)).getImage(action.getAction());
            if (image == null || image.isEmpty()) {
                if (ltss.get(i).getActions().contains(action.getAction())) { // tau does not belong to the lts alphabet, yet it may have a valid image, but I do not want taus at this stage
                    transitions.clear();
                    logger.severe("Invalid action: " + action);
                    return null; // do not expand a state through an invalid action
                }
                image = singleton(parentStates.get(i));
            }
            transitions.add(image);
        }
        List<State> childStates = new ArrayList<>();
        for (Set<State> singleton : transitions) // Note: Cartesian product for non-deterministic systems
            childStates.add(singleton.iterator().next());
        transitions.clear();
        return childStates;
    }

    private static <T> Set<T> newHashSet(T element) {
        Set<T> set = new HashSet<>();
        set.add(element);
        return set;
    }

    /** Opens a given child state following a recommendation from a parent.
     *  This method distinguishes between reachability and liveness.
     *  If the child to "open" is a goal (or closes a loop over a marked state)
     *  it propagates the goal through the ancestors. If the child is an error
     *  (or closes a loop over non-marked states) it propagates an error.
     *  If the child is already live this method does nothing, otherwise the
     *  child is evaluated with the heuristic and opened. */
    private void explore(Compostate<State, Action> parent,
                         Recommendation<Action> recommendation,
                         Compostate<State, Action> child) {
        assert(!isError(parent) && !isGoal(parent));  //the parent should be NONE, otherwise exploring is useless
        logger.fine(parent.toString() + " -> " + recommendation.toString() + " -> " + child.toString());
        if (isError(child) ){
            propagateError(newHashSet(child), newHashSet(parent));

        } else if (isGoal(child) ){
            propagateGoal(newHashSet(child), newHashSet(parent));

        } else if(closingALoop(child, parent)){
            gatherLoopStates(child);
            Set<Compostate<State, Action>> c;

            if(!canBeWinningLoop(loop)){
                c = findNewErrors();
                if(c.size()>0) propagateError(c, null);
            }else{
                c = findNewGoals();
                if(c.size()==0){
                    c = findNewErrors();
                    if(c.size()>0) propagateError(c, null);
                }else{
                    propagateGoal(c, null);
                }
            }

        } else { // otherwise we keep exploring
            if (!child.isLive()) {
                expandChild(child);
            }
        }

        clearLoopDetection();
    }

    private boolean canBeWinningLoop(Set<Compostate<State, Action>> c){
        Set<Integer> markedInLoop = new HashSet<>();
        for(Compostate<State, Action> comp : c){
            markedInLoop.addAll(comp.markedByGuarantee);
            if(!comp.markedByAssumption.isEmpty()) return true;
        }
        return markedInLoop.size() == guarantees.size();
    }

    private Set<Compostate<State, Action>> playerCanForceWinMax(Set<Compostate<State, Action>> c, boolean allowNones){
        Set<Compostate<State, Action>> k = new HashSet<>(c);
        auxiliarListStates.addAll(c);

        int old_size = -1;

        while(old_size != k.size()){
            old_size = k.size();

            for (int i = 0; i < auxiliarListStates.size(); ++i) {
                Compostate<State, Action> state = auxiliarListStates.get(i);

                if(!playerCanForce(state, k, allowNones, c)){
                    k.remove(state);
                    auxiliarListStates.remove(state);
                }
            }
        }

        auxiliarListStates.clear();
        logger.fine("playerCanForceWin with allowNones = " + allowNones + " and c = " + c.toString() + "\n\t\t\t - is = " + k.toString());
        return k;
    }

    /**checks if the player can force any of set target, Goals or (if allowNones) any Nones outside of nonesNotWanted */
    private boolean playerCanForce(Compostate<State, Action> v,
                                   Set<Compostate<State, Action>> target,
                                   boolean unexploredAreGoals,
                                   Set<Compostate<State, Action>> nonesInLoop) {
        boolean hasControllableToUnexplored = false;
        boolean hasUncontrollableToUnexplored = false;
        boolean hasUncontrollableToTargetOrGoal = false;

        if(v.hasValidRecommendation()){
            if(v.hasValidUncontrollableRecommendation()){
                hasUncontrollableToUnexplored = true;
            } else{
                hasControllableToUnexplored = true;
            }
        }

        for (Compostate child : v.getChildrenExploredThroughUncontrollable()) {
            if(child.isStatus(Status.ERROR)){
                return false;
            }else{
                if(target.contains(child) || child.isStatus(Status.GOAL)) hasUncontrollableToTargetOrGoal = true;
                if(!nonesInLoop.contains(child) && child.isStatus(Status.NONE)) {
                    if(!unexploredAreGoals) return false;
                    hasUncontrollableToUnexplored = true;
                }
                if(nonesInLoop.contains(child) && !target.contains(child) && child.isStatus(Status.NONE)) return false;
            }
        }

        if(hasUncontrollableToUnexplored){
            return unexploredAreGoals;
        }else if(hasUncontrollableToTargetOrGoal){
            return true;
        }

        if(hasControllableToUnexplored && unexploredAreGoals) return true;

        for (Compostate child : v.getChildrenExploredThroughControllable()) {
            if(target.contains(child) || child.isStatus(Status.GOAL)) return true;
            if(!nonesInLoop.contains(child) && child.isStatus(Status.NONE) && unexploredAreGoals) return true;
        }

        return false;
    }

    private Set<Compostate<State, Action>> playerCanForceSetIn1Step(Set<Compostate<State, Action>> c,
                                                     Set<Compostate<State, Action>> target,
                                                     boolean allowNones,
                                                     Set<Compostate<State, Action>> presentLoop){
        Set<Compostate<State, Action>> result = new HashSet<>();
        for (Compostate<State, Action> state : c){
            if (playerCanForce(state,target,allowNones,presentLoop)) result.add(state);
        }

//        logger.fine("playerCanForceSetIn1Step with allowNones = " + allowNones + ", target = " + target.toString() + " and c = " + c.toString() + "\n is = " + result.toString());
        return result;
    }

    private Set<Compostate<State, Action>> findNewGoals() {
        logger.finest("we are gatheringGoals with c: " + loop.toString());

        Set<Compostate<State, Action>> newGoals = tripleFixPoint(loop, true, false);
        logger.finest("newGoals: " + newGoals.toString());
        for(Compostate<State, Action> state:newGoals){
            setGoal(state, null);
            state.setLoopID(loopID);
            state.setBestDistToWinLoop(0);
        }

        if(newGoals.size()!=0){
            ++loopID;
        }
        for (Compostate state:loop){
            if(!newGoals.contains(state) && state.hasValidRecommendation()) state.open();
        }
        return newGoals;
    }


    /**funciona porque ya se sabe que o no tiene todos los markings dentro del loop, o gatherGoal dio vacio*/
    private Set<Compostate<State, Action>> findNewErrors() {
        logger.finer("we are gatheringErrors with loop: " + loop.toString());

        Set<Compostate<State, Action>> c = new HashSet<>(loop);
        int previous_size = 0;
        while(previous_size != c.size()) {
            previous_size = c.size();
            c.removeIf(state -> hasControllableWayOut(state,c));
        }

        Set<Compostate<State, Action>> trueErrors = c;
        Set<Compostate<State, Action>> p = new HashSet<>(loop);
        if(canBeWinningLoop(c)) { //if our optimization to avoid the fixPoint doesn't work, we do the fixpoint
            Set<Compostate<State, Action>> allZ = tripleFixPoint(loop, false, true);
            p.removeAll(allZ);
            trueErrors = p;
        }

        logger.finer("newErrors: " + trueErrors.toString());
        for(Compostate<State, Action> state:trueErrors){
            setError(state);
        }
        for (Compostate<State, Action> state:loop){
            if(!trueErrors.contains(state) && state.hasValidRecommendation()) state.open();
        }

        return trueErrors;
    }

    /** adapted idea from Synthesis of Reactive(1) Designs Nir Piterman, Amir Pnueli, and Yaniv Sa’ar also used in buildController*/
    private Set<Compostate<State, Action>> tripleFixPoint(Set<Compostate<State, Action>> c, boolean setR, boolean unexploredAreGoals) {
        int n = guarantees.size();

        Set<Compostate<State, Action>> z = new HashSet<>(c);
        int previous_sizeZ = 0;

        //fixpointZ
        while(previous_sizeZ != z.size()){
            stratY.put(loopID,  new HashMap<>());
            stratX.put(loopID,  new HashMap<>());
            previous_sizeZ = z.size();
            for(int j=0; j<n; ++j){
                int r=1;
                Set<Compostate<State, Action>> y = new HashSet<>();
                Set<Compostate<State, Action>> start;

                //fixpointY
                int previous_size_y = 1;
                while(previous_size_y != y.size()) {
                    previous_size_y = y.size();
                    Set<Compostate<State, Action>> coxY = playerCanForceSetIn1Step(c, y, unexploredAreGoals, c);
                    start = new HashSet<>(composByGuarantee.get(j));
                    start.retainAll(c);
                    start = playerCanForceSetIn1Step(start, z, unexploredAreGoals, c);
                    start.addAll(coxY);
                    y = new HashSet<>(start);

                    for (int i = 0; i<assumptions.size(); ++i){
                        //fixpointX
                        Set<Compostate<State, Action>> x = new HashSet<>(c);
                        int previous_sizeX = 0;
                        while(previous_sizeX != x.size()) {
                            previous_sizeX = x.size();
                            x = playerCanForceSetIn1Step(z, x, unexploredAreGoals, c);
                            x.retainAll(notComposByAssumption.get(i));
                            x.addAll(start);
                        }
                        if(setR){
                            if(!stratX.get(loopID).containsKey(j)) stratX.get(loopID).put(j,new HashMap<>());
                            if(!stratX.get(loopID).get(j).containsKey(r)) stratX.get(loopID).get(j).put(r,new HashMap<>());
                            stratX.get(loopID).get(j).get(r).put(i, x);
                        }
                        y.addAll(x);
                    }

                    if(setR){
                        if(!stratY.get(loopID).containsKey(j)) stratY.get(loopID).put(j,new HashMap<>());
                        stratY.get(loopID).get(j).put(r, y);
                    }
                    ++r;
                }

                z = new HashSet<>(y);
            }
        }

        if(setR){
            //all compostates in z should have a stratY for every guarantee j with some r
            for(Compostate<State, Action> s : z){
                for(int j=0; j<n; ++j){
                    boolean isInAny = false;
                    for(int r : stratY.get(loopID).get(j).keySet()){
                        if(stratY.get(loopID).get(j).get(r).contains(s)) isInAny=true;
                    }
                    assertTrue("state "+s.toString()+" in z is not in stratY with j: "+j, isInAny);
                }
            }
        }

        return z;
    }


    private void propagateGoal(Set<Compostate<State, Action>> newGoals, Set<Compostate<State, Action>> parent) {
        logger.finest("we are propagatingGoals from: " + newGoals.toString());
        Set<Compostate<State, Action>> toCheck = new HashSet<>();
        if (parent == null) {
            for (Compostate<State, Action> state : newGoals) {
                toCheck.addAll(state.getParentsOfStatus(Status.NONE));
            }
        } else {
            toCheck.addAll(parent);
        }

        Set<Compostate<State, Action>> propagatedGoals = new HashSet<>();
        Set<Compostate<State, Action>> statesToReopen = new HashSet<>();
        Set<Compostate<State, Action>> toCheckLoop = new HashSet<>();

        while (!toCheck.isEmpty() || !toCheckLoop.isEmpty()){
            while (!toCheck.isEmpty()) {
                Compostate<State, Action> current = toCheck.iterator().next();
                toCheck.remove(current);

                if (playerCanForce(current, new HashSet<>(), false, new HashSet<>())) { //player can force Goal
                    setGoal(current, null);
                    current.setLoopID(0);
                    propagatedGoals.add(current);
                    toCheck.addAll(current.getParentsOfStatus(Status.NONE));
                    updateDistanceToWinLoop(current);
                    toCheckLoop.remove(current);
                }else {
                    toCheckLoop.add(current);
                }
            }

            if(!toCheckLoop.isEmpty()) {
                Compostate<State, Action> current = toCheckLoop.iterator().next();
                toCheckLoop.remove(current);
                if (closingALoop(current, current)) {
                    gatherLoopStates(current);
                    Set<Compostate<State, Action>> winningLoop = findNewGoals();

                    for (Compostate<State, Action> s : winningLoop) {
                        propagatedGoals.add(s);
                        toCheck.addAll(s.getParentsOfStatus(Status.NONE));
                    }
                }
                if (current.isStatus(Status.NONE)) statesToReopen.add(current);
            }
        }

        statesToReopen.removeAll(propagatedGoals);
        for(Compostate<State, Action> state : statesToReopen){
            if(state.hasValidRecommendation() && state.isStatus(Status.NONE)){
                state.open();
            }
        }

        logger.finest("Propagated goal to: " + propagatedGoals.toString());
    }


    private void propagateError(Set<Compostate<State, Action>> newErrors, Set<Compostate<State, Action>> parent) {
        logger.finer("we are propagatingErrors from: " + newErrors.toString());
        Set<Compostate<State, Action>> toCheck = new HashSet<>();
        if(parent == null){
            for (Compostate<State, Action> state : newErrors) {
                toCheck.addAll(state.getParentsOfStatus(Status.NONE));
            }
        }else{
            toCheck.addAll(parent);
        }

        Set<Compostate<State, Action>> propagatedErrors = new HashSet<>();
        Set<Compostate<State, Action>> statesToReopen = new HashSet<>();
        Set<Compostate<State, Action>> toCheckLoop = new HashSet<>();

        while (!toCheck.isEmpty() || !toCheckLoop.isEmpty()){
            while (!toCheck.isEmpty()) {
                Compostate<State, Action> current = toCheck.iterator().next();
                toCheck.remove(current);

                if(forcedToError(current)){ //ambient can force error from current
                    setError(current);
                    propagatedErrors.add(current);
                    toCheck.addAll(current.getParentsOfStatus(Status.NONE));
                    toCheckLoop.remove(current);
                }else {
                    toCheckLoop.add(current);
                }
            }

            if(!toCheckLoop.isEmpty()) {
                Compostate<State, Action> current = toCheckLoop.iterator().next();
                toCheckLoop.remove(current);
                if (closingALoop(current, current)) {
                    gatherLoopStates(current);
                    Set<Compostate<State, Action>> winningLoop = findNewErrors();

                    for (Compostate<State, Action> s : winningLoop) {
                        propagatedErrors.add(s);
                        toCheck.addAll(s.getParentsOfStatus(Status.NONE));
                    }
                }
                if (current.isStatus(Status.NONE)) statesToReopen.add(current);
            }
        }

        statesToReopen.removeAll(propagatedErrors);
        for(Compostate<State, Action> state : statesToReopen){
            if(state.hasValidRecommendation()){
                state.open();
            }
        }

        logger.finer("Propagated error to: " + propagatedErrors.toString());
    }

    private Set<Compostate<State, Action>> ambientCanForceLoseMax(Set<Compostate<State, Action>> c, boolean unexploredAreGoals) {
        Set<Compostate<State, Action>> k = new HashSet<>(c);
        auxiliarListStates.addAll(c);

        int old_size = -1;

        while(old_size != k.size()){
            old_size = k.size();

            for (int i = 0; i < auxiliarListStates.size(); ++i) {
                Compostate<State, Action> state = auxiliarListStates.get(i);

                if(!ambientCanForce(state, k, unexploredAreGoals, c)){
                    k.remove(state);
                    auxiliarListStates.remove(state);
                }
            }
        }

        auxiliarListStates.clear();
        logger.fine("ambientCanForceLose with allowNones = " + unexploredAreGoals + " and c = " + c.toString() + "\n\t\t\t - is = " + k.toString());
        return k;
    }

    private boolean ambientCanForce(Compostate<State, Action> v,
                                    Set<Compostate<State, Action>> target,
                                    boolean unexploredAreGoals,
                                    Set<Compostate<State, Action>> nonesInLoop) {
        boolean hasControllableToUnexplored = false;
        boolean hasUncontrollableToUnexplored = false;

        if (v.hasValidRecommendation()) {
            if (v.hasValidUncontrollableRecommendation()) {
                hasUncontrollableToUnexplored = true;
            } else {
                hasControllableToUnexplored = true;
            }
        }

        for (Compostate<State, Action> child : v.getChildrenExploredThroughUncontrollable()) {
            if (child.isStatus(Status.ERROR) || target.contains(child)) {
                return true;
            } else {
                if(child.isStatus(Status.NONE)){
                    if (!nonesInLoop.contains(child)) {
                        hasUncontrollableToUnexplored = true;
                    }
                }
            }
        }

        if (hasUncontrollableToUnexplored && !unexploredAreGoals) {
            return true;
        }else{
            if(v.getChildrenExploredThroughUncontrollable().size()>0) return false;
        }
        //no hay ninguna u
        if (hasControllableToUnexplored && unexploredAreGoals) return false;

        boolean hasControllableToTarget = false;
        for (Compostate child : v.getChildrenExploredThroughControllable()) {
            if (target.contains(child) || child.isStatus(Status.ERROR) || (!nonesInLoop.contains(child) && !unexploredAreGoals && child.isStatus(Status.NONE))){
                hasControllableToTarget = true;
            }else{
                return false;
            }
        }

        return hasControllableToTarget;
    }

    private boolean canForceOutside(
            Compostate<State, Action> state,
            Set<Compostate<State, Action>> ancestors) {
        boolean canAvoidAncestors = true;
        for (Compostate<State, Action> child : state.getChildrenExploredThroughUncontrollable()) {
            if(ancestors.contains(child)) {
                canAvoidAncestors = false;
                break;
            }
        }

        return state.hasValidRecommendation() && canAvoidAncestors;
    }

    private boolean updateDistanceToWinLoop(Compostate<State, Action> state) {
        boolean rta = false;
        int maxUncontrollableDist = -1;
        int minControllableDist = INF;
        int distToWinLoopState = state.getBestDistToWinLoop();

        for (Compostate<State, Action> child : state.getChildrenExploredThroughUncontrollable()) {
            int distToWinLoopChild = child.getBestDistToWinLoop();
            maxUncontrollableDist = Math.max(distToWinLoopChild, maxUncontrollableDist);
        }

        if(maxUncontrollableDist==-1){
            for (Compostate<State, Action> child : state.getChildrenExploredThroughControllable()) {
                int distToWinLoopChild = child.getBestDistToWinLoop();
                if(distToWinLoopChild == -1) continue;
                minControllableDist = Math.min(distToWinLoopChild, minControllableDist);
            }
            rta = distToWinLoopState != minControllableDist;
            state.setBestDistToWinLoop(minControllableDist+1);
        }else{
            rta = distToWinLoopState != maxUncontrollableDist;
            state.setBestDistToWinLoop(maxUncontrollableDist+1);
        }

        return rta;
    }

    /** Note that the logic of this function is seeing if having memory in our controller
     * we could disable a controllable transition that stays in the loop after 1 lap. Otherwise
     * the ambient could keep us here for an infinite time.*/
    private boolean hasControllableWayOut(Compostate<State, Action> state, Set<Compostate<State, Action>> c){
        boolean hasUncontrollableOut = false;

        for (Compostate<State, Action> child : state.getChildrenExploredThroughUncontrollable()) {
            if(c.contains(child) || child.isStatus(Status.ERROR)){
                return false;
            }else{
                hasUncontrollableOut = true; //we don't return true here bc there can still be one uncontrollable that stays
            }
        }

        if(state.hasValidRecommendation() || hasUncontrollableOut){
            return true;
        }

        for (Compostate<State, Action> child : state.getChildrenExploredThroughControllable()) {
            if(!c.contains(child) && !child.isStatus(Status.ERROR)){
                return true;
            }
        }

        return false;
    }

//------------------------

    private boolean forcedToError(Compostate<State, Action> state) {
        boolean existsActionLeadingToNoneOrGoal = false;
        boolean fullyExplored = state.recommendation == null;

        for (Compostate<State, Action> child : state.getChildrenExploredThroughUncontrollable()){
            if(isError(child)){
                return true;
            }else{
                existsActionLeadingToNoneOrGoal = true;
            }
        }

        if(existsActionLeadingToNoneOrGoal){
            return false;
        }

        for (Compostate<State, Action> child : state.getChildrenExploredThroughControllable()){
            if(!isError(child)) existsActionLeadingToNoneOrGoal = true;
        }

        return !existsActionLeadingToNoneOrGoal && fullyExplored;
    }

//-----------------------------------------------

    private boolean closingALoop(Compostate<State, Action> child, Compostate<State, Action> parent) {
        if (child.isEvaluated()) // if the child has already been considered then we might be closing a loop
            buildAncestorsDAG(child, parent);
        return !dag.getK(child).isEmpty(); // if we closed a loop
    }

    private void expandChild(Compostate<State, Action> child) {
        if (!child.isEvaluated())
            abstraction.eval(child);
        if (child.hasValidRecommendation()) {
            child.open();
        }
    }


    /** Clears internal data used for efficient loop detection. */
    private void clearLoopDetection() {
        dag.clear();
    }


    /** Returns a map representing a DAG from parent to child.
     *  The child state in a terminal node indicates a loop. */
    private void buildAncestorsDAG(Compostate<State, Action> child, Compostate<State, Action> parent) {
        dag.clear();
        auxiliarListStates.add(parent);
        visited.add(parent);
        for (int i = 0; i < auxiliarListStates.size(); ++i) {
            Compostate<State, Action> state = auxiliarListStates.get(i);
            for (Pair<HAction<Action>,Compostate<State, Action>> predecesor : state.getParents()) {
                Compostate<State, Action> predState = predecesor.getSecond();
                if (isError(predState)||isGoal(predState))
                    continue;
                dag.put(state, predState);
                //fixme esto se puede mejorar. lo cambiamos viendo si el loop era maximal!
                if (visited.add(predState))// && state != child) // Stop the DAG on child leaves
                    auxiliarListStates.add(predState);
            }
        }
        visited.clear();
        auxiliarListStates.clear();
    }

    /** Gathers the states enclosed by a loop over parent and child states.
     *  Additionally gathers the marked states in the loop. */
    private void gatherLoopStates(Compostate<State, Action> child) {
        loop.clear();
        auxiliarListStates.add(child);

        for (int i = 0; i < auxiliarListStates.size(); ++i) {
            Compostate<State, Action> state = auxiliarListStates.get(i);
            for (Compostate<State, Action> successor : dag.getK(state)) {
                if (loop.add(successor)){
                    auxiliarListStates.add(successor);
                }
            }
        }
        auxiliarListStates.clear();
        assert loop.contains(child); // Check this is an actual loop.
    }

    /** Returns whether a given state is an error or not. */
    private boolean isError(Compostate<State, Action> compostate) {
        return compostate.isStatus(Status.ERROR) || compostate.getStates().contains(-1L) || compostate.isDeadlock();
    }


    /** Marks a given state as an error. */
    private void setError(Compostate<State, Action> state) {
        assertFalse(state.isStatus(Status.GOAL));

        state.setStatus(Status.ERROR);
        broadcastNewClosedChildToParents(state, Status.ERROR);
        setFinal(state);
    }

    private void broadcastNewClosedChildToParents(Compostate<State, Action> state, Status status) {
        for (Pair<HAction<Action>,Compostate<State, Action>> ancestorActionAndState : state.getParents()) {
            Compostate<State, Action> ancestor = ancestorActionAndState.getSecond();
            if(status == Status.ERROR) ancestor.setHasErrorChild();
            if(status == Status.GOAL) ancestor.setHasGoalChild();
        }
    }


    /** Returns whether a given state is a goal or not. */
    private boolean isGoal(Compostate<State, Action> compostate) {
        return compostate.isStatus(Status.GOAL);
    }


    /** Marks a given state as a goal. */
    private void setGoal(Compostate<State, Action> state, HAction<Action> action) {
        assertFalse(state.isStatus(Status.ERROR));

        if(action == null){
            for (Pair<HAction<Action>,Compostate<State, Action>> transition : state.getExploredChildren()) {
                action = transition.getFirst();
                Compostate<State, Action> child = transition.getSecond();

                if(child.isStatus(Status.GOAL)) break; //fixme una mejor manera de hacer esto sin recorrer todo
                //antes usaba state.potenciallyGoodTransition, ver de usar eso o hacer algo mejor todavia
            }
        }


        state.setStatus(Status.GOAL);
        broadcastNewClosedChildToParents(state, Status.GOAL);
        int distance = state.getChildDistance(action);
        if (distance < INF) distance++;
//        logger.finest(state.toString() + "marked as goal with distance " + distance);
        setDistanceToGoal(state, distance);
    }


    /** Marks a given state as a goal. */
    private void setDistanceToGoal(Compostate<State, Action> compostate, int distance) {
        if (distance < compostate.getDistance())
            compostate.setDistance(distance);
        setFinal(compostate);
    }


    /** Marks a given state as final, closing it and releasing some resources. */
    private void setFinal(Compostate<State, Action> compostate) {
        compostate.close();
        compostate.clearRecommendations();
    }

    private Pair<Compostate<State, Action>,Integer> cPair(Compostate<State, Action> c, Integer j){
        return new Pair<>(c,j);
    }

    /** After the synthesis procedure this method builds a controller in the
     *  form of an LTS by starting in the initial state and following all the
     *  non-closed descendants. If there is no controller for the given
     *  environment this method returns null. */
    private LTS<Long, Action> buildController() {
        class ContComp{
            //Controller Compostates
            Compostate<State, Action> c; //the compostate
            int j; //the guarantee we are trying to reach
            //if we dont know that we can avoid an assumption (i.e. c is not in a strategy x[i][r]) then i=-1
            public ContComp(Compostate<State, Action> c, int j){
                this.c=c;
                this.j=j;
            }

            @Override
            public boolean equals(Object obj){
                if (this == obj)
                    return true;
                if (obj == null)
                    return false;
                if (getClass() != obj.getClass()) {
                    return false;
                }else{
                    ContComp obj2 = (ContComp) obj;
                    return (this.c==obj2.c && this.j==obj2.j);
                }
            }

            public int hashCode() {
                return (c.toString()+j).hashCode();
            }
        }

        long id = 0;
        LTSImpl<Long, Action> result = new LTSImpl<>(id);
        //ids takes as a key a Compostate a "j" the guarantee (and "i" the assumption) wich strategy we follow with this state.
        //The same Compostate can be present with different strategies being represented with multiple states in the controller
        Map<ContComp, Long> ids = new HashMap<>();
        ids.put(new ContComp(initial,0), id++);

        Deque<ContComp> controllerDescendants = new ArrayDeque<>();

        result.addActions(alphabet.getActions());

        if(initial.isStatus(Status.GOAL)) {
            result.addState(ids.get(new ContComp(initial,0)));
            controllerDescendants.add(new ContComp(initial,0));
        }

        while (!controllerDescendants.isEmpty()) {
            ContComp pSucc = controllerDescendants.remove();
            Compostate<State, Action> current = pSucc.c;
            int j = pSucc.j;
            if(current.getLoopID()==0){
                //we are trying to reach a winning loop

                for (Pair<HAction<Action>, Compostate<State, Action>> transition : current.getExploredChildren()) {
                    HAction<Action> action = transition.getFirst();
                    Compostate<State, Action> child = transition.getSecond();

                    boolean includeTransition = false;
                    includeTransition = !action.isControllable();
                    includeTransition |= child.getLoopID() != 0 && child.isStatus(Status.GOAL);
                    includeTransition |= (child.getLoopID() == 0) && (child.getBestDistToWinLoop()<current.getBestDistToWinLoop()) && child.isStatus(Status.GOAL);

                    if (includeTransition) {
                        if (!ids.containsKey(new ContComp(child,0))) {
                            ids.put(new ContComp(child,0), id++);
                            controllerDescendants.add(new ContComp(child,0));
                            result.addState(ids.get(new ContComp(child,0)));
                        }

                        Long i1 = ids.get(new ContComp(current,0));
                        Long i2 = ids.get(new ContComp(child,0));
                        assertTrue(i1!=null && i1>=0 && i2!=null && i2>=0);
                        result.addTransition(ids.get(new ContComp(current,0)), action.getAction(), ids.get(new ContComp(child,0)));
                    }
                }
            }else{
                //current is already in a winning loop
                int thisLoop = current.getLoopID();
                for (Pair<HAction<Action>, Compostate<State, Action>> transition : current.getExploredChildren()) {
                    HAction<Action> action = transition.getFirst();
                    Compostate<State, Action> child = transition.getSecond();

                    boolean includeTransition = false;
                    includeTransition = !action.isControllable();
                    int childJ = j;

                    if(child.getLoopID() == thisLoop){
                        if(current.markedByGuarantee.contains(j)){ //like asking that J^2_j
                            //case where current is marked (ro1)
                            includeTransition = true;
                            childJ = (j+1)%guarantees.size(); //we transition to strategy j+1
                        }else{
                            //case where current is not marked
                            //we minimize r for stratY (ro2)
                            int minRForChildInY = minRInStratYFor(child,j,thisLoop);
                            includeTransition |= minRForChildInY != -1 &&
                                    minRForChildInY < minRInStratYFor(current,j,thisLoop);
                        }
                        Pair<Integer,Integer> minRIForCurrentInX = minRIInStratXFor(current,j,thisLoop);
                        if(minRIForCurrentInX != null){
                            //check if current avoids an assumption
                            //we go to any state in the same stratX (ro3)
                            int currentI = minRIForCurrentInX.getSecond();
                            int currentR = minRIForCurrentInX.getFirst();
                            if(current.markedByAssumption.contains(currentI)){
                                includeTransition |= stratX.get(thisLoop).get(j).get(currentR).get(currentI).contains(child);
                            }
                        }
                    }

                    if (includeTransition) {
                        if (!ids.containsKey(new ContComp(child,childJ))) {
                            ids.put(new ContComp(child,childJ), id++);
                            controllerDescendants.add(new ContComp(child,childJ));
                            result.addState(ids.get(new ContComp(child,childJ)));
                        }

                        Long i1 = ids.get(new ContComp(current,j));
                        Long i2 = ids.get(new ContComp(child,childJ));
                        assertTrue("succ: "+current.toString()+" child: "+child.toString()+" i1: "+i1+" i2: "+i2,i1!=null && i1>=0 && i2!=null && i2>=0);

                        result.addTransition(ids.get(new ContComp(current,j)), action.getAction(), ids.get(new ContComp(child,childJ)));
                    }
                }
            }

        }
        statistics.setUsed(result.getStates().size());
        return result;
    }

    private Pair<Integer, Integer> minRIInStratXFor(Compostate<State, Action> state, int j, int thisLoop) {
        if(!stratX.get(thisLoop).containsKey(j)){
            assertEquals("we have an incomplete stratX", 0, assumptions.size());
            return null;
        }
        int maxR = Collections.max(stratX.get(thisLoop).get(j).keySet());
        for(int r = 1; r<=maxR ; ++r){
            int maxI = Collections.max(stratX.get(thisLoop).get(j).get(r).keySet());
            for(int i = 0; i<=maxI ; ++i){
                if(stratX.get(thisLoop).get(j).get(r).get(i).contains(state)){
                    return new Pair(r,i);
                }
            }
        }
        return null;
    }

    private int minRInStratYFor(Compostate<State, Action> state, int j, int thisLoop) {
        int maxR = Collections.max(stratY.get(thisLoop).get(j).keySet());
        for(int r = 1; r<=maxR ; ++r){
            if(stratY.get(thisLoop).get(j).get(r).contains(state)){
                return r;
            }
        }
        return -1;
    }


    /** Builds (or retrieves from cache) an heuristic state. */
    private HState<State, Action> buildHState(int lts, State state) {
        HashMap<State, Integer> table = cache.computeIfAbsent(lts, k -> new HashMap<>());
        Integer index = table.get(state);
        if (index == null) {
            HState<State, Action> hstate = new HState<>(lts, state, this.stash.size(), this.defaultTargets.get(lts).contains(state), ltss);
            stash.add(hstate);
            index = hstate.hashCode();
            table.put(state, index);
        }
        return stash.get(index);
    }


    /** This enum lists the available abstractions. */
    public enum AbstractionMode {
        Monotonic, Ready
    }



    /** Abstract class for abstractions. */
    private abstract class Abstraction<State, Action> {
        public abstract void eval(Compostate<State, Action> compostate);
    }



    /** This class implements the Monotonic Abstraction (MA). */
    private class MonotonicAbstraction extends Abstraction<State, Action> {

        /** Set of enabled events (ready in each LTS). */
        private TransitionSet allReady;

        /** Set of fresh states discovered during an iteration. */
        private Set<HState<State, Action>> freshStates;

        /** Set of fresh actions discovered during an iteration. */
        private Set<HAction<Action>> freshActions;

        /** Mapping of actions to the generation index in which they were first included. */
        private Map<HAction<Action>, Integer> actionGenerations;

        /** Mapping of states to the generation index in which they were first included. */
        private Map<HState<State, Action>, Integer> stateGenerations;

        /** Mapping of pending transitions, that is, not yet enabled event that lead to different states. */
        private Map<HAction<Action>, Set<HState<State, Action>>> pending;

        /** List of selected LTSs to evaluate. */
        private List<Integer> selected;

        /** Mapping of actions to estimates (the result of evaluating the abstraction). */
        private Map<HAction<Action>, HEstimate> estimates;

        /** Mapping of states to the reachable states and the actions leading to them plus in how many steps. */
        private Map<HState<State, Action>, Map<HState<State, Action>, Map<HAction<Action>, Integer>>> paths;


        /** Constructor for the MA. */
        public MonotonicAbstraction() {
            freshStates = new HashSet<>();
            freshActions = new HashSet<>();
            actionGenerations = new HashMap<>();
            stateGenerations = new HashMap<>();
            pending = new InitMap<>(HashSet.class);
            selected = new ArrayList<>(ltssSize);
            estimates = new InitMap<>(() -> new HEstimate(ltssSize, HDist.chasm));
            paths = new InitMap<>(HashMap.class);
        }


        /** Clears the interal data kept by the MA. */
        public void clear() {
            allReady = base.clone();
            freshStates.clear();
            actionGenerations.clear();
            stateGenerations.clear();
            pending.clear();
            selected.clear();
            estimates.clear();
            paths.clear();
        }


        /** Performs the heuristic evaluation by building the MA. */
        @Override
        public void eval(Compostate<State, Action> compostate) {
            if (!compostate.isEvaluated()) {
                clear();
                buildMA(compostate);
                evaluateMA(compostate);
                extractRecommendations(compostate);
            }
        }


        /** Build the MA from a given state. */
        public void buildMA(Compostate<State, Action> compostate) {
            for (int lts = 0; lts < ltssSize; ++lts)
                freshStates.add(buildHState(lts, compostate.getStates().get(lts)));
            int iteration = 0;
            update(iteration);
            while (!freshStates.isEmpty()) {
                ++iteration;
                freshStates.clear();
                for (HAction<Action> action : freshActions) {
                    for (HState<State, Action> state : pending.get(action)) {
                        if (!stateGenerations.containsKey(state))
                            freshStates.add(state);
                    }
                    pending.get(action).clear();
                }
                freshActions.clear();
                update(iteration);
            }
        }


        /** Updates the fresh states for the given iteration. */
        private void update(int iteration) {
            for (HState<State, Action> s : freshStates) {
                stateGenerations.put(s, iteration);
                LTS<State, Action> current = ltss.get(s.lts);
                for (Pair<Action,State> transition : current.getTransitions(s.state)) {
                    HState<State, Action> d = buildHState(s.lts, transition.getSecond());
                    HAction<Action> l = alphabet.getHAction(transition.getFirst());
                    pending.get(l).add(d);
                    allReady.add(s.lts, l);
                    if (!actionGenerations.containsKey(l) && allReady.contains(l)) {
                        actionGenerations.put(l, iteration);
                        freshActions.add(l);
                    }
                }
            }
        }


        /** Evaluates the MA populating the estimates table. */
        public void evaluateMA(Compostate<State, Action> compostate) {
            estimates.clear();

            boolean targeted = select(compostate);
            if (selected.isEmpty())
                return;

            for (Integer lts : selected) {
                HState<State, Action> s = buildHState(lts, compostate.getStates().get(lts));
                Map<HState<State, Action>, Map<HAction<Action>, Integer>> pathsFromSource = paths.get(s);
                for (HState<State, Action> t : pathsFromSource.keySet()) {
                    if (!t.marked/*isMarked()*/)
                        continue;
                    Map<HAction<Action>, Integer> pathsToTarget = pathsFromSource.get(t);
                    for (Entry<HAction<Action>, Integer> entry : pathsToTarget.entrySet()) {
                        HAction<Action> l = entry.getKey();
                        Integer d = entry.getValue();
                        Integer m = targeted && compostate.getTargets(lts).contains(t.state) ? 0 : 1;
                        HDist newDist = new HDist(m, d);
                        HDist lDist = estimates.get(l).get(lts);
                        if (newDist.compareTo(lDist) < 0)
                            estimates.get(l).set(lts, newDist);
                    }
                }
            }

            reconcilateCrossLTS(compostate);
        }


        /** Selects the LTSs to consider in the MA. */
        private boolean select(Compostate<State, Action> compostate) {
            computePaths();
            for (int lts = 0; lts < ltssSize; ++lts) {
                HState<State, Action> state = buildHState(lts, compostate.getStates().get(lts));
                boolean isTarget = false, isMarked = false;
                for (HState<State, Action> target : paths.get(state).keySet()) {
                    isMarked |= target.marked/*isMarked()*/;
                    isTarget |= compostate.getTargets(lts).contains(target.state);
                }
                if(isTarget || isMarked) selected.add(lts);
            }
            return selected.size()!=0;
        }


        /** Reconcilates the estimates for the LTS which have not been analyzed. */
        private void reconcilateCrossLTS(Compostate<State, Action> compostate) {
            for (int lts = 0; lts < ltssSize; ++lts) {
                HState<State, Action> s = buildHState(lts, compostate.getStates().get(lts));
                for (HAction<Action> l : compostate.getTransitions()) {
                    if (!selected.contains(lts))
                        estimates.get(l).set(lts, HDist.zero);
                    if (!ltss.get(lts).getActions().contains(l.getAction()) || s.isSelfLoop(l)) {
                        HDist lDist = estimates.get(l).get(lts);
                        if (lDist.compareTo(HDist.chasm) == 0)
                            estimates.get(l).set(lts, HDist.zero);
                    }
                }
            }
        }


        /** Extracts recommendations for the given state using the computed estimates. */
        private void extractRecommendations(Compostate<State, Action> compostate) {
            compostate.setupRecommendations();
            for (HAction<Action> action : compostate.getTransitions()) {
                HEstimate estimate = estimates.get(action);
                estimate.reduceMax();
                if (compostate.addRecommendation(action, estimate))
                    break;
            }
            compostate.rankRecommendations();
            compostate.initRecommendations();
        }


        /** Returns the estimated distance that a transition adds to a path. */
        private Integer dist(HState<State, Action> source, HAction<Action> label) {
            if (!stateGenerations.containsKey(source) || !actionGenerations.containsKey(label))
                return INF;
            return 1 + Math.max(0, actionGenerations.get(label) - stateGenerations.get(source));
        }


        /** Returns the minimum distance from the valid transitions from a given state. */
        private Integer minDist(HState<State, Action> source, Set<HAction<Action>> labels) {
            int result = INF;
            for (HAction<Action> action : labels)
                result = Math.min(result, dist(source, action));
            return result;
        }


        /** Adds to distances (maxing at overflows). */
        private Integer addDist(Integer d1, Integer d2) {
            if (d1 == INF || d2 == INF)
                return INF;
            return d1 + d2;
        }


        /** Computes the paths in the abstraction (the distance between states). */
        private void computePaths() {
            Map<HState<State, Action>, Map<HState<State, Action>, Set<HAction<Action>>>> oneStepReachableStates
                    = new InitMap<>(HashMap.class);
            Map<HState<State, Action>, Set<Pair<HAction<Action>,HState<State, Action>>>> lastStates
                    = new InitMap<>(HashSet.class);
            Map<HState<State, Action>, Set<Pair<HAction<Action>,HState<State, Action>>>> nextStates
                    = new InitMap<>(HashSet.class);
            boolean statesPopulated = false;

            Map<HState<State, Action>, Map<HAction<Action>, Integer>> manyStepsReachableFromSource;

            for (int lts = 0; lts < ltssSize; ++lts) {
                for (State state : ltss.get(lts).getStates()) {
                    HState<State, Action> source = buildHState(lts, state);
                    manyStepsReachableFromSource = paths.get(source);
                    Map<HState<State, Action>, Set<HAction<Action>>> oneReachableFromSoruce = oneStepReachableStates.get(source);
                    for (Pair<Action, State> transition : ltss.get(lts).getTransitions(state)) {
                        HAction<Action> label = alphabet.getHAction(transition.getFirst());
                        HState<State, Action> destination = buildHState(lts, transition.getSecond());
                        Set<HAction<Action>> oneStepToDestination = oneReachableFromSoruce.get(destination);
                        Map<HAction<Action>, Integer> manyStepsToDestination = manyStepsReachableFromSource.get(destination);
                        if (oneStepToDestination == null) {
                            oneReachableFromSoruce.put(destination, oneStepToDestination = new HashSet<>());
                            manyStepsReachableFromSource.put(destination, manyStepsToDestination = new HashMap<>());
                        }
                        Integer newDist = dist(source, label);
                        if (newDist != INF) { //!!!
                            putmin(manyStepsToDestination, label, newDist);
                            oneStepToDestination.add(label);
                            statesPopulated |= lastStates.get(source).add(Pair.create(label, destination));
                        }
                    }
                }
            }

            while (statesPopulated) {
                statesPopulated = false;
                for (HState<State, Action> source : lastStates.keySet()) {
                    manyStepsReachableFromSource = paths.get(source);
                    for (Pair<HAction<Action>, HState<State, Action>> pair : lastStates.get(source)) {
                        HAction<Action> label = pair.getFirst();
                        HState<State, Action> intermediate = pair.getSecond();
                        Integer distIntermediate = manyStepsReachableFromSource.get(intermediate).get(label);
                        for (HState<State, Action> target : oneStepReachableStates.get(intermediate).keySet()) {
                            Map<HAction<Action>, Integer> manyStepsReachableFromSourceToTarget
                                    = manyStepsReachableFromSource.computeIfAbsent(target, k -> new HashMap<>());
                            Integer newDist = addDist(distIntermediate, minDist(intermediate,
                                    oneStepReachableStates.get(intermediate).get(target)));
                            if (newDist != INF) { //!!!
                                Integer current = manyStepsReachableFromSourceToTarget.get(label);
                                if (current == null || current > newDist) {
                                    manyStepsReachableFromSourceToTarget.put(label, newDist);
                                    statesPopulated |= nextStates.get(source).add(Pair.create(label, target));
                                }
                            }
                        }
                    }
                }
                for (Set<Pair<HAction<Action>,HState<State, Action>>> set : lastStates.values())
                    set.clear();
                Map<HState<State, Action>, Set<Pair<HAction<Action>,HState<State, Action>>>> swap = lastStates;
                lastStates = nextStates;
                nextStates = swap;
            }
        }

    }

    private class DebuggingAbstraction extends Abstraction<State, Action> {
        /** This is a mock Abstraction, we only want to make the compostates usable
         * But we dont want to have a good heuristic, we want to order the recommedations as we see fit.
         * Everything else the other Abstractions have, we are omitting it here*/
        public DebuggingAbstraction(){

        }

        @Override
        public void eval(Compostate<State, Action> compostate) {
            //this needs to set "recommendations", "recommendations", "recommendit" so the compostate can work as usual
            if (!compostate.isEvaluated()) {
                compostate.setupRecommendations(); //initiliazing recommendations, necesary for compostates
                for (HAction<Action> action : compostate.getTransitions()) {
                    //the estimates are the first 1 or 3 chars of the action name, so it is easy to order them!
                    String characters = action.toString();
                    int priorityOfAction = characters.charAt(0);
                    if(characters.length()>=3){
                        priorityOfAction = characters.charAt(0) + characters.charAt(1) + characters.charAt(2);
                    }
                    HEstimate estimate = new HEstimate(1, new HDist(priorityOfAction, 1));
                    compostate.addRecommendation(action, estimate);
                }
                //compostate.rankRecommendations(); //we dont use the regular rankRecommendations because the ranker is
                //smarter than what we want.
                if (!compostate.recommendations.isEmpty()) {
                    sort(compostate.recommendations, new DebuggingRanker());
                }

                //We still have to give a way in the FSPs to enable or disable the DebuggingAbstraction
                compostate.initRecommendations(); //initializing recommendit and recommendation, necesary for compostates
            }
        }

        /** Ranker that doesnt care if the action is controllable or not, it only returns lexicografical order. */
        private class DebuggingRanker implements Comparator<Recommendation> {

            /** Compares two recommendations for ranking purposes.
             *  Returns:
             *   -1 if r1 is smaller than r2;
             *    0 if r1 and r2 are equal; and
             *    1 if r1 is greater than r2. */
            @Override
            public int compare(Recommendation r1, Recommendation r2) {
                int c1 = r1.getAction().isControllable() ? 1 : 0;
                int c2 = r2.getAction().isControllable() ? 1 : 0;
                int result = c1 - c2;
                if (result == 0)
                    result = r1.compareTo(r2);
                return result;
            }
        }
    }


    /** This class implements the Ready Abstraction (RA). */
    private class ReadyAbstraction extends Abstraction<State, Action> {

        /** Set of vertices in the RA graph. */
        private Set<HAction<Action>> vertices;

        /** Edges in the RA graph. */
        private BidirectionalMap<HAction<Action>, HAction<Action>> edges;

        /** Mapping of estimates for actions (the result of evaluating the abstraction). */
        private Map<HAction<Action>, HEstimate> estimates;

        /** The minimum estimate per LTS. */
        private Map<Integer, HDist> shortest;

        /** Fresh states discovered at each iteration. */
        private QueueSet<HAction<Action>> fresh;

        private Map<HAction<Action>, Set<Integer>> readyInLTS;

        /** Mapping of actions to LTSs containing them in their alphabets. */
        private Map<HAction<Action>, Set<Integer>> actionsToLTS;

        /** Maps for each state which other states can be reached.
         *  It also stores which actions lead from source to destination and in how many local steps. */
        private Map<HState<State, Action>, Map<HState<State, Action>, Map<HAction<Action>, Integer>>> manyStepsReachableStates;

        /** Subset of the manyStepsReachableState map, containing only which
         *  marked states can be reached from a given source. This map keeps
         *  aliasing/sharing with the other and it is used only to speed up
         *  iteration while looking for marked states to reach. */
        private Map<HState<State, Action>, Map<HState<State, Action>, Map<HAction<Action>, Integer>>> markedReachableStates;

        /** Maps for each state which actions can be reached.
         *  It also stores which actions lead from source to desired action and in how many local steps. */
        private Map<HState<State, Action>, Map<HAction<Action>, Map<HAction<Action>, Integer>>> manyStepsReachableActions;

        /** Cache of target distances. */
        private Map<Integer, HDist> m0Cache;

        /** Cache of marked distances. */
        private Map<Integer, HDist> m1Cache;

        /** Cache of gaps between actions. */
        private Map<HAction, Map<HAction, Integer>> gapCache;


        /** Constructor for the RA. */
        public ReadyAbstraction() {
            vertices = new HashSet<>();
            edges = new BidirectionalMap<>();
            estimates = new InitMap<>(() -> {
                HEstimate result = new HEstimate(ltssSize+1, HDist.chasm);
                result.values.remove(ltssSize);
                return result;
            });
            shortest = new InitMap<>(HDist.chasmFactory);
            fresh = new QueueSet<>();
            actionsToLTS = new InitMap<>(HashSet.class);
            readyInLTS = new InitMap<>(HashSet.class);
            manyStepsReachableStates = new InitMap<>(HashMap.class);
            markedReachableStates = new InitMap<>(HashMap.class);
            manyStepsReachableActions = new InitMap<>(HashMap.class);
            m0Cache = new HashMap<>();
            m1Cache = new HashMap<>();
            gapCache = new InitMap<>(HashMap.class);
            init();
        }


        /** Initializes the RA precomputing tables. */
        private void init() {
            computeActionsToLTS();
            computeReachableStates();
            computeMarkedReachableStates();
            computeReachableActions();
        }


        /** Clears the RA internal state. */
        private void clear() {
            vertices.clear();
            edges.clear();
            estimates.clear();
            shortest.clear();
            fresh.clear();
            readyInLTS.clear();
            gapCache.clear();
        }


        /** Evaluates the abstraction by building and exploring the RA. */
        @Override
        public void eval(Compostate<State, Action> compostate) {
            if (!compostate.isEvaluated()) {
                clear();
                buildRA(compostate);
                evaluateRA(compostate);
                extractRecommendations(compostate);
            }
        }


        /** Builds the RA by connecting ready events through edges indicating their causal relationship. */
        private void buildRA(Compostate<State, Action> compostate) {
            for (int lts = 0; lts < ltssSize; ++lts) {
                HState<State, Action> s = buildHState(lts, compostate.getStates().get(lts));
                for (Pair<Action,State> transition : s.getTransitions()) {
                    HAction<Action> action = alphabet.getHAction(transition.getFirst());
                    if (!s.state.equals(transition.getSecond())) { // !s.isSelfLoop(action)
                        readyInLTS.get(action).add(lts);
                        vertices.add(action);
                    }
                }
            }
            for (HAction<Action> t : vertices) {
                for (Integer lts : actionsToLTS.get(t)) {
                    HState<State, Action> s = buildHState(lts, compostate.getStates().get(lts));
                    Map<HAction<Action>, Integer> actionsLeadingToTfromS = manyStepsReachableActions.get(s).get(t);
                    if (actionsLeadingToTfromS != null) {
                        for (HAction<Action> l : actionsLeadingToTfromS.keySet()) {
                            if (!l.equals(t) && s.contains(l) && !s.isSelfLoop(l)) { // we need an efficient s.contains(l) that returns false for self-loops
                                edges.put(l, t);
                            }
                        }
                    }
                }
            }
        }


        /** Evaluates the RA by exploring the graph and populating the estimates table. */
        private void evaluateRA(Compostate<State, Action> compostate) {
            for (int lts = 0; lts < ltssSize; ++lts) {
                HState<State, Action> s = buildHState(lts, compostate.getStates().get(lts));
                Set<State> markedStates = defaultTargets.get(lts);
                Set<State> targetStates = compostate.getTargets(lts);
                Map<HState<State, Action>, Map<HAction<Action>, Integer>> markedReachableStatesFromSource
                        = markedReachableStates.get(s);
                for (Pair<Action,State> transitions : s.getTransitions()) {
                    HAction<Action> l = alphabet.getHAction(transitions.getFirst());
                    State t = transitions.getSecond();
                    if (t.equals(-1L))
                        continue;
                    int mt = 2, dt = INF;
                    if (markedStates.contains(t)) {
                        mt = targetStates.contains(t) ? 0 : 1;
                        dt = 1;
                    }
                    if (!(mt == 0 || (mt == 1 && targetStates.isEmpty()))) { // already best, skip search
                        if (s.state.equals(t)) // a self-loop
                            continue;
                        for (HState<State, Action> g : markedReachableStatesFromSource.keySet()) { // search for best
                            int mg = targetStates.contains(g.state) ? 0 : 1;
                            Integer dg = markedReachableStatesFromSource.get(g).get(l);
                            if (dg == null)
                                continue;
                            if (mg < mt || (mg == mt && dg < dt)) {
                                mt = mg;
                                dt = dg;
                            }
                        }
                    }
                    HDist newlDist = getHDist(mt, dt);
                    HDist currentDist = estimates.get(l).get(lts);
                    if (newlDist.compareTo(currentDist) < 0) {
                        estimates.get(l).set(lts, newlDist);
                        fresh.add(l);
                        if (compostate.getTransitions().contains(l)) // register only the shortest distances for enabled events
                            registerShort(lts, newlDist);
                    }
                }
            }

            while (!fresh.isEmpty()) {
                HAction<Action> t = fresh.poll();
                for (HAction<Action> l : edges.getK(t)) {
                    Integer dtl = gap(compostate, l, t);
                    for (int lts = 0; lts < ltssSize; ++lts) {
                        if (readyInLTS.get(l).contains(lts))
                            continue;
                        HDist tDist = estimates.get(t).get(lts);
                        HDist lDist = estimates.get(l).get(lts);
                        Integer dl = addDist(tDist.getSecond(), dtl);
                        HDist newlDist = dl == INF ? HDist.chasm : getHDist(tDist.getFirst(), dl);
                        if (newlDist.compareTo(lDist) < 0) {
                            estimates.get(l).set(lts, newlDist);
                            fresh.add(l);
                            if (compostate.getTransitions().contains(l))
                                registerShort(lts, newlDist);
                        }
                    }
                }

            }

            reconcilateShort(compostate);
        }


        /** Returns a distance from cache. */
        private HDist getHDist(Integer m, Integer d) {
            Map<Integer, HDist> mCache = m == 0 ? m0Cache : m1Cache;
            HDist result = mCache.get(d);
            if (result == null)
                mCache.put(d, result = new HDist(m, d));
            return result;
        }


        /** Returns the maximum distance between two actions from the current state of every LTS. */
        private Integer gap(Compostate<State, Action> compostate, HAction<Action> l, HAction<Action> t) {
            Integer result = gapCache.get(l).get(t);
            if (result != null)
                return result;
            result = 0;
            int score = 0;
            for (Integer lts : actionsToLTS.get(l)) {
                if (!actionsToLTS.get(t).contains(lts))
                    continue;
                HState<State, Action> s = buildHState(lts, compostate.getStates().get(lts));
                if (s.contains(l)) {
                    Map<HAction<Action>, Integer> actionFromSourceToTarget = manyStepsReachableActions.get(s).get(t);
                    Integer dl = actionFromSourceToTarget == null ? null : actionFromSourceToTarget.get(l);
                    dl = dl == null ? INF : dl - 1;
                    if (dl > result)
                        result = dl;
                } else {
                    score = 1;
                }
            }
            if (result != INF)
                result += score;
            gapCache.get(l).put(t, result);
            return result;
        }


        /** Adds to distances (maxing at overflows). */
        private Integer addDist(Integer d1, Integer d2) {
            return (d1 == INF || d2 == INF) ? INF : d1 + d2;
        }


        /** Registers a distance estimated for a given LTS if minimum. */
        private void registerShort(Integer lts, HDist dist) {
            HDist shortDist = shortest.get(lts);
            if (dist.compareTo(shortDist) < 0)
                shortest.put(lts, dist);
        }


        /** Reconciliates the distances for the LTSs for which an action has not been considered. */
        private void reconcilateShort(Compostate<State, Action> compostate) {
            for (int lts = 0; lts < ltssSize; ++lts) { // this loops sets any missing shortest information
                HDist shortLts = shortest.get(lts);
                if (shortLts == HDist.chasm) {
                    HState<State, Action> s = buildHState(lts, compostate.getStates().get(lts));
                    Map<HState<State, Action>, Map<HAction<Action>, Integer>> markedStatesReachableFroms
                            = markedReachableStates.get(s);
                    for (Entry<HState<State, Action>, Map<HAction<Action>, Integer>> entry : markedStatesReachableFroms.entrySet()) {
                        HState<State, Action> t = entry.getKey();
                        Integer m = compostate.getTargets(lts).contains(t.state) ? 0 : 1;
                        if (m < shortLts.getFirst()) {
                            for (Integer d : entry.getValue().values()) {
                                if (d < shortLts.getSecond())
                                    shortLts = getHDist(m, d);
                            }
                        }
                    }
                    shortest.put(lts, shortLts);
                }
            }
            for (HAction<Action> l : compostate.getTransitions()) { // this loops fills missing goals with shortest paths
                HEstimate el = estimates.get(l);
                for (int lts = 0; lts < ltssSize; ++lts) {
                    HState<State, Action> s = buildHState(lts, compostate.getStates().get(lts));
                    if (readyInLTS.get(l).contains(lts) && !s.isSelfLoop(l))
                        continue;
                    HDist lDist = el.get(lts);
                    if (lDist == HDist.chasm)
                        el.set(lts, shortest.get(lts).inc());
                }
            }
        }


        /** Extracts recommendations for a state from the estimates table. */
        @SuppressWarnings("unchecked")
        private void extractRecommendations(Compostate<State, Action> compostate) {
            compostate.setupRecommendations();
            for (HAction<Action> action : compostate.getTransitions()) {
                HEstimate estimate = estimates.get(action);
                estimate.sortDescending();
                if (compostate.addRecommendation(action, estimate))
                    break;
            }
            Recommendation<Action> first = compostate.rankRecommendations();
            if (first != null && !first.getEstimate().isConflict()) {
                HEstimate ef = (HEstimate)first.getEstimate().clone();
                HAction<Action> af = first.getAction();
                for (int i = 0; i < compostate.recommendations.size(); ++i) {
                    Recommendation<Action> ri = compostate.recommendations.get(i);
                    HEstimate ei = ri.getEstimate();
                    if (!af.isControllable() && ri.getAction().isControllable()) {
                        first = ri;
                        ef = (HEstimate)first.getEstimate().clone();
                        af = first.getAction();
                    }
                    if (!ri.getAction().isControllable())
                        ei.values.add(0, getHDist(0,0));
                    else if (ei.equals(ef))
                        ei.values.add(0, getHDist(0,1));
                    else if (!ei.isConflict())
                        ei.values.add(0, getHDist(0,2));
                    else
                        ei.values.add(0, HDist.chasm);
                }
            }
            compostate.initRecommendations();
        }


        /** Populates the actionsToLTS map. */
        private void computeActionsToLTS() {
            for (int i = 0; i < ltssSize; ++i) {
                for (Action l : ltss.get(i).getActions()) {
                    putadd(actionsToLTS, alphabet.getHAction(l), i);
                }
            }
        }


        /** Computes for each state in each LTS which other states can reach and in how many steps. */
        private void computeReachableStates() {
            Map<HState<State, Action>, Map<HState<State, Action>, Set<HAction<Action>>>> oneStepReachableStates
                    = new InitMap<>(HashMap.class);
            Map<HState<State, Action>, Set<Pair<HAction<Action>,HState<State, Action>>>> lastStates = new InitMap<>(HashSet.class);
            Map<HState<State, Action>, Set<Pair<HAction<Action>,HState<State, Action>>>> nextStates = new InitMap<>(HashSet.class);
            boolean statesPopulated = false;

            Map<HState<State, Action>, Map<HAction<Action>, Integer>> manyStepsReachableFromSource;

            for (int lts = 0; lts < ltssSize; ++lts) { // this loop populates one step reachable states
                for (State state : ltss.get(lts).getStates()) {
                    HState<State, Action> source = buildHState(lts, state);
                    manyStepsReachableFromSource = manyStepsReachableStates.get(source);
                    Map<HState<State, Action>, Set<HAction<Action>>> oneReachableFromSoruce = oneStepReachableStates.get(source);
                    for (Pair<Action, State> transition : ltss.get(lts).getTransitions(state)) {
                        HAction<Action> label = alphabet.getHAction(transition.getFirst());
                        HState<State, Action> destination = buildHState(lts, transition.getSecond());
                        Set<HAction<Action>> oneStepToDestination = oneReachableFromSoruce.get(destination);
                        Map<HAction<Action>, Integer> manyStepsToDestination = manyStepsReachableFromSource.get(destination);
                        if (oneStepToDestination == null) {
                            oneReachableFromSoruce.put(destination, oneStepToDestination = new HashSet<>());
                            manyStepsReachableFromSource.put(destination, manyStepsToDestination = new HashMap<>());
                        }
                        manyStepsToDestination.put(label, 1);
                        oneStepToDestination.add(label);
                        statesPopulated |= lastStates.get(source).add(Pair.create(label, destination));
                    }
                }
            }

            int i = 2;
            while (statesPopulated) { // this loop extends the reachable states in the transitive closure (each iteration adds the states reachable in i steps).
                statesPopulated = false;
                for (HState<State, Action> source : lastStates.keySet()) {
                    manyStepsReachableFromSource = manyStepsReachableStates.get(source);
                    for (Pair<HAction<Action>, HState<State, Action>> pair : lastStates.get(source)) {
                        HAction<Action> label = pair.getFirst();
                        HState<State, Action> intermediate = pair.getSecond();
                        for (HState<State, Action> target : oneStepReachableStates.get(intermediate).keySet()) {
                            Map<HAction<Action>, Integer> manyStepsReachableFromSourceToTarget
                                    = manyStepsReachableFromSource.computeIfAbsent(target, k -> new HashMap<>());
                            Integer current = manyStepsReachableFromSourceToTarget.get(label);
                            if (current == null) {
                                manyStepsReachableFromSourceToTarget.put(label, i);
                                statesPopulated |= nextStates.get(source).add(Pair.create(label, target));
                            }
                        }
                    }
                }
                for (Set<Pair<HAction<Action>,HState<State, Action>>> set : lastStates.values())
                    set.clear();
                Map<HState<State, Action>, Set<Pair<HAction<Action>,HState<State, Action>>>> swap = lastStates;
                lastStates = nextStates;
                nextStates = swap;
                ++i;
            }

        }


        /** Computes for each state in each LTS which other *marked* states can reach and in how many steps. */
        private void computeMarkedReachableStates() {
            for (HState<State, Action> source : manyStepsReachableStates.keySet()) {
                Map<HState<State, Action>, Map<HAction<Action>, Integer>> markedStatesFromSource
                        = markedReachableStates.get(source);
                Map<HState<State, Action>, Map<HAction<Action>, Integer>> reachableStatesFromSource
                        = manyStepsReachableStates.get(source);
                for (HState<State, Action> destination : reachableStatesFromSource.keySet()) {
                    if (destination.marked/*isMarked()*/)
                        markedStatesFromSource.put(destination, reachableStatesFromSource.get(destination));
                }
            }
        }


        /** Computes for each state in each LTS which actions can be reached and in how many steps. */
        private void computeReachableActions() {
            for (int lts = 0; lts < ltssSize; ++lts) {
                for (State state : ltss.get(lts).getStates()) { // this loop populates the reachable action with the LTSs' transition relations (one step)
                    HState<State, Action> source = buildHState(lts, state);
                    Map<HAction<Action>, Map<HAction<Action>, Integer>> reachableActionsFromSource = manyStepsReachableActions.get(source);
                    for (Pair<Action,State> transition : source.getTransitions()) {
                        HAction<Action> label = alphabet.getHAction(transition.getFirst());
                        Map<HAction<Action>, Integer> reachableActionsThroughLabel = reachableActionsFromSource.computeIfAbsent(label, k -> new HashMap<>());
                        putmin(reachableActionsThroughLabel, label, 1);
                    }
                }
                for (State state : ltss.get(lts).getStates()) { // this loop extends the reachable actions with the outgoing events from reachable states (many steps)
                    HState<State, Action> source = buildHState(lts, state);
                    Map<HState<State, Action>, Map<HAction<Action>, Integer>> statesReachableFromSource = manyStepsReachableStates.get(source);
                    Map<HAction<Action>, Map<HAction<Action>, Integer>> actionsReachableFromSource = manyStepsReachableActions.get(source);
                    for (HState<State, Action> destination : statesReachableFromSource.keySet()) {
                        for (Entry<HAction<Action>, Integer> entry : statesReachableFromSource.get(destination).entrySet()) {
                            HAction<Action> actionLeadingToDestination = entry.getKey();
                            Integer distanceFromSourceToDestination = entry.getValue();
                            for (Pair<Action,State> transition : destination.getTransitions()) {
                                HAction<Action> target = alphabet.getHAction(transition.getFirst());
                                Map<HAction<Action>, Integer> actionsLeadingToTarget = actionsReachableFromSource.computeIfAbsent(target, k -> new HashMap<>());
                                putmin(actionsLeadingToTarget, actionLeadingToDestination, distanceFromSourceToDestination + 1);
                            }
                        }
                    }
                }
            }

        }

    }


    /** This class represents a set of synchronized transitions, that is to say, that
     *  a transition belongs to the set if all intervening LTSs allow the action. */
    public class TransitionSet implements Cloneable {

        /** Maps actions to the number of LTSs enabling them. */
        private int[] enabledCount;

        /** The set of enabled transitions by each LTS. */
        private List<BitSet> enabledByLTS;

        /** The set of enabled transitions. */
        private Set<HAction<Action>> enabledActions;


        /** Constructor for a Transition Set (avoids initialization if alphabet is null). */
        public TransitionSet(Alphabet<Action> alphabet) {
            if (alphabet != null)
                init(alphabet);
        }


        /** Initialization for a Transition Set, marks as enabled for each LTS
         *  all the actions that do not belong to its alphabet. */
        private void init(Alphabet<Action> alphabet) {
            enabledByLTS = new ArrayList<>(ltssSize);
            enabledCount = new int[alphabet.size()];
            enabledActions = new HashSet<>();
            for (int i = 0; i < ltssSize; ++i)
                enabledByLTS.add(new BitSet(alphabet.size()));
            for (HAction<Action> hAction : alphabet) {
                Action action = hAction.getAction();
                int hash = hAction.hashCode();
                int count = 0;
                for (int i = 0; i < ltssSize; ++i) {
                    Set<Action> actionsOf_i = ltss.get(i).getActions();
                    if (!actionsOf_i.contains(action)) {
                        enabledByLTS.get(i).set(hash);
                        count++;
                    }
                }
                enabledCount[hash] = count;
                if (count == ltssSize)
                    enabledActions.add(hAction);
            }
        }


        /** Adds an action enabled by the given LTS.
         *  Returns true if the action was not enabled and it became enabled
         *  as a consequence of this addition. */
        public boolean add(int lts, HAction<Action> action) {
            boolean result = false;
            int hash = action.hashCode();
            if (!enabledByLTS.get(lts).get(hash)) {
                enabledByLTS.get(lts).set(hash);
                int count = ++enabledCount[hash];
                result = count == ltssSize;
            }
            if (result)
                enabledActions.add(action);
            return result;
        }


        /** Removes an action enabled by the given LTS.
         *  Returns true if the action was enabled and it became disabled
         *  as a consequence of this removal. */
        public boolean remove(int lts, HAction<Action> action) {
            boolean result = false;
            int hash = action.hashCode();
            if (enabledByLTS.get(lts).get(hash)) {
                enabledByLTS.get(lts).clear(hash);
                int count = enabledCount[hash]--;
                result = count == ltssSize;
            }
            if (result)
                enabledActions.remove(action);
            return result;
        }


        /** Returns the set of enabled actions of this Transition Set. */
        public Set<HAction<Action>> getEnabled() {
            return enabledActions;
        }

        /** Returns whether an action belongs to this Transition Set.
         *  That is, if all intervening LTSs allow the action. */
        public boolean contains(HAction<Action> action) {
            return enabledCount[action.hash/*hashCode()*/] == ltssSize; // replaced during aggressive inlining
        }


        /** Returns a new instance of a Transition Set by deep copying this. */
        @Override
        public TransitionSet clone() {
            TransitionSet result = new TransitionSet(null);
            result.enabledByLTS = new ArrayList<>(this.enabledByLTS.size());
            result.enabledActions = new HashSet<>(this.enabledActions);
            result.enabledCount = new int[this.enabledCount.length];
            System.arraycopy(this.enabledCount, 0, result.enabledCount, 0, this.enabledCount.length);
            for (int i = 0; i < this.enabledByLTS.size(); ++i) {
                BitSet enabledBy_i = new BitSet();
                enabledBy_i.or(enabledByLTS.get(i));
                result.enabledByLTS.add(enabledBy_i);
            }
            return result;
        }


        /** Overrides the internal representation of this Transition Set to
         *  reflect that of another set. */
        public void copy(TransitionSet other) {
            enabledActions.clear();
            enabledActions.addAll(other.enabledActions);
            System.arraycopy(other.enabledCount, 0, this.enabledCount, 0, this.enabledCount.length);
            for (int i = 0; i < this.enabledByLTS.size(); ++i) {
                BitSet enabledBy_i = this.enabledByLTS.get(i);
                enabledBy_i.clear();
                enabledBy_i.or(other.enabledByLTS.get(i));
            }
        }


        /** Returns a string representation of this set. */
        @Override
        public String toString() {
            return enabledActions.toString();
        }

    }


    /** Auxiliary function to add a value to a set contained as value of a map. */
    private static <K,V> boolean putadd(Map<K, Set<V>> map, K key, V value) {
        Set<V> set = map.get(key);
        if (set == null)
            map.put(key, set = new HashSet<>());
        return set.add(value);
    }


    /** Auxiliary function to put an element into a map, but keeping the minimum if already set. */
    public static <K, V extends Comparable<V>> boolean putmin(Map<K, V> map, K key, V value) {
        boolean result;
        V old = map.get(key);
        if (result = (old == null || old.compareTo(value) > 0)) {
            map.put(key, value);
        }
        return result;
    }


    /** Auxiliary function to put an element into a map, but keeping the maximum if already set. */
    public static <K, V extends Comparable<V>> boolean putmax(Map<K, V> map, K key, V value) {
        boolean result;
        V old = map.get(key);
        if (result = (old == null || old.compareTo(value) < 0)) {
            map.put(key, value);
        }
        return result;
    }


}