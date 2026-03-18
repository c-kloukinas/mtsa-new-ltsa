package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.partialOrderReduction.generalization;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MarkedWithIllegalLTS;

import javax.annotation.Nonnull;
import java.util.*;

//En esta clase voy a ir guardando todos los estados que vaya calculando, así me ahorro un montón de tiempo
//Cada vez que hago un swap estoy pasando por un estado del cual eventualmente voy a saber el representante y no lo estoy aprovechando
public class CompositionalStateCache<State extends Comparable<State>, Action> {

    private final List<IsomorphicGroup<State, Action>> isomorphismGroups;
    private final List<MarkedWithIllegalLTS<State, Action>> ltss;
    private final HashMap<ArrayList<State>, CompositionalStateInfo<State, Action>> stateCache;
    private final HashSet<Action> alphabet = new HashSet<>();


    public CompositionalStateCache(ArrayList<MarkedWithIllegalLTS<State, Action>> ltss, Set<Action> controllableActions){
        this.isomorphismGroups = IsomorphismCalculator.computeIsomorphisms(ltss, controllableActions);
        this.ltss = ltss;
        for(var lts : ltss){
            alphabet.addAll(lts.getActions());
        }
        stateCache = new HashMap<>();
    }

    public ArrayList<Pair<Action, ArrayList<State>>> getTransitions(ArrayList<State> componentStates){

        var compositionalStateInfo = stateCache.get(componentStates);
        if(compositionalStateInfo != null){
            return getTransitionsOfCachedState(componentStates, compositionalStateInfo);
        }


        ArrayList<Pair<Action, ArrayList<State>>> transitions = new ArrayList<>();
        ArrayList<Action> availableActions = new ArrayList<>();
        for(var l : alphabet){
            boolean isEnabled = true;
            ArrayList<State> destination =  new ArrayList<>(ltss.size());
            for(int i = 0 ; i < ltss.size() && isEnabled; i++){
                var ep = actionDestination(ltss.get(i), componentStates.get(i), l);
                if (ep.isPresent())
                    destination.add(ep.get());
                else
                    isEnabled = false;
            }
            if (isEnabled){
                transitions.add(new Pair<>(l, destination));
                availableActions.add(l);
            }
        }

        stateCache.put(componentStates, new CompositionalStateInfo<>(availableActions));
        return transitions;
    }

    public boolean isIllegal(List<State> componentStates){
        boolean isIllegal = false;
        for(int i = 0; i < ltss.size() && !isIllegal; i++)
            isIllegal = ltss.get(i).isIllegal(componentStates.get(i));

        return isIllegal;
    }

    public boolean isMarked(List<State> componentStates){
        boolean isMarked = true;
        for(int i = 0; i < ltss.size() && isMarked; i++)
            isMarked = ltss.get(i).isMarked(componentStates.get(i));

        return isMarked;
    }

    private CompositionalStateInfo<State, Action> getOrInitializeStateInfo(ArrayList<State> componentStates){

        return stateCache.computeIfAbsent(componentStates, states -> {
            var availableActions = new ArrayList<Action>();
            for(var l : alphabet){
                boolean isEnabled = true;
                for(int i = 0; i < ltss.size() && isEnabled; i++){
                    if(!actionDestination(ltss.get(i), states.get(i), l).isPresent())
                        isEnabled = false;
                }
                if(isEnabled)
                    availableActions.add(l);
            }
            return new CompositionalStateInfo<>(availableActions);
        } );
    }

    @Nonnull
    private ArrayList<Pair<Action, ArrayList<State>>> getTransitionsOfCachedState(ArrayList<State> componentStates, CompositionalStateInfo<State, Action> compositionalStateInfo) {
        var availableActions = compositionalStateInfo.availableActions;
        var transitions = new ArrayList<Pair<Action, ArrayList<State>>>(availableActions.size());

        for (int i = 0; i < availableActions.size(); i++){
            var l = availableActions.get(i);
            var destination = new ArrayList<State>(componentStates.size());
            for(int j = 0; j < ltss.size(); j++){
                var ep = actionDestination(ltss.get(j), componentStates.get(j), l);
                //Siempre debería estar presente
                //if(!ep.isPresent())
                //    return new ArrayList<>();
                destination.add(j, ep.get());
            }
            transitions.add(i, new Pair<>(l, destination));
        }
        return transitions;
    }

    public ArrayList<State> getRepresentative(ArrayList<State> componentState){
        var stateInfo = setOrGetRepresentativeAndEquivalentActions(componentState);
        return stateInfo.representative;
    }

    public Action getEquivalentActionInRepresentative(ArrayList<State> componentState, Action l){
        var stateInfo = setOrGetRepresentativeAndEquivalentActions(componentState);
        return stateInfo.equivalentActionsInRepresentative.get(l);
    }

    private CompositionalStateInfo<State, Action> setOrGetRepresentativeAndEquivalentActions(ArrayList<State> componentState){
        var stateInfo = getOrInitializeStateInfo(componentState);
        return infoOfNextStepTowardsRepresentative(componentState, stateInfo,0, 0, 1);
    }

    private CompositionalStateInfo<State, Action> infoOfNextStepTowardsRepresentative(ArrayList<State> componentStates, CompositionalStateInfo<State, Action> stateInfo, int g, int i, int j) {

        if(stateInfo.representative != null)
            return stateInfo;

        if(g < isomorphismGroups.size()){
            var group = isomorphismGroups.get(g);
            if(i < group.getMembers().size()){
                if(j < group.getMembers().size()){

                    var E_i = group.getMembers().get(i);
                    var E_j = group.getMembers().get(j);

                    //Si el estado de E_i es menor que el de E_j entonces los swapeo
                    if(componentStates.get(E_i).compareTo(componentStates.get(E_j)) >= 0){
                        var nextStepTowardsRepresentative = group.swap(componentStates, E_i, E_j);

                        //Esto pasa usualmente con el estado inicial;
                        if (nextStepTowardsRepresentative.equals(componentStates))
                            return infoOfNextStepTowardsRepresentative(componentStates, stateInfo, g, i, j+1);

                        var nextStepTowardsRepresentativeInfo = stateCache.computeIfAbsent(nextStepTowardsRepresentative, state -> {
                            ArrayList<Action> nextStepTowardsRepresentativeAvailableActions = new ArrayList<>(stateInfo.availableActions.size());
                            for(Action l : stateInfo.availableActions)
                                nextStepTowardsRepresentativeAvailableActions.add(group.getEquivalentAction(E_i, E_j, l));

                            return new CompositionalStateInfo<>(nextStepTowardsRepresentativeAvailableActions);
                        });

                        //Si son iguales me quedo con el de mayor orden lexicográfico como el siguiente en el camino
                        if(componentStates.get(E_i).compareTo(componentStates.get(E_j) ) == 0){
                            for(int k = 0; k < componentStates.size(); k++){
                                var e_currentStep = componentStates.get(k);
                                var e_nextStep = nextStepTowardsRepresentative.get(k);
                                //Si el currentStep viene primero lexicográficamente entonces como que me salteo el paso (hay que elegir uno y siempre el mismo)
                                int comparison = e_currentStep.compareTo(e_nextStep);
                                if( comparison < 0)
                                    return infoOfNextStepTowardsRepresentative(componentStates, stateInfo, g, i, j+1);
                            }
                        }

                        nextStepTowardsRepresentativeInfo = infoOfNextStepTowardsRepresentative(nextStepTowardsRepresentative, nextStepTowardsRepresentativeInfo, g, i, j+1);

                        stateInfo.representative = nextStepTowardsRepresentativeInfo.representative;
                        for(Action l : stateInfo.availableActions) {
                            stateInfo.equivalentActionsInRepresentative.put(l, nextStepTowardsRepresentativeInfo.equivalentActionsInRepresentative.get(group.getEquivalentAction(E_i, E_j, l)));
                        }

                        return stateInfo;
                    }
                    //avanzo el j
                    return infoOfNextStepTowardsRepresentative(componentStates, stateInfo, g, i, j+1);
                }
                //avanzo el i
                return infoOfNextStepTowardsRepresentative(componentStates, stateInfo, g, i+1, i + 2);
            }
            //avanzo el g

            return infoOfNextStepTowardsRepresentative(componentStates, stateInfo, g+1, 0, 1);
        }

        //Si llegué hasta acá es porque yo soy el representante
        for(Action l : stateInfo.availableActions)
            stateInfo.equivalentActionsInRepresentative.put(l, l);

        stateInfo.representative = componentStates;
        return stateInfo;
    }

    private Optional<State> actionDestination(MarkedWithIllegalLTS<State, Action> lts, State e, Action l){

        if(!lts.getActions().contains(l))
            return Optional.of(e);

        var image = lts.getTransitions(e).getImage(l);
        if (image.isEmpty())
            return Optional.empty();

        return Optional.of(image.iterator().next());
    }

    public Set<Action> getAlphabet(){
        return alphabet;
    }

    private static class CompositionalStateInfo<State, Action>{

        private final HashMap<Action, Action> equivalentActionsInRepresentative = new HashMap<>();
        private ArrayList<State> representative;
        private final ArrayList<Action> availableActions;


        private CompositionalStateInfo(ArrayList<Action> availableActions){
            this.availableActions = availableActions;
        }
    }

}
