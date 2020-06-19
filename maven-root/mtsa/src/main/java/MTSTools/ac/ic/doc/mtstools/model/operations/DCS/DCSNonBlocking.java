package MTSTools.ac.ic.doc.mtstools.model.operations.DCS;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;

import java.util.*;

public class DCSNonBlocking<State, Action> extends DirectedControllerSynthesis<State, Action> {

    protected void open(Compostate parent, Recommendation recommendation, Compostate child) {
        //System.err.println(parent.toString() + " -> " + recommendation.toString() + " -> " + child.toString());
        if (isError(child) ){
            propagateError(newHashSet(child), newHashSet(parent));

        } else if (isGoal(child) ){
            propagateGoal(newHashSet(child), newHashSet(parent));

        } else if(closingALoop(child, parent)){

            //boolean newLoopIsTheOldOne = false;
            //System.err.println("olderProbablyWinningStatesSize: " + olderProbablyWinningStates.size());
            //System.err.println("ProbablyWinningStates: " + probablyWinningStates.size());
            if(loop.contains(child) && loop.contains(parent)){
                //newLoopIsTheOldOne = true;
                probablyWinningStates.clear();
                probablyWinningStates.addAll(olderProbablyWinningStates);
            }else{
                gatherLoopStates(child);
                olderProbablyWinningStates.clear();
                olderProbablyWinningStates.addAll(probablyWinningStates);
            }
            //System.err.println("gatherLoopSize: " + loop.size());

            //only if we discovered a new Compostate for the loop or if the action was uncontrollable we can find new goals.
            //if (probablyWinningStates.size()>0 && (!recommendation.action.isControllable() || !newLoopIsTheOldOne )){
            if(probablyWinningStates.size()>0){
                gatherGoal();
            } else {
                gatherError();
            }

        } else { // otherwise we keep exploring
            if (!child.isLive()) {
                expandChild(parent, recommendation, child);
            }
        }

        clearLoopDetection();
    }


    private void gatherGoal() {
        Set<Compostate> c = new HashSet<>(loop);
        //System.err.println("we are gatheringGoals with c: " + c.toString());
        int previous_size = 0;

        while(previous_size != c.size() && probablyWinningStates.size() >0){
            previous_size = c.size();

            Iterator<Compostate> it = c.iterator();
            while (it.hasNext()) {
                Compostate state = it.next();
                //sacar los que son forzados a irse
                if(forcedByEnvironmentToLeave(state, c)){
                    if (state.hasGoalChild() || state.marked) probablyWinningStates.remove(state);
                    it.remove();
                }else{
                    //sacar a los que no llega nadie
                    boolean hasParentInC = false;
                    for (Pair<HAction,Compostate> ancestorActionAndState : state.getParents()) {
                        Compostate ancestor = ancestorActionAndState.getSecond();
                        if(c.contains(ancestor)) hasParentInC = true;
                    }
                    if(!hasParentInC){
                        if (state.hasGoalChild() || state.marked) probablyWinningStates.remove(state);
                        it.remove();
                    }
                }

            }
        }

        //we check that the final c is valid
        if(c.isEmpty() || probablyWinningStates.size()<=0){
            return;
        }

        auxiliarListStates.clear();
        auxiliarListStates.addAll(probablyWinningStates);
        visited.addAll(probablyWinningStates);

        Set<Compostate> mccc = new HashSet<>(probablyWinningStates);

        for (int i = 0; i < auxiliarListStates.size(); ++i) {
            Compostate state = auxiliarListStates.get(i);
            for (Pair<HAction,Compostate> predecesor : state.getParents()) {
                Compostate predState = predecesor.getSecond();

                if(c.contains(predState) && visited.add(predState)){
                    mccc.add(predState);
                    auxiliarListStates.add(predState);
                }
            }
        }
        auxiliarListStates.clear();

        //marco todos los estados de c como goal
        for (Compostate state : mccc) { //fixme en realidad "performe" a ver si se puede hacer más performante
            for (Pair<HAction,Compostate> transition : state.getExploredChildren()) {
                HAction action = transition.getFirst();
                Compostate child = transition.getSecond();
                if(mccc.contains(child)){
                    setGoal(state, action);
                }
            }
        }

        propagateGoal(mccc, null);
    }

    protected void propagateGoal(Set<Compostate> newGoals, Set<Compostate> parent) {
        Set<Compostate> ancestors;
        if(parent != null && parent.size()>0){
            ancestors = ancestorsUpToGoalOrError(parent);
            ancestors.addAll(parent);
        }else{
            ancestors = ancestorsUpToGoalOrError(newGoals);
        }

        Set<Compostate> c = new HashSet<>(ancestors);
        int previous_size = 0;
        //System.err.println("we are propagatingGoals with newGoals: " + newGoals.toString());

        while(previous_size != c.size()) {
            previous_size = c.size();

            Set<Compostate> targetsAncestors = gatherWinningTargetsAncestorsForPropagateGoal(c);

            //sacar los que son forzados a irse ó no llegan a targets
            c.removeIf(state -> forcedByEnvironmentToLeave(state, c) || !targetsAncestors.contains(state));
        }

        for(Compostate state: c){
            setGoal(state, state.getPotenciallyGoodTransition());
        }
    }

    private void gatherError() {
        //System.err.println("we are gatheringErrors with loop: " + loop.toString());
        boolean existsAPathToNoneOrGoal = false;

        for (Compostate state: loop) {
            if(state.recommendation != null){
                existsAPathToNoneOrGoal = true;
                break;
            }
            for (Pair<HAction,Compostate> transition : state.getExploredChildren()) { //hasChildNoneNotInLoop
                Compostate child = transition.getSecond();

                if((child.isStatus(Status.NONE) && !loop.contains(child)) || child.isStatus(Status.GOAL)){
                    existsAPathToNoneOrGoal = true;
                    break;
                }
            }
        }

        if(!existsAPathToNoneOrGoal){
            for(Compostate state: loop){
                setError(state);
            }
            propagateError(loop, null);
        } else{
            for(Compostate state : loop){
                if(state.hasValidRecommendation()){
                    state.open();
                }
            }
        }
    }

    protected void propagateError(Set<Compostate> newErrors, Set<Compostate> parent) {
        Set<Compostate> ancestors;
        if(parent != null && parent.size()>0){
            ancestors = ancestorsUpToGoalOrError(parent);
            ancestors.addAll(parent);
        }else{
            ancestors = ancestorsUpToGoalOrError(newErrors);
        }

        Set<Compostate> winners = new HashSet<>(ancestors);
        //System.err.println("we are propagatingErrors with newErrors: " + newErrors.toString());
        int previous_size = 0;

        while(previous_size != winners.size()) {
            previous_size = winners.size();

            Set<Compostate> targetsAncestors = gatherWinningTargetsForPropagateError(ancestors);

            Iterator<Compostate> it = winners.iterator();
            while (it.hasNext()) {
                Compostate state = it.next();
                if(forcedToError(state) || !targetsAncestors.contains(state)){
                    it.remove();
                    setError(state);
                }
            }
        }

        for(Compostate state : winners){
            if(state.hasValidRecommendation()){
                state.open();
            }
        }

    }

    //fixme esta funcion y gatherWinningTargetsAncestorsForPropagateGoal son muy parecidas, se podrían unir
    private Set<Compostate> gatherWinningTargetsForPropagateError(Set<Compostate> c) {
        Set<Compostate> targets = new HashSet<>();
        for(Compostate state : c) {
            if (state.isStatus(Status.GOAL) || state.recommendation != null) {
                targets.add(state);
            }

            for (Pair<HAction,Compostate> transition : state.getExploredChildren()) {
                Compostate child = transition.getSecond();

                if (child.isStatus(Status.GOAL) || (child.isStatus(Status.NONE) && !c.contains(child))) {
                    targets.add(child);
                }
            }
        }
        return gatherTargetAncestors(c, targets);
    }

    private Set<Compostate> gatherWinningTargetsAncestorsForPropagateGoal(Set<Compostate> c) {
        Set<Compostate> targets = new HashSet<>();
        for(Compostate state : c){
            if(state.isStatus(Status.GOAL)){
                targets.add(state); //fixme a esto no se llega nunca porque c ya no contiene Goals
            }

            for (Pair<HAction,Compostate> transition : state.getExploredChildren()) {
                Compostate child = transition.getSecond();

                if(child.isStatus(Status.GOAL)){
                    targets.add(child);
                }
            }
        }

        return gatherTargetAncestors(c, targets);
    }

    private Set<Compostate> gatherTargetAncestors(Set<Compostate> c, Set<Compostate> targets) {
        Set<Compostate> targetsAncestors = new HashSet<>(targets);

        auxiliarListStates.addAll(targets);
        //agarro los ancestros de todos los targets, no agrego los goals, errores y paro al salir de c
        for (int i = 0; i < auxiliarListStates.size(); ++i) {
            Compostate state = auxiliarListStates.get(i);

            for (Pair<HAction,Compostate> predecesorActionAndState : state.getParents()) {
                Compostate parent = predecesorActionAndState.getSecond();

                if (isError(parent) || parent.isStatus(Status.GOAL) || !c.contains(parent)) {
                    continue;
                }

                parent.setPotenciallyGoodTransition(predecesorActionAndState.getFirst()); //fixme no hay que chequear nada?

                if (targetsAncestors.add(parent)) {
                    auxiliarListStates.add(parent);
                }
            }
        }
        auxiliarListStates.clear();
        return targetsAncestors;
    }

    private boolean forcedByEnvironmentToLeave(Compostate state, Set<Compostate> targets) {
        if(state.hasValidUncontrollableRecommendation()){
            state.open();
            return true;
        }
        boolean existsOneThatStays = false;
        for (Compostate child : state.getChildrenExploredThroughUncontrollable()) {
            if(!(targets.contains(child) || child.isStatus(Status.GOAL))){
                state.open();
                return true;
            } else{
                existsOneThatStays = true;
            }
        }

        if(existsOneThatStays) return false; //hay al menos una U que lo deja

        for (Compostate child : state.getChildrenExploredThroughControllable()) {
            if(targets.contains(child) || child.isStatus(Status.GOAL)) return false;
        }

        state.open();
        return true;
    }

    /** Returns a list of marked states per LTS. */
    protected List<Set<State>> buildDefaultTargets() {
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
}
