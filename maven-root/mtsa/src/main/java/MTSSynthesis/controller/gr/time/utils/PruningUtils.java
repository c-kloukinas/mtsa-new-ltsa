package MTSSynthesis.controller.gr.time.utils;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import org.apache.commons.collections.map.HashedMap;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Created by ezecastellano on 11/05/16.
 */
public class PruningUtils<S,A> {
    public LTS<S,A> pruneRealEnvironment(LTS<Pair<S, S>, A> result1, LTS<Pair<S, S>, A> result2, LTS<S, A> realEnvironment) {
        LTS<S,A> lts = new LTSImpl<S, A>(realEnvironment.getInitialState());
        lts.addStates(realEnvironment.getStates());
        lts.addActions(realEnvironment.getActions());

        Map<S, Set<Pair<S,S>>> relationFunctionResult1 = getRelationFunction(result1);
        Map<S, Set<Pair<S,S>>> relationFunctionResult2 = getRelationFunction(result2);

        for (S state : realEnvironment.getStates()) {
            Set<A> enabled = new HashSet<A>();
            enabledFrom(result1,relationFunctionResult1, state, enabled);
            enabledFrom(result2, relationFunctionResult2, state, enabled);
            for(Pair<A,S> t : realEnvironment.getTransitions(state)){
                if(enabled.contains(t.getFirst())){
                    lts.addTransition(state, t.getFirst(), t.getSecond());
                }
            }
        }
        lts.removeUnreachableStates();
        return lts;
    }


    private Map<S, Set<Pair<S,S>>> getRelationFunction(LTS<Pair<S, S>, A> composition){
        Map<S, Set<Pair<S,S>>> function = new HashMap<>();
        for(Pair<S,S> composedState: composition.getStates()){
            if(function.containsKey(composedState.getFirst())){
                function.get(composedState.getFirst()).add(composedState);
            }else{
                Set<Pair<S,S>> copies  = new HashSet<>();
                copies.add(composedState);
                function.put(composedState.getFirst(), copies);
            }
        }
        return function;
    }


    private void enabledFrom(LTS<Pair<S, S>, A> composition, Map<S, Set<Pair<S,S>>> relationFunction,  S state, Set<A> enabled) {
        if(relationFunction.containsKey(state)){
            for (Pair<S,S> p : relationFunction.get(state)) {
                for(Pair<A,Pair<S,S>> t :composition.getTransitions(p)) {
                    enabled.add(t.getFirst());
                }
            }
        }
    }

}
