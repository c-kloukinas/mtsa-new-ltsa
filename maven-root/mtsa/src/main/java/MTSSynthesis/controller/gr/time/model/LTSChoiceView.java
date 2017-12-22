package MTSSynthesis.controller.gr.time.model;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.MapSetBinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import com.google.common.collect.Sets;
import com.sun.org.apache.xalan.internal.xsltc.runtime.Hashtable;

import java.util.*;

/**
 * Created by ezecastellano on 16/05/16.
 */
public class LTSChoiceView<S,A> implements LTS<S,A>{

    private LTS<S,A> lts;
    private S initial;
    private Choice<A> choice;
    private Set<A> controllable;

    public LTSChoiceView(LTS<S,A> lts, Choice<A> choice, S initial, Set<A> controllable){
        assert(lts.getStates().contains(initial));
        this.lts = lts;
        this.initial = initial;
        this.choice = choice;
        this.controllable = controllable;
    }

    @Override
    public Map<S, BinaryRelation<A, S>> getTransitions() {
        Map<S,BinaryRelation<A,S>> transitions = new HashMap<S, BinaryRelation<A,S>>();
        for (S state: lts.getTransitions().keySet()) {
            transitions.put(state,getTransitions(state));
        }
        return transitions;
    }

    private BinaryRelation<A,S> filter(BinaryRelation<A,S> transitions, Choice<A> choice){
        BinaryRelation<A,S> result = new MapSetBinaryRelation<A,S>();
        Set<A> enabled;
        if(Sets.intersection(choice.getAvailableLabels(),controllable).isEmpty()){
            enabled = choice.getAvailableLabels();
        }else{
            enabled = Sets.intersection(choice.getAvailableLabels(),controllable);
        }
        for(Pair<A,S> transition : transitions){
            if(enabled.contains(transition.getFirst())){
                result.addPair(transition);
            }
        }
        return result;
    }

    @Override
    public BinaryRelation<A, S> getTransitions(S s) {
        if(s.equals(initial)){
            return this.filter(lts.getTransitions(initial),choice);
        }
        return lts.getTransitions(s);
    }

    @Override
    public boolean addTransition(S from, A label, S to) {
        return lts.addTransition(from, label,to);
    }

    @Override
    public boolean removeTransition(S from, A label, S to) {
        return lts.removeTransition(from,label,to);
    }

    @Override
    public Set<S> getStates() {
        return lts.getStates();
    }

    @Override
    public Set<A> getActions() {
        return lts.getActions();
    }

    @Override
    public S getInitialState() {
        return initial;
    }

    @Override
    public boolean addState(S s) {
        return lts.addState(s);
    }

    @Override
    public boolean addStates(Collection<? extends S> ses) {
        return lts.addStates(ses);
    }

    @Override
    public boolean addAction(A a) {
        return lts.addAction(a);
    }

    @Override
    public boolean addActions(Collection<? extends A> as) {
        return lts.addActions(as);
    }

    @Override
    public void removeAction(A a) {
        lts.removeAction(a);
    }

    @Override
    public boolean removeUnreachableStates() {
        S original = lts.getInitialState();
        lts.setInitialState(initial);
        boolean result = lts.removeUnreachableStates();
        lts.setInitialState(original);
        return result;
    }

    @Override
    public void setInitialState(S s) {
        lts.setInitialState(s);
    }

    @Override
    public String toString() {
        Hashtable dict = new Hashtable();
        int i = 0;
        String stateName = "";

        for(S state : getStates()){
            if(state.equals(this.getInitialState())){
                stateName = "M";
            }else{
                stateName = String.format("E_%d",i);
                i++;
            }
            dict.put(state, stateName);
        }

        String result = String.format("%s = (%s)", "M", getStateValues(dict, this.getInitialState()));

        for(S state : getStates()){
            if(!state.equals(this.getInitialState())){
                result += ",\n";
                String stateValues = getStateValues(dict, state);
                result += String.format("%s = (%s)", dict.get(state), stateValues);
            }
        }
        result += ".\n";
        return result;
    }

    private String getStateValues(Hashtable dict, S state) {
        String stateValues;
        boolean firstAction;
        int j;
        stateValues = "";
        firstAction = true;
        j = 0;
        for (Pair<A, S> transition: getTransitions(state)) {
            j++;
            if(firstAction){
                firstAction = false;
            }else{
                stateValues += " | ";
            }
            try{
                stateValues += String.format("%s -> %s", transition.getFirst(), dict.get(transition.getSecond()));
            }catch(Exception e){
                stateValues += String.format("action_%d -> %s", j, dict.get(transition.getSecond()));
            }
        }
        return stateValues;
    }

}
