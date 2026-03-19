package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.partialOrderReduction.generalization;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MarkedWithIllegalLTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedWithIllegalLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Statistics;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.monolithicDirector.DirectedControllerSynthesisMonolithicDirector;

import java.util.*;
import java.util.stream.Collectors;

public class PORControllerSynthesizer<State extends Comparable<State>, Action> {

    private final ArrayList<MarkedWithIllegalLTS<State, Action>> ltss;
    private final CompositionalStateCache<State, Action> stateCache;
    private final Statistics statistics;
    private final HashMap<ArrayList<State>, Long> compositionalState2compactPlantStateId;
    private final Set<Action> controllableActions;

    public PORControllerSynthesizer(List<MarkedWithIllegalLTS<State, Action>> ltss, Set<Action> controllableActions, Statistics statistics) {
        this.ltss = new ArrayList<>(ltss);
        this.stateCache = new CompositionalStateCache<>(this.ltss, controllableActions);
        this.statistics = statistics;
        this.compositionalState2compactPlantStateId = new HashMap<>();
        this.controllableActions = controllableActions;
    }

    //Voy a representar un estado de la composición como una tira de State
    public MarkedWithIllegalLTSImpl<Long, Action> createCompactPlant(){

        ArrayList<State> initialState = new ArrayList<>(ltss.size());
        for(var lts : ltss)
            initialState.add(lts.getInitialState());

        ArrayDeque<ArrayList<State>> toProcess = new ArrayDeque<>();
        toProcess.add(initialState);

        MarkedWithIllegalLTSImpl<Long, Action> compactPlant = new  MarkedWithIllegalLTSImpl<>(0L);
        if (stateCache.isIllegal(initialState))
            compactPlant.makeIllegal(0L);
        if (stateCache.isMarked(initialState))
            compactPlant.mark(0L);

        compactPlant.addActions(ltss.stream().flatMap(lts -> lts.getActions().stream()).collect(Collectors.toSet()));


        compositionalState2compactPlantStateId.put(initialState, 0L);

        Long amountOfStates = 1L;
        statistics.incExpandedStates();

        while (!toProcess.isEmpty()) {
            ArrayList<State> currentState = toProcess.poll();
            var transitions = stateCache.getTransitions(currentState);

            for(var transition : transitions){

                Action l = transition.getFirst();
                ArrayList<State> destination = transition.getSecond();

                var stateRepresentative = stateCache.getRepresentative(destination);

                if (!compositionalState2compactPlantStateId.containsKey(stateRepresentative)) {
                    toProcess.add(stateRepresentative);
                    compositionalState2compactPlantStateId.put(stateRepresentative, amountOfStates);
                    compactPlant.addState(amountOfStates);
                    statistics.incExpandedStates();
                    if (stateCache.isIllegal(stateRepresentative))
                        compactPlant.makeIllegal(amountOfStates);
                    if (stateCache.isMarked(stateRepresentative))
                        compactPlant.mark(amountOfStates);
                    amountOfStates++;
                }
                compactPlant.addTransition(compositionalState2compactPlantStateId.get(currentState), l, compositionalState2compactPlantStateId.get(stateRepresentative));
                statistics.incExpandedTransitions();
            }
        }
        return compactPlant;
    }

    public LTS<Long, Action> synthesizeDirectorNonBlocking(){

        statistics.clear();
        statistics.start();

        var compactPlant = createCompactPlant();

        DirectedControllerSynthesisMonolithicDirector<Long,Action> dcs = new DirectedControllerSynthesisMonolithicDirector<Long,Action>();
        var compactDirector = dcs.synthesize(compactPlant, controllableActions, Set.of());

        statistics.end();

        if (compactDirector == null)
            return null;

        var director = new LTSImpl<Long, Action>(0L);
        director.addActions(stateCache.getAlphabet());

        ArrayList<State> initialState = new ArrayList<>(ltss.size());
        for(var lts : ltss)
            initialState.add(lts.getInitialState());
        Map<ArrayList<State>, Long> directorIds = new HashMap<>();
        directorIds.put(initialState, 0L);
        Long amountOfStates = 1L;

        ArrayDeque<ArrayList<State>> toProcess = new ArrayDeque<>();
        toProcess.add(initialState);

        while(!toProcess.isEmpty()) {
            ArrayList<State> currentState = toProcess.poll();
            ArrayList<State> representative = stateCache.getRepresentative(currentState);

            //Este es el estado del representante en la planta, si pude llegar hasta acá es que está en el director compacto
            Long representativePlantState = compositionalState2compactPlantStateId.get(representative);

            var representativeAvailableActions = compactDirector.getTransitions(representativePlantState).stream().map(Pair::getFirst).collect(Collectors.toSet());

            for(var transition : stateCache.getTransitions(currentState)) {
                Action l =  transition.getFirst();
                Action equivalentToLInRepresentative = stateCache.getEquivalentActionInRepresentative(currentState, l);

                if (representativeAvailableActions.contains(equivalentToLInRepresentative)) {
                    var destination = transition.getSecond();

                    //Si no lo visite
                    if(!directorIds.containsKey(destination)) {
                        directorIds.put(destination, amountOfStates);
                        toProcess.add(destination);
                        director.addState(amountOfStates);
                        amountOfStates++;
                    }

                    director.addTransition(directorIds.get(currentState), l, directorIds.get(destination));
                }
            }

        }

        statistics.setControllerUsedStates(director.getStates().size());
        statistics.setControllerUsedTransitions(director.getTransitionsNumber());

        return compactDirector;
    }
}
