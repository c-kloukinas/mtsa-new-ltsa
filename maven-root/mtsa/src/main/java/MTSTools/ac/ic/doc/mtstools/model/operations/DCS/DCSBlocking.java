package MTSTools.ac.ic.doc.mtstools.model.operations.DCS;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class DCSBlocking<State, Action> extends DirectedControllerSynthesis<State, Action> {

    protected void open(Compostate parent, Recommendation recommendation, Compostate child) {
        //System.err.println(parent.toString() + " -> " + recommendation.toString() + " -> " + child.toString());
        if (isError(child)) {
            propagateError(newHashSet(child), newHashSet(parent));

        } else if (isGoal(child)) {
            propagateGoal(newHashSet(child), newHashSet(parent));

        } else if (closingALoop(child, parent)) {
            gatherLoopStates(child);
            Set<Compostate> c;

            if (probablyWinningStates.isEmpty()) {
                c = gatherError();
                propagateError(c, null);
            } else {
                c = gatherGoal();

                if (c.size() == 0) {
                    c = gatherError();
                    propagateError(c, null);
                } else {
                    propagateGoal(c, null);
                }
            }

        } else { // otherwise we keep exploring
            if (!child.isLive()) {
                expandChild(parent, recommendation, child);
            }
        }
        clearLoopDetection();
    }


    private Set<Compostate> playerCanForceSet(Set<Compostate> c, Set<Compostate> target, boolean allowNones){
        Set<Compostate> k = new HashSet<>(target);
        /*TODO FIXME esto es re ineficiente, pero queremos que lo que esta afuera de C tambien pueda ser target
         *   quizas queda mejor si miramos si arriba para abajo en vez de abajo para arriba?*/
        Set<Compostate> lastAddedStates;
        Set<Compostate> statesToCheck;
        if(target.isEmpty()) {
            lastAddedStates = new HashSet<>(c);
            statesToCheck = new HashSet<>(c);
        }else{
            lastAddedStates = new HashSet<>(target);
            statesToCheck = new HashSet<>(target);
        }
        //System.err.println("playerCanForceSet with c = " + c.toString() + "target = " + target.toString());

        while(!lastAddedStates.isEmpty()){
            lastAddedStates.clear();

            for (Compostate state : statesToCheck) {
                for (Pair<HAction,Compostate> parentActionAndState : state.getParents()) {
                    HAction action = parentActionAndState.getFirst();
                    Compostate v = parentActionAndState.getSecond();
                    if(c.contains(v) && playerCanForce(v, k, allowNones, c)) {
                        if (k.add(v)) lastAddedStates.add(v);
                    }
                }
            }

            statesToCheck.clear();
            statesToCheck.addAll(lastAddedStates);
        }

        return k;
    }

    private boolean playerCanForce(Compostate v, Set<Compostate> k, boolean allowNones, Set<Compostate> c) {
        boolean result = true;
        boolean hasWayOfReachingNones = false;
        boolean hasWayOfReachingK = false;

        if(v.hasValidUncontrollableRecommendation()){
            result= allowNones;
            hasWayOfReachingNones = true;
            v.open();
        }

        for (Pair<HAction,Compostate> transition : v.getExploredChildren()) {
            HAction action = transition.getFirst();
            Compostate child = transition.getSecond();

            if(k.contains(child)) hasWayOfReachingK = true;

            if(!k.contains(child) && !action.isControllable() && !child.isStatus(Status.GOAL)){
                if(!c.contains(child) && child.isStatus(Status.NONE)){
                    result &= allowNones;
                    hasWayOfReachingNones = true;
                } else {
                    result = false;
                }
            }

            if(!result) break; //con q exista una q se va ya esta
        }

        if (!hasWayOfReachingK && (!hasWayOfReachingNones || !allowNones)) result = false;

        return result;
    }

    private Set<Compostate> ambientCanForceSet(Set<Compostate> c, Set<Compostate> target, boolean allowNones){

        Set<Compostate> k = new HashSet<>(target);
        /*TODO FIXME esto es re ineficiente, pero queremos que lo que esta afuera de C tambien pueda ser target
         *   quizas queda mejor si miramos si arriba para abajo en vez de abajo para arriba?*/
        Set<Compostate> lastAddedStates;
        Set<Compostate> statesToCheck;
        if(target.isEmpty()) {
            lastAddedStates = new HashSet<>(c);
            statesToCheck = new HashSet<>(c);
        }else{
            lastAddedStates = new HashSet<>(target);
            statesToCheck = new HashSet<>(target);
        }
        //System.err.println("ambientCanForceSet with c = " + c.toString() + "target = " + target.toString());



        while(!lastAddedStates.isEmpty()){
            lastAddedStates.clear();

            for (Compostate state : statesToCheck) {
                for (Pair<HAction,Compostate> parentActionAndState : state.getParents()) {
                    HAction action = parentActionAndState.getFirst();
                    Compostate v = parentActionAndState.getSecond();
                    if(c.contains(v) && ambientCanForce(v, k, allowNones, c)){
                        if(k.add(v)) lastAddedStates.add(v);
                    }
                }
            }

            statesToCheck.clear();
            statesToCheck.addAll(lastAddedStates);
        }

        return k;
    }

    private boolean ambientCanForce(Compostate v, Set<Compostate> k, boolean allowNones, Set<Compostate> c) {
        boolean result = false;
        boolean aControllableEscapesK = false;

        for (Pair<HAction,Compostate> transition : v.getExploredChildren()) {
            HAction action = transition.getFirst();
            Compostate child = transition.getSecond();

            if(c.contains(child) && !k.contains(child) && child.isStatus(Status.NONE)) aControllableEscapesK = true;

            if(!action.isControllable()){
                if(k.contains(child) || child.isStatus(Status.ERROR)){
                    result = true;
                }

                if(!c.contains(child) && child.isStatus(Status.NONE)){
                    result |= allowNones;
                }
            }else{
                if(!k.contains(child) && !child.isStatus(Status.ERROR)){
                    aControllableEscapesK = true;
                }

                if(child.isStatus(Status.NONE)){
                    aControllableEscapesK |= allowNones;
                }
            }

            if(result) break; //con q exista una no controlable q se queda ya esta
        }

        if(!result && v.hasValidControllableRecommendation()){
            aControllableEscapesK = true;
            v.open();
        }

        if(!result && !aControllableEscapesK) result = true;

        if(!result && v.hasValidUncontrollableRecommendation()){
            result |= allowNones;
            v.open();
        }

        return result;
    }

    private Set<Compostate> gatherGoal() {
        Set<Compostate> c = new HashSet<>(loop);
        //System.err.println("we are gatheringGoals with c: " + c.toString());
        int previous_size = 0;

        while(previous_size != c.size()) {
            //System.err.println("c is: " + c.toString());
            previous_size = c.size();
            Set<Compostate> r = playerCanForceSet(c, probablyWinningStates, false); //todo ojo que probablyWinningStates incluye los q pueden llegar a GOAL
            //System.err.println("r is: " + r.toString());
            Set<Compostate> tr = new HashSet<>(c);
            tr.removeAll(r);
            //System.err.println("tr is: " + tr.toString());
            Set<Compostate> w = ambientCanForceSet(c, tr, true);
            //System.err.println("w is: " + w.toString());
            c.removeAll(w);
        }

        //System.err.println("newGoals: " + c.toString());
        for(Compostate state:c){
            setGoal(state, null);
        }

        return c;
    }


    protected void propagateGoal(Set<Compostate> newGoals, Set<Compostate> parent) {
        Set<Compostate> ancestors;
        if(parent != null && parent.size()>0){
            ancestors = ancestorsUpToGoalOrError(parent);
            ancestors.addAll(parent);
        }else{
            ancestors = ancestorsUpToGoalOrError(newGoals);
        }
        Set<Compostate> c = playerCanForceSet(ancestors, newGoals, false);
        for (Compostate state : c) {
            setGoal(state, null);
        }
    }

    private Set<Compostate> gatherError() {
        Set<Compostate> c = new HashSet<>(loop);
        Set<Compostate> p = new HashSet<>(c);
        //System.err.println("we are gatheringErrors with c: " + c.toString());
        int previous_size = 0;

        while(previous_size != c.size()) {
            //System.err.println("c is: " + c.toString());
            previous_size = c.size();
            Set<Compostate> r = playerCanForceSet(c, probablyWinningStates, true); //todo ojo que probablyWinningStates incluye los q pueden llegar a GOAL
            //System.err.println("r is: " + r.toString());
            Set<Compostate> tr = new HashSet<>(c);
            tr.removeAll(r);
            //System.err.println("tr is: " + tr.toString());
            Set<Compostate> w = ambientCanForceSet(c, tr, false);
            //System.err.println("w is: " + w.toString());
            c.removeAll(w);
        }
        p.removeAll(c);

        //System.err.println("newErrors: " + p.toString());
        for(Compostate state:p){
            setError(state);
        }

        return p;
    }

    protected void propagateError(Set<Compostate> newErrors, Set<Compostate> parent) {
        Set<Compostate> ancestors;
        if(parent != null && parent.size()>0){
            ancestors = ancestorsUpToGoalOrError(parent);
            ancestors.addAll(parent);
        }else{
            ancestors = ancestorsUpToGoalOrError(newErrors);
        }
        Set<Compostate> p = ambientCanForceSet(ancestors, newErrors, false);
        for (Compostate state : p) {
            setError(state);
        }
    }

    /** Returns a list of marked states per LTS. */
    protected List<Set<State>> buildDefaultTargets() {
        List<Set<State>> result = new ArrayList<>();
        for (int i = 0; i < guarantees.size(); ++i) {
            LTS<State,Action> lts = guarantees.get(i);
            Set<State> markedStates = new HashSet<>();
            if (lts instanceof MarkedLTSImpl) {
                markedStates.addAll(((MarkedLTSImpl<State,Action>)lts).getMarkedStates());
            } else {
                //we should never enter here
                fail("There was an LTS without marked states in guarantees");
                markedStates.addAll(lts.getStates());
                markedStates.remove(-1L); // -1 is never marked since it is used to represent errors
            }
            result.add(markedStates);
        }
        return result;
    }
}
