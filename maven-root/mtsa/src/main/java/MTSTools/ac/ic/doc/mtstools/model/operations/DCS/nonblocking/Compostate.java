package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import static java.util.Collections.emptyList;
import static java.util.Collections.emptySet;
import static java.util.Collections.sort;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelationImpl;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HEstimate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.Recommendation;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.Ranker;

/** This class represents a state in the parallel composition of the LTSs
 *  in the environment. These states are used to build the fragment of the
 *  environment required to reach the goal on-the-fly. The controller for
 *  the given problem can then be extracted directly from the partial
 *  construction achieved by using these states. */
public class Compostate<State, Action> implements Comparable<Compostate<State, Action>> {

    /**
     *
     */
    private final DirectedControllerSynthesisNonBlocking<State, Action> directedControllerSynthesisNonBlocking;

    /** States by each LTS in the environment that conform this state. */
    private final List<State> states; // Note: should be a set of lists for non-deterministic LTSs

    /** The estimated distance to the goal from this state. */
    private HEstimate<State, Action> estimate;

    /** Indicates whether this state is a goal (1) or an error (-1) or not yet known (0). */
    private Status status;

    /** The real distance to the goal state from this state. */
    private int distance;

    /** Depth at which this state has been expanded. */
    private int depth;

    /** A ranking of the outgoing transitions from this state. */
    public List<Recommendation<State, Action>> recommendations;

    /** An iterator for the ranking of recommendations. */
    private Iterator<Recommendation<State, Action>> recommendit;

    /** Current recommendation (or null). */
    Recommendation<State, Action> recommendation;

    /** Indicates whether the state is actively being used. */
    private boolean live;

    /** Indicates whether the state is in the open queue. */
    boolean inOpen;

    /** Indicates whether the state is controlled or not. */
    private boolean controlled;

    /** Indicates whether the state is marked, that is, every contained state is marked. */
    final boolean marked;

    /** Children states expanded following a recommendation of this state. */
    private final BinaryRelation<HAction<State, Action>, Compostate<State, Action>> exploredChildren;

    /** Children states expanded through uncontrollable transitions. */
    private final Set<Compostate<State, Action>> childrenExploredThroughUncontrollable;

    /** Children states expanded through controllable transitions. */
    private final Set<Compostate<State, Action>> childrenExploredThroughControllable;

    /** Parents that expanded into this state. */
    private final BinaryRelation<HAction<State, Action>, Compostate<State, Action>> parents;

    /** Set of actions enabled from this state. */
    private final Set<HAction<State, Action>> transitions;

    /** Stores target states (i.e., already visited marked states) to reach from this state. */
    private List<Set<State>> targets = emptyList();

    /** Stores state distance to a marked state in a winning loop and child of this best path*/
    private Pair<Integer, Compostate<State, Action>> bestControllableChild;

    /** todo esto es para poder guardarme las transiciones a usar en setGoal sin tener pares state/action en gather */
    private HAction<State, Action> potenciallyGoodTransition;

    private boolean hasGoalChild = false;
    private boolean hasErrorChild = false;


    /** Constructor for a Composed State. */
    public Compostate(DirectedControllerSynthesisNonBlocking<State, Action> directedControllerSynthesisNonBlocking, List<State> states) {
        this.directedControllerSynthesisNonBlocking = directedControllerSynthesisNonBlocking;
        this.states = states;
        this.status = Status.NONE;
        this.distance = DirectedControllerSynthesisNonBlocking.INF;
        this.depth = DirectedControllerSynthesisNonBlocking.INF;
        this.live = false;
        this.inOpen = false;
        this.controlled = true; // we assume the state is controlled until an uncontrollable recommendation is obtained
        this.exploredChildren = new BinaryRelationImpl<>();
        this.childrenExploredThroughUncontrollable = new HashSet<>();
        this.childrenExploredThroughControllable = new HashSet<>();
        this.parents = new BinaryRelationImpl<>();
        this.bestControllableChild = new Pair<>(-1,null);
        boolean marked = true;
        for (int lts = 0; marked && lts < this.directedControllerSynthesisNonBlocking.ltssSize; ++lts)
            marked &= this.directedControllerSynthesisNonBlocking.defaultTargets.get(lts).contains(states.get(lts));
        this.marked = marked;
        this.transitions = buildTransitions();
    }


    /** Returns the states that conform this composed state. */
    public List<State> getStates() {
        return states;
    }


    /** Returns the distance from this state to the goal state (INF if not yet computed). */
    public int getDistance() {
        return distance;
    }


    /** Sets the distance from this state to the goal state. */
    public void setDistance(int distance) {
        this.distance = distance;
    }


    /** Returns the depth of this state in the exploration tree. */
    public int getDepth() {
        return depth;
    }


    /** Sets the depth for this state. */
    public void setDepth(int depth) {
        if (this.depth > depth)
            this.depth = depth;
    }


    /** Indicates whether this state has been evaluated, that is, if it has
     *  a valid ranking of recommendations. */
    public boolean isEvaluated() {
        return recommendations != null;
    }

    public boolean isDeadlock(){
        return getTransitions().isEmpty();
    }


    ///** Returns whether this state is marked (i.e., all its components are marked). */
    //public boolean isMarked() { // removed during aggressive inlining
    //  return marked;
    //}


    /** Returns the target states to be reached from this state as a list of sets,
     *  which at the i-th position holds the set of target states of the i-th LTS. */
    public List<Set<State>> getTargets() {
        return targets;
    }


    /** Returns the target states of a given LTS to be reached from this state. */
    @SuppressWarnings("unchecked")
    public Set<State> getTargets(int lts) {
        return targets.isEmpty() ? (Set<State>)emptySet() : targets.get(lts);
    }


    /** Sets the given set as target states for this state (creates
     *  aliasing with the argument set). */
    public void setTargets(List<Set<State>> targets) {
        this.targets = targets;
    }


    /** Adds a state to this state's targets. */
    public void addTargets(Compostate<State, Action> compostate) {
        List<State> states = compostate.getStates();
        if (targets.isEmpty()) {
            targets = new ArrayList<>(this.directedControllerSynthesisNonBlocking.ltssSize);
            for (int lts = 0; lts < this.directedControllerSynthesisNonBlocking.ltssSize; ++lts)
                targets.add(new HashSet<State>());
        }
        for (int lts = 0; lts < this.directedControllerSynthesisNonBlocking.ltssSize; ++lts)
            targets.get(lts).add(states.get(lts));
    }


    /** Returns this state's status. */
    public Status getStatus() {
        return status;
    }


    /** Sets this state's status. */
    public void setStatus(Status status) {
        //System.err.println(this.toString() + " status was: " + this.status + " now is: " + status);
        if (this.status != Status.ERROR || status == Status.ERROR)
            this.status = status;
    }


    /** Indicates whether this state's status equals some other status. */
    public boolean isStatus(Status status) {
        return this.status == status;
    }


    /** Sorts this state's recommendations in order to be iterated properly. */
    public Recommendation<State, Action> rankRecommendations() {
        Recommendation<State, Action> result = null;
        if (!recommendations.isEmpty()) {
            sort(recommendations, new Ranker<State, Action>());
            result = recommendations.get(0);
        }
        return result;
    }


    /** Sets up the recommendation list. */
    public void setupRecommendations() {
        if (recommendations == null)
            recommendations = new ArrayList<>();
    }


    /** Adds a new recommendation to this state and returns whether an
     *  error action has been introduced (no other recommendations should
     *  be added after an error is detected).
     *  Recommendations should not be added after they have been sorted and
     *  with an iterator in use. */
    public boolean addRecommendation(HAction<State, Action> action, HEstimate<State, Action> estimate) {
        boolean uncontrollableAction = !action.isControllable();
        if (controlled) { // may not work with lists of recommendations
            if (uncontrollableAction)
                controlled = false;
        }
        if (!estimate.isConflict()) // update recommendation
            recommendations.add(new Recommendation<State, Action>(this, action, estimate));
        boolean error = uncontrollableAction && estimate.isConflict();
        if (error){// an uncontrollable state with at least one INF estimate is an automatic error
            recommendations.clear();
            this.setStatus(Status.ERROR);
        }
        return error;
    }


    /** Returns whether the iterator points to a valid recommendation. */
    public boolean hasValidRecommendation() {
        return /*isEvaluated()*/recommendations != null/**/ && recommendation != null; // replaced during aggressive inlining
    }


    /** Returns whether the iterator points to a valid uncontrollable recommendation. */
    public boolean hasValidUncontrollableRecommendation() {
        return /*hasValidRecommendation()*/recommendation != null/**/ && !recommendation.getAction().isControllable(); // replaced during aggressive inlining
    }

    /** Returns whether the iterator points to a valid controllable recommendation. */
    public boolean hasValidControllableRecommendation() { //strongly relies on recommendations being uncontrollable first and controllable last
        return recommendation != null && recommendations.get(recommendations.size() - 1).getAction().isControllable();
    }

    /** Advances the iterator to the next recommendation. */
    public Recommendation<State, Action> nextRecommendation() {
        Recommendation<State, Action> result = recommendation;
        updateRecommendation();
        return result;
    }

    /** Peek the next recommendation, without advancing the iterator. */
    public Recommendation<State, Action> peekRecommendation() {
        return recommendation;
    }

    /** Initializes the recommendation iterator guaranteeing representation invariants. */
    public void initRecommendations() {
        recommendit = recommendations.iterator();
        updateRecommendation();
    }


    /** Initializes the recommendation iterator and current estimate for the state. */
    private void updateRecommendation() {
        if (recommendit.hasNext()) {
            recommendation = recommendit.next();
            estimate = recommendation.getEstimate(); // update this state estimate in case the state is reopened
        } else {
            recommendation = null;
        }
    }


    /** Clears all recommendations from this state. */
    public void clearRecommendations() {
        if (isEvaluated()) {
            recommendations.clear();
            recommendit = null;
            recommendation = null;
        }
    }


    /** Returns whether this state is being actively used. */
    public boolean isLive() {
        return live;
    }

    public boolean hasGoalChild(){
        return hasGoalChild;
    }

    public void setHasGoalChild() {
        this.hasGoalChild = true;
    }


    public boolean hasErrorChild(){
        return hasErrorChild;
    }

    public void setHasErrorChild() {
        this.hasErrorChild = true;
    }


    /** Returns whether this state has a child with the given status. */
    public boolean hasStatusChild(Status status) {
        boolean result = false;
        for (Pair<HAction<State, Action>,Compostate<State, Action>> transition : getExploredChildren()) {
            if (result = transition.getSecond().status == status) break;
        }
        return result;
    }


    /** Adds this state to the open queue (reopening it if was previously closed). */
    public boolean open() {
        boolean result = false;
        live = true;
        if (!inOpen) {
            if (inOpen = !hasStatusChild(Status.NONE)) {
                result = this.directedControllerSynthesisNonBlocking.open.add(this);
            } else { // we are reopening a state, thus we reestablish it's exploredChildren instead
                for (Pair<HAction<State, Action>,Compostate<State, Action>> transition : getExploredChildren()) {
                    Compostate<State, Action> child = transition.getSecond();
                    if (!child.isLive() && child.status == Status.NONE && child.hasValidRecommendation()) // !isGoal(child)
                        result |= child.open();
                }
                if (inOpen = (!result || isControlled()))
                    result = this.directedControllerSynthesisNonBlocking.open.add(this);
            }
        }
        return result;
    }


    /** Closes this state to avoid further exploration. */
    public void close() {
        live = false;
    }


    /** Returns whether this state is controllable or not. */
    public boolean isControlled() {
        return controlled;
    }


    /** Returns the set of actions enabled from this composed state. */
    public Set<HAction<State, Action>> getTransitions() {
        return transitions;
    }


    /** Initializes the set of actions enabled from this composed state. */
    private Set<HAction<State, Action>> buildTransitions() { // Note: here I can code the wia and ia behavior for non-deterministic ltss
        Set<HAction<State, Action>> result = new HashSet<>();
        if (this.directedControllerSynthesisNonBlocking.facilitators == null) {
            for (int i = 0; i < states.size(); ++i) {
                for (Pair<Action,State> transition : this.directedControllerSynthesisNonBlocking.ltss.get(i).getTransitions(states.get(i))) {
                    HAction<State, Action> action = this.directedControllerSynthesisNonBlocking.alphabet.getHAction(transition.getFirst());
                    this.directedControllerSynthesisNonBlocking.allowed.add(i, action);
                }
            }
        } else {
            for (int i = 0; i < states.size(); ++i)
                if (!this.directedControllerSynthesisNonBlocking.facilitators.get(i).equals(states.get(i)))
                    for (Pair<Action,State> transition : this.directedControllerSynthesisNonBlocking.ltss.get(i).getTransitions(this.directedControllerSynthesisNonBlocking.facilitators.get(i))) {
                        HAction<State, Action> action = this.directedControllerSynthesisNonBlocking.alphabet.getHAction(transition.getFirst());
                        this.directedControllerSynthesisNonBlocking.allowed.remove(i, action); // remove old non-shared facilitators transitions
                    }
            for (int i = 0; i < states.size(); ++i)
                if (!this.directedControllerSynthesisNonBlocking.facilitators.get(i).equals(states.get(i)))
                    for (Pair<Action,State> transition : this.directedControllerSynthesisNonBlocking.ltss.get(i).getTransitions(states.get(i))) {
                        HAction<State, Action> action = this.directedControllerSynthesisNonBlocking.alphabet.getHAction(transition.getFirst());
                        this.directedControllerSynthesisNonBlocking.allowed.add(i, action); // add new non-shared facilitators transitions
                    }
        }
        result.addAll(this.directedControllerSynthesisNonBlocking.allowed.getEnabled());
        this.directedControllerSynthesisNonBlocking.facilitators = states;
        return result;
    }


    /** Adds an expanded child to this state. */
    public void addChild(HAction<State, Action> action, Compostate<State, Action> child) {
        if(action.isControllable()){
            childrenExploredThroughControllable.add(child);
        }else {
            childrenExploredThroughUncontrollable.add(child);
        }

        exploredChildren.addPair(action, child);
    }


    /** Returns all transition leading to exploredChildren of this state. */
    public BinaryRelation<HAction<State, Action>,Compostate<State, Action>> getExploredChildren() {
        return exploredChildren;
    }

    public Set<Compostate<State, Action>> getChildrenExploredThroughUncontrollable() {
        return childrenExploredThroughUncontrollable;
    }

    public Set<Compostate<State, Action>> getChildrenExploredThroughControllable() {
        return childrenExploredThroughControllable;
    }



    /** Returns all exploredChildren of this state. */
    public List<Compostate<State, Action>> getExploredChildrenCompostates() {
        List<Compostate<State, Action>> childrenCompostates = new ArrayList<>();
        for (Pair<HAction<State, Action>,Compostate<State, Action>> transition : exploredChildren){
            Compostate<State, Action> child = transition.getSecond();
            childrenCompostates.add(child);
        }
        return childrenCompostates;
    }


    /** Returns the distance to the goal of a child of this compostate following a given action. */
    public int getChildDistance(HAction<State, Action> action) {
        int result = DirectedControllerSynthesisNonBlocking.UNDEF; // exploredChildren should never be empty or null
        for (Compostate<State, Action> compostate : exploredChildren.getImage(action)) { // Note: maximum of non-deterministic exploredChildren
            if (result < compostate.getDistance())
                result = compostate.getDistance();
        }
        return result;
    }


    /** Adds an expanded parent to this state. */
    public void addParent(HAction<State, Action> action, Compostate<State, Action> parent) {
        parents.addPair(action, parent);
        setDepth(parent.getDepth() + 1);
    }


    /** Removes a closed parent from this state. */
    public void removeParent(HAction<State, Action> action, Compostate<State, Action> parent) {
        parents.removePair(action, parent);
    }


    /** Returns the inverse transition leading to parents of this state. */
    public BinaryRelation<HAction<State, Action>,Compostate<State, Action>> getParents() {
        return parents;
    }

    /** Compares two composed states by their estimated distance to a goal by (<=). */
    @Override
    public int compareTo(Compostate<State, Action> o) {
        Recommendation<State, Action> r1 = this.recommendation;
        Recommendation<State, Action> r2 = o.recommendation;

        // FIXME: parece que pueden quedar compostates con recom en null. Hay que investigar.
        if (r1 == null) return 1;
        if (r2 == null) return -1;

        // FIXME: la comparación de recommendations no chequea controlabilidad,
        // así que nos fijamos acá manualmente. Creo que esto hace que el BFS sea
        // más inteligente de lo que se quiere, porque a veces va a priorizar
        // por controlabilidad. Habría que re-pensar cómo hacer para que la
        // comparación de Compostates la dicte la heurística.
        int c1 = r1.getAction().isControllable() ? 1 : 0;
        int c2 = r2.getAction().isControllable() ? 1 : 0;
        int result = c1 - c2;
        if (result == 0)
            result = c1 == 1 ? r1.compareTo(r2) : r2.compareTo(r1);
        // NOTE: solo estamos comparando la primera recommendation, y desempatando
        // por profundidad.
        if (result == 0)
            result = this.depth - o.depth;
        return result;
    }

    /** Clears the internal state removing parent and exploredChildren. */
    public void clear() {
        exploredChildren.clear();
        if (!this.directedControllerSynthesisNonBlocking.nonblocking) // this is a quick fix to allow reopening weak states marked as errors
            this.directedControllerSynthesisNonBlocking.compostates.remove(states);
    }


    /** Returns the string representation of a composed state. */
    @Override
    public String toString() {
        return states.toString();
    }

    public HAction<State, Action> getPotenciallyGoodTransition() {
        return potenciallyGoodTransition;
    }

    public void setPotenciallyGoodTransition(HAction<State, Action> potenciallyGoodTransition) {
        this.potenciallyGoodTransition = potenciallyGoodTransition;
    }

    public void setBestControllable(Integer i, Compostate<State, Action> c) {
        assertTrue("set best controllable to non goal state", this.isStatus(Status.GOAL));
        bestControllableChild = new Pair<>(i,c);
    }

    public Pair<Integer, Compostate<State, Action>> getBestControllable() {
        return bestControllableChild;
    }
}