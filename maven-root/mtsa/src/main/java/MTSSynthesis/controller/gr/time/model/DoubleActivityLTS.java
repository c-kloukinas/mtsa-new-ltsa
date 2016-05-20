package MTSSynthesis.controller.gr.time.model;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.*;

/**
 * Created by ezecastellano on 13/05/16.
 */
public class DoubleActivityLTS<State,Action> extends ActivityLTSImpl<State,Action>{
    Map<State, BinaryRelation<Action, State>> inverseTransitions =  new HashMap<State, BinaryRelation<Action,State>>();

    public DoubleActivityLTS(State initial, ActivityDefinitions<Action> activityDefinitions){
        super(activityDefinitions);
        inverseTransitions = new HashMap<State, BinaryRelation<Action,State>>();
        this.setInitialState(initial);
        this.addState(initial);
    }

    @Override
    public boolean addState(State state) {
        if (super.addState(state)) {
            this.getInternalTransitions().put(state,this.newRelation());
            this.inverseTransitions.put(state,this.newRelation());
            return true;
        }
        return false;
    }

    public DoubleActivityLTS(LTS<State,Action> lts, ActivityDefinitions<Action> activityDefinitions){
        this(lts.getInitialState(), activityDefinitions);
        Map<State, BinaryRelation<Action, State>> transitions = lts.getTransitions();
        for(State state: transitions.keySet()){
            this.addState(state);
        }
        for(State state: transitions.keySet()){
            for (Pair<Action, State> transition : transitions.get(state)) {
                Action action = transition.getFirst();
                if(!this.getActions().contains(action)){
                    this.addAction(action);
                }
                this.addTransition(state,transition.getFirst(),transition.getSecond());
            }
        }
    }

    @Override
    public boolean addTransition(State from, Action label, State to) {
        this.validateNewTransition(from,label,to);
        return this.getTransitions(from).addPair(label, to) && this.inverseTransitions.get(to).addPair(label,from);
    }

    @Override
    public boolean removeTransition(State from, Action label, State to) {
        return super.removeTransition(from,label,to) && this.inverseTransitions.get(to).removePair(label, from);
    }

    public Set<State> getPredecessors(State state){
        Set<State> predecessors = new HashSet<State>();
        for (Pair<Action,State> transition: inverseTransitions.get(state)) {
            predecessors.add(transition.getSecond());
        }
        return predecessors;
    }

    public Collection<State> getReachableStatesBy(State state) {
        return super.getReachableStatesBy(state);
    }

    public boolean isReachable(State source, State sink){
        return this.getReachableStatesBy(source).contains(sink);
    }

    public boolean isReachable(DoubleActivityLTS<State,Action> lts, State source, Set<State> sinks){
        for (State sink: sinks) {
            if(isReachable(source, sink)){
                return true;
            }
        }
        return false;
    }



}
