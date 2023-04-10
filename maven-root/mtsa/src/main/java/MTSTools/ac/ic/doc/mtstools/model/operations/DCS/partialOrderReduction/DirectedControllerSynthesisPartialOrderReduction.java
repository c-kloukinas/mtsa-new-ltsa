package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.partialOrderReduction;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedWithIllegalLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Statistics;

import java.util.*;

public class DirectedControllerSynthesisPartialOrderReduction<State, Action> {
    List<MarkedWithIllegalLTSImpl<State, Action>> ltss;
    Set<Action> alphabet;
    Set<Action> controllables;
    //result
    MarkedWithIllegalLTSImpl<Long,Action> director;
    //For each j: min i such that E_i and E_j are isomorphic
    List<Integer> isomorphismGroup = new ArrayList<>();;
    //For each j: if j != isomorphismGroup[j] = i: f_a[j] contains a biyective function that shows that E_i and E_j are isomorphic
    List<Map<Action,Action>> f_a = new ArrayList<>();;
    List<Map<Action,Action>> f_a_inverse = new ArrayList<>();;

    private Statistics statistics = new Statistics();

    private class isomorphismComputator {

        public void computeIsomorphism(){
            for(int j = 0; j < ltss.size(); j++){
                isomorphismGroup.add(j);
                f_a.add(new HashMap<>());
                f_a_inverse.add(new HashMap<>());
                for(int i = 0; i < j; i++){
                    if(isomorphismGroup.get(i).equals(i) && areIsomorphic(i,j)) {
                        isomorphismGroup.set(j,i);
                        for(Action l1 : alphabet){
                            if(f_a.get(j).containsKey(l1)) {
                                Action l2 = f_a.get(j).get(l1);
                                f_a_inverse.get(j).put(l2,l1);
                            }
                        }
                        break;
                    }
                }
            }
        }

        //Decides if components E_i and E_j are isomorphic
        //In case they are it computes the renaming function for the actions and renames the states of E_j to satisfy that equivalent states are represented with the same number in both components
        private boolean areIsomorphic(int i, int j){
            if(!satisfyEasyToCheckNecessaryConditionsForIsomorphism(i,j)) return false;
            Set<Pair<Action,Action>> haveSameEffectInOtherComponents = computePairsOfActionsThathaveSameEffectInOtherComponents(i,j);

            //iterar sobre biyecciones de (A_E_i - A_E_j) en (A_E_j - A_E_i) a ver si alguna sirve
            MarkedWithIllegalLTSImpl<State, Action> E_i = ltss.get(i), E_j= ltss.get(j);
            Set<Action> left = new HashSet<>(E_i.getActions()); left.removeAll(E_j.getActions());
            Set<Action> right = new HashSet<>(E_j.getActions()); right.removeAll(E_i.getActions());
            return aBiyectiveFunctionForActionsExist(haveSameEffectInOtherComponents,E_i,E_j,i,j,left,right);
        }

        private boolean aBiyectiveFunctionForActionsExist(Set<Pair<Action,Action>> haveSameEffectInOtherComponents, MarkedWithIllegalLTSImpl<State, Action> E_i, MarkedWithIllegalLTSImpl<State, Action> E_j, int i, int j, Set<Action> left,Set<Action> right){
            if(left.isEmpty()) {
                Map<State,State> f_s_inverse = new HashMap<>();
                if(areEquivalent(E_i,E_i.getInitialState(),E_j,E_j.getInitialState(),new HashMap<>(),f_s_inverse, j)){
                    renameStates(E_j,f_s_inverse);
                    return true;
                }
                return false;
            }
            Action a1 = left.iterator().next();
            left.remove(a1);
            List<Action> possible = new ArrayList<>();
            for(Action a2 : right){
                if(controllables.contains(a1) != controllables.contains(a2)) continue;
                if(!haveSameEffectInOtherComponents.contains(Pair.create(a1,a2))) continue;
                possible.add(a2);
            }
            for(Action a2 : possible) {
                right.remove(a2);
                f_a.get(j).putIfAbsent(a1,a2);
                if(aBiyectiveFunctionForActionsExist(haveSameEffectInOtherComponents,E_i,E_j,i,j,left,right)) return true;
                f_a.get(j).remove(a1);
                right.add(a2);
            }
            left.add(a1);
            return false;
        }

        private void renameStates(MarkedWithIllegalLTSImpl<State, Action> E, Map<State,State> f_s){

        }

        private boolean areEquivalent(MarkedWithIllegalLTSImpl<State, Action> E_i, State ei, MarkedWithIllegalLTSImpl<State, Action> E_j, State ej, Map<State,State> f_s, Map<State,State> f_s_inverse, int j){
            if(f_s.containsKey(ei) && f_s.get(ei) == ej) return true;
            if(f_s.containsKey(ei) || f_s_inverse.containsKey(ej)) return false;
            if(E_i.isIllegal(ei) != E_j.isIllegal(ej)) return false;
            if(E_i.isMarked(ei) != E_j.isMarked(ej)) return false;
            f_s.putIfAbsent(ei,ej);
            f_s_inverse.putIfAbsent(ej,ei);
            BinaryRelation<Action,State> trans_ei = E_i.getTransitions(ei);
            BinaryRelation<Action,State> trans_ej = E_j.getTransitions(ej);
            for(Pair<Action,State> step : trans_ei){
                Action l = step.getFirst(); State ep = step.getSecond();
                Action fl = f_a.get(j).get(l); if(fl == null) fl = l;
                if(trans_ej.getImage(fl).isEmpty()) return false;
                if(!areEquivalent(E_i,ep,E_j,trans_ej.getImage(fl).iterator().next(),f_s,f_s_inverse,j)) return false;
            }
            return true;
        }

        private Set<Pair<Action,Action>> computePairsOfActionsThathaveSameEffectInOtherComponents(int i, int j){
            Set<Pair<Action,Action>> sameEffect = new HashSet<Pair<Action,Action>>();
            for(Action a1 : alphabet) for(Action a2 : alphabet) sameEffect.add(Pair.create(a1,a2));
            for(int k = 0; k < ltss.size(); k++){
                if(k == i || k == j) continue;
                removePairWithDifferentEffect(sameEffect,ltss.get(k));
            }
            return sameEffect;
        }

        private void removePairWithDifferentEffect(Set<Pair<Action,Action>> sameEffect, MarkedWithIllegalLTSImpl<State, Action> lts){
            for(Action a1 : alphabet) for(Action a2 : alphabet) {
                if(!sameEffect.contains(Pair.create(a1,a2))) continue;
                for(State s : lts.getStates()){
                    BinaryRelation<Action, State> trans = lts.getTransitions(s);
                    if(!trans.getImage(a1).equals(trans.getImage(a2))){
                        sameEffect.remove(Pair.create(a1,a2));
                        sameEffect.remove(Pair.create(a2,a1));
                        break;
                    }
                }
            }
        }

        private boolean satisfyEasyToCheckNecessaryConditionsForIsomorphism(int i, int j){
            MarkedWithIllegalLTSImpl<State, Action> E_i = ltss.get(i), E_j= ltss.get(j);

            if(E_i.getStates().size() != E_j.getStates().size()) return false;
            if(E_i.getIllegalStates().size() != E_j.getIllegalStates().size()) return false;
            if(E_i.getMarkedStates().size() != E_j.getMarkedStates().size()) return false;
            if(E_i.getTransitionsNumber() != E_j.getTransitionsNumber()) return false;
            //tmb chequear que los grados de los estados sean iguales?
            if(E_i.getActions().size() != E_j.getActions().size()) return false;
            Set<Action> leftControllable = new HashSet<>(E_i.getActions());
            leftControllable.removeAll(E_j.getActions());
            leftControllable.retainAll(controllables);
            Set<Action> rightControllable = new HashSet<>(E_j.getActions());
            rightControllable.removeAll(E_i.getActions());
            rightControllable.retainAll(controllables);
            if(leftControllable.size() != rightControllable.size()) return false;

            return true;
        }

    }

    public LTS<Long,Action> synthesize(
            List<MarkedWithIllegalLTSImpl<State, Action>> inputLTSs,
            Set<Action> inputControllable){
        ltss = inputLTSs;
        controllables = inputControllable;
        alphabet = new HashSet<>();
        for(MarkedWithIllegalLTSImpl<State, Action> lts : ltss) alphabet.addAll(lts.getActions());

        //computar isomorfismos
        new isomorphismComputator().computeIsomorphism();

        //armar MarkedWithIllegalLTSImpl planta compacta

        //resolver en la compacta

        //expandir la compacta para obtener el director posta (usando isomorfismos encontrados al principio)

        return director;
    }


    public Statistics getStatistics() {
        return statistics;
    }
}
