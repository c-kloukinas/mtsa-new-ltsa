package MTSSynthesis.controller.gr.time.utils;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.game.util.GRGameBuilder;
import MTSSynthesis.controller.gr.time.model.Activity;
import MTSSynthesis.controller.gr.time.model.ActivityDefinitions;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.operations.ParallelComposer;

import java.util.HashSet;
import java.util.Set;

/**
 * Created by ezecastellano on 24/05/16.
 */
public class LatencyUtils<S,A> {

    public LTS<Pair<S, S>, A> transformToReachability1(LTS<S, A> realEnvironment, LTS<S, A> perfectSolution, Set<S> perfectFinalStates) {
        this.transform(perfectSolution,perfectFinalStates);
        ParallelComposer<S, A, S> perfectComposer = new ParallelComposer<S, A, S>(realEnvironment, perfectSolution);
        LTS<Pair<S,S>,A> perfectComposition = perfectComposer.compose();
        return perfectComposition;
    }

    public Set<Pair<S, S>> compositionFinalStates(Set<S> originalFinalStates, Set<Pair<S, S>> compositionStates) {
        Set<Pair<S,S>> heuristicComposedFinalStates = new HashSet<Pair<S,S>>();
        for (S s : originalFinalStates) {
            for (Pair<S,S> p : compositionStates) {
                if(p.getSecond().equals(s)){
                    heuristicComposedFinalStates.add(p);
                }
            }
        }
        return heuristicComposedFinalStates;
    }

    public Set<S> getFinalStates(GRControllerGoal<A> goal, LTS<S, A> heuristicSolution) {
        GRGame<S> heuristicGRGame = new GRGameBuilder<S,A>().buildGRGameFrom(new MTSAdapter<S,A>(heuristicSolution), goal);
        Set<S> heuristicFinalStates = heuristicGRGame.getGoal().getGuarantee(heuristicGRGame.getGoal().getGuaranteesQuantity()).getStateSet();
        return heuristicFinalStates;
    }

    public static <A> ActivityDefinitions<A> getActivityDefinition(Set<Fluent> activityFluents) {
        Set<Activity<A>> activities = new HashSet<Activity<A>>();
        for (Fluent fluent : activityFluents) {
            Set<A> initiatingActions = new HashSet<A>();
            for (Symbol a : fluent.getInitiatingActions()) {
                initiatingActions.add((A) a.toString());
            }
            Set<A> terminatingActions = new HashSet<A>();
            for (Symbol a : fluent.getTerminatingActions()) {
                terminatingActions.add((A) a.toString());
            }
            activities.add(new Activity<A>(fluent.getName(),initiatingActions,terminatingActions));
        }
        return new ActivityDefinitions<A>(activities);
    }

    public void transform(LTS<S,A> lts, Set<S> finalStates){
        for (S s : finalStates) {
            if(lts.getStates().contains(s)){
                for(Pair<A,S> transition: lts.getTransitions(s)){
                    lts.removeTransition(s, transition.getFirst(), transition.getSecond());
                }
            }
        }
        lts.removeUnreachableStates();
    }


    public static Double toSeconds(Long nanoseconds){
        return (nanoseconds / 1000000000.0);
    }
}
