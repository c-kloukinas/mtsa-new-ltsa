package MTSSynthesis.controller.gr.time.utils;

import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import org.apache.commons.collections.map.HashedMap;

import java.util.*;

/**
 * Created by ezecastellano on 11/05/16.
 */
public class PruningUtils<S,A> {
    public LTS<S,A> pruneRealEnvironment(final LTS<Pair<S, S>, A> controller1, final LTS<Pair<S, S>, A> controller2, final LTS<S, A> realEnvironment) {
        List<LTS<Pair<S, S>, A>> controllers = new ArrayList<>(2);
        controllers.add(controller1);
        controllers.add(controller2 );
        return pruneRealEnvironment(controllers,realEnvironment);
    }


    public LTS<S,A> pruneRealEnvironment(final LTS<Pair<S, S>, A> controller, final LTS<S, A> realEnvironment) {
        List<LTS<Pair<S, S>, A>> controllers = new ArrayList<>(1);
        controllers.add(controller);
        return pruneRealEnvironment(controllers,realEnvironment);
    }


    private LTS<S,A> pruneRealEnvironment(final List<LTS<Pair<S, S>, A>> controllers, final LTS<S, A> realEnvironment){
        LTS<S,A> lts = new LTSImpl<S, A>(realEnvironment.getInitialState());
        lts.addStates(realEnvironment.getStates());
        lts.addActions(realEnvironment.getActions());

        List<Map<S, Set<Pair<S,S>>>> relationFunctions = new ArrayList<>( controllers.size());
        for(int i = 0; i < controllers.size(); i++){
            LTS<Pair<S, S>, A> controller = controllers.get(i);
            relationFunctions.add(i, getRelationFunction(controller));
        }

        Set<S> relevantStates = new HashSet<S>();

        for (S state : realEnvironment.getStates()) {
            Set<A> enabled = enabledFrom(controllers,relationFunctions, state);
            for(Pair<A,S> t : realEnvironment.getTransitions(state)){
                if(enabled.contains(t.getFirst())){
                    lts.addTransition(state, t.getFirst(), t.getSecond());
                }
            }
            if(allContainIt(relationFunctions,state)){
                relevantStates.add(state);
            }
        }

        lts.removeUnreachableStates();

        ChannelManager.getInstance().outln(MessageType.LOG, "Irrelevant states: " +  (lts.getStates().size() - relevantStates.size()));
        return lts;
    }

    private Set<A> enabledFrom(List<LTS<Pair<S, S>, A>> controllers, List<Map<S, Set<Pair<S, S>>>> relationFunctions, S state) {
        Set<A> enabled = new HashSet<>();
        for(int i = 0; i < controllers.size(); i++){
            enabledFrom(controllers.get(i), relationFunctions.get(i), state, enabled);
        }
        return enabled;
    }

    private boolean allContainIt(List<Map<S, Set<Pair<S, S>>>> relationFunctions, S state){
        for(Map<S, Set<Pair<S, S>>> relationFunction: relationFunctions){
            if(!relationFunction.containsKey(state)){
                return false;
            }
        }
        return true;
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
