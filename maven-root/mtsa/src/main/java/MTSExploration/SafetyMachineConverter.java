package MTSExploration;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;

import java.util.HashSet;
import java.util.Set;

public class SafetyMachineConverter {


    private static SafetyMachineConverter instance;

    public static SafetyMachineConverter getInstance() {
        if (instance == null) {
            instance = new SafetyMachineConverter();
        }
        return instance;
    }

    public MTSImpl<Long, String> convert(MTS<Long, String> mts, Set<String> alphabet)
    {
        //State -1 shouldn't have outgoing transitions
        if(mts.getStates().contains(-1L ) && !mts.getTransitions(-1L, MTS.TransitionType.POSSIBLE).isEmpty())
            throw new RuntimeException("-1 State had outgoing transitions");

        MTSImpl<Long, String> newMachine = new MTSImpl<>(mts.getInitialState());

        Set<String> missingActions = new HashSet<>(alphabet);
        missingActions.removeAll(mts.getActions());

        newMachine.addActions(mts.getActions());
        newMachine.addActions(missingActions);

        for(Long state: mts.getStates())
        {
            if(state != -1 )
                newMachine.addState(state);
        }

        Long newState = 0L;
        while(mts.getStates().contains(newState))
            newState++;

        if(mts.getStates().contains(-1L))
            newMachine.addState(newState);

        for(Long state: mts.getStates())
        {
            if(state != -1 ){
                for(Pair<String, Long> pair : mts.getTransitions(state, MTS.TransitionType.REQUIRED)) {
                    if(pair.getSecond() == -1)
                        newMachine.addTransition(state, pair.getFirst(), newState, MTS.TransitionType.REQUIRED);
                    else
                        newMachine.addTransition(state, pair.getFirst(), pair.getSecond(), MTS.TransitionType.REQUIRED);
                }
                for(String action : missingActions)
                    newMachine.addTransition(state, action, state, MTS.TransitionType.REQUIRED);
            }
        }

        return newMachine;
    }


    public LTS<Long, String> convert(LTS<Long, String> lts, Set<String> alphabet)
    {
        //State -1 shouldn't have outgoing transitions
        if(lts.getStates().contains(-1L) && !lts.getTransitions(-1L).isEmpty())
            throw new RuntimeException("-1 State had outgoing transitions");

        LTS<Long, String> newMachine = new LTSImpl<>(lts.getInitialState());

        Set<String> missingActions = new HashSet<>(alphabet);
        missingActions.removeAll(lts.getActions());

        newMachine.addActions(lts.getActions());
        newMachine.addActions(missingActions);

        for(Long state: lts.getStates())
        {
            if(state != -1 ) {
                newMachine.addState(state);
            }
        }

        Long newState = 0L;
        while(lts.getStates().contains(newState))
            newState++;

        if(lts.getStates().contains(-1L))
            newMachine.addState(newState);

        for(Long state: lts.getStates())
        {
            if(state != -1 ) {
                for(Pair<String, Long> pair : lts.getTransitions(state)){
                    if(pair.getSecond()==-1)
                        newMachine.addTransition(state, pair.getFirst(), newState);
                    else
                        newMachine.addTransition(state, pair.getFirst(), pair.getSecond());
                }
                for(String action : missingActions) {
                    newMachine.addTransition(state, action, state);
                }
            }
        }

        return newMachine;
    }
}
