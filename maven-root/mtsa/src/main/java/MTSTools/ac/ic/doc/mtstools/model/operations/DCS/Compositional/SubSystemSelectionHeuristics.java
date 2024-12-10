package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.CompactState;

import java.util.*;
import static org.junit.Assert.*;

public class SubSystemSelectionHeuristics {

    /** returns < machinesToCompose, <alphabetOfMachines, localAlphabetOfMachines> > */
    public static Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>>
        selectSubSystemSimple(Vector<CompactState> machines, int i, int k) {

        Vector<CompactState> machinesToCompose = new Vector<>();
        Set<String> sharedAlphabet = new HashSet<>();
        Set<String> localAlphabet = new HashSet<>();

        /* if(k>5){
            machinesToCompose.addAll(machines);
            for(CompactState machine : machines){
                sharedAlphabet.addAll(machine.getAlphabetV());
                localAlphabet.addAll(machine.getAlphabetV());
            }
            Vector<String> sharedAlphabetV = new Vector<>(sharedAlphabet);
            Vector<String> localAlphabetV = new Vector<>(localAlphabet);

            return new Pair<>(machinesToCompose, new Pair<>(sharedAlphabetV, localAlphabetV));
        } */


        /** last machines to compose **/
        if(machines.size()<=i){
            machinesToCompose.addAll(machines);
            for(CompactState machine : machines){
                sharedAlphabet.addAll(machine.getAlphabetV());
                localAlphabet.addAll(machine.getAlphabetV());
            }
        }else{
            int countMachines = 0;
            for(CompactState machine : machines){
                //Set<String> machineAlphabetActive = getLabelsOfActiveTransitions(AutomataToMTSConverter.getInstance().convert(machine));
                Vector<String> machineAlphabetActive = machine.getAlphabetV();

                if(countMachines < i){
                    machinesToCompose.add(machine);
                    sharedAlphabet.addAll(machineAlphabetActive);
                    localAlphabet.addAll(machineAlphabetActive);
                    countMachines++;
                }else{
                    localAlphabet.removeAll(machineAlphabetActive);
                }
            }
        }

        Vector<String> sharedAlphabetV = new Vector<>(sharedAlphabet);
        Vector<String> localAlphabetV = new Vector<>(localAlphabet);

        return new Pair<>(machinesToCompose, new Pair<>(sharedAlphabetV, localAlphabetV));
    }

    /** returns < machinesToCompose, <alphabetOfMachines, localAlphabetOfMachines> > */
    static Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> selectSubSystemWithHeuristic(Vector<CompactState> machines,
                                                                                            String heuristic){

        Set<Set<CompactState>> candidates = selectCandidates(machines, "mustL");
        /** minS. Choose the candidate for which the product of the number of states in the automata is smallest **/
        Set<CompactState> minCandidate=null;
        if(heuristic=="minS"){

            long minStatesOfCandidate = -1;

            for(Set<CompactState> candidate : candidates){

                if(minStatesOfCandidate==-1){
                    // first check
                    minCandidate = candidate;
                    minStatesOfCandidate=1;
                    minStatesOfCandidate = getStatesOfCompositionCandidate(candidate);
                }else{
                    long possibleMin = getStatesOfCompositionCandidate(candidate);
                    if(possibleMin<minStatesOfCandidate && possibleMin>0){
                        minStatesOfCandidate = possibleMin;
                        minCandidate = candidate;
                    }
                }
            }
        }else if(heuristic=="maxL"){
            long minStatesOfCandidate = -1;

            for(Set<CompactState> candidate : candidates){

                if(minStatesOfCandidate==-1){
                    // first check
                    minCandidate = candidate;
                    minStatesOfCandidate=1;
                    minStatesOfCandidate = getLocalEventsNumberOfCompositionCandidate(candidate, machines);
                }else{
                    long possibleMin = getLocalEventsNumberOfCompositionCandidate(candidate, machines);
                    if(minStatesOfCandidate<possibleMin && possibleMin>0){
                        minStatesOfCandidate = possibleMin;
                        minCandidate = candidate;
                    }
                }
            }
        }
        assertTrue("Candidates should be a machines selection", machines.containsAll(minCandidate));

        // now i have to extract localLabels from minStatesOfCandidate
        Set<String> sharedAlphabet = new HashSet<>();
        Set<String> localAlphabet = new HashSet<>();

        for(CompactState machine : minCandidate){
            //sharedAlphabet.addAll(getLabelsOfActiveTransitions(AutomataToMTSConverter.getInstance().convert(machine)));
            //localAlphabet.addAll(getLabelsOfActiveTransitions(AutomataToMTSConverter.getInstance().convert(machine)));
            sharedAlphabet.addAll(machine.getAlphabetV());
            localAlphabet.addAll(machine.getAlphabetV());
        }

        for(CompactState machine : machines){
            if(!minCandidate.contains(machine)){
                localAlphabet.removeAll(machine.getAlphabetV());
            }
        }

        Vector<String> sharedAlphabetV = new Vector<>(sharedAlphabet);
        Vector<String> localAlphabetV = new Vector<>(localAlphabet);

        return new Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>>(new Vector<>(minCandidate), new Pair(sharedAlphabetV, localAlphabetV));

    }

    private static long getLocalEventsNumberOfCompositionCandidate(Set<CompactState> candidates,
                                                                   Vector<CompactState> machines) {
        // now i have to extract localLabels from minStatesOfCandidate
        Set<String> totalAlphabet = new HashSet<>();
        Set<String> sharedAlphabet = new HashSet<>();
        Set<String> localAlphabet = new HashSet<>();


        for(CompactState machine : candidates){
            Vector<String> machineAlphabet = machine.getAlphabetV();
            //Set<String> machineAlphabet = getLabelsOfActiveTransitions(AutomataToMTSConverter.getInstance().convert(machine));
            sharedAlphabet.addAll(machineAlphabet);
            localAlphabet.addAll(machineAlphabet);
        }

        for(CompactState machine : machines){
            if(!candidates.contains(machine)){
                Vector<String> machineAlphabet = machine.getAlphabetV();
                //Set<String> machineAlphabet = getLabelsOfActiveTransitions(AutomataToMTSConverter.getInstance().convert(machine));
                localAlphabet.removeAll(machineAlphabet);
            }
        }
        return localAlphabet.size();
    }

    private static int getStatesOfCompositionCandidate(Set<CompactState> candidate) {
        int minStatesOfCandidate = 1;
        for(CompactState automata : candidate){
            minStatesOfCandidate = minStatesOfCandidate * automata.maxStates;
        }
        return minStatesOfCandidate;
    }

    private static Set<CompactState> getAutomatasWithMostStates(Vector<CompactState> machines){

        Set<CompactState> result = new HashSet<CompactState>();
        int maxStates = -1;
        for(CompactState machine : machines){
            if(machine.maxStates>maxStates){
                result.clear();
                result.add(machine);
                maxStates = machine.maxStates;
            }else if(machine.maxStates==maxStates){
                result.add(machine);
            }
        }
        return result;
    }

    /** returns < machinesToCompose, <alphabetOfMachines, localAlphabetOfMachines> > */
    /**
     *
     * minT. Candidates are all automata pairs containing the automaton with the fewest transitions.
     * maxS. Candidates are all automata pairs containing the automaton with the most states.
     * mustL. For each event there is a candidate, which is the set of automata using that particular event.
     *
     * **/

    public static Set<Set<CompactState>> selectCandidates(Vector<CompactState> machines, String heuristic) {

        Set<Set<CompactState>> candidates = new HashSet<Set<CompactState>>();

        if(heuristic=="mustL"){
            HashMap<String, Set<CompactState>> automatasWithLabel = new HashMap<>();
            for(CompactState machine : machines){
                for(String label : machine.getAlphabetV()){
                    if(!label.equals("tau") && !label.equals("tau?"))
                        automatasWithLabel.computeIfAbsent(label, k -> new HashSet<>()).add(machine);
                }
            }
            automatasWithLabel.entrySet().removeIf(value -> value.getValue().size() < 2);
            candidates.addAll(automatasWithLabel.values());
        }
        else if(heuristic=="maxS"){

            for(CompactState fstCandidate : getAutomatasWithMostStates(machines)){
                for(CompactState sndCandidate : machines){
                    if(!fstCandidate.equals(sndCandidate)) {
                        Set<CompactState> actualPair = new HashSet<>();
                        actualPair.add(fstCandidate);
                        actualPair.add(sndCandidate);
                        candidates.add(actualPair);
                    }
                }
            }

        }
        else if(heuristic=="minT"){
            // * minT. Candidates are all automata pairs containing the automaton with the fewest transitions.
            for(CompactState fstCandidate : getAutomatasWithLessStates(machines)){
                for(CompactState sndCandidate : machines){
                    if(!fstCandidate.equals(sndCandidate)) {
                        Set<CompactState> actualPair = new HashSet<>();
                        actualPair.add(fstCandidate);
                        actualPair.add(sndCandidate);
                        candidates.add(actualPair);
                    }
                }
            }

        }

        return candidates;


    }

    private static Set<CompactState> getAutomatasWithLessStates(Vector<CompactState> machines) {
        Set<CompactState> result = new HashSet<CompactState>();
        int maxStates = -1;
        for(CompactState machine : machines){
            if(machine.maxStates<maxStates || maxStates==-1){
                result.clear();
                result.add(machine);
                maxStates = machine.maxStates;
            }else if(machine.maxStates==maxStates){
                result.add(machine);
            }
        }
        return result;
    }

    private static Set<String> getLabelsOfActiveTransitions(MTS<Long, String> env) {

        Set<String> labels = new HashSet<String>();
        Set<Long> toConvertStates = env.getStates();

        for(Long state : toConvertStates){
            BinaryRelation<String, Long> transitions = env.getTransitions(state, MTS.TransitionType.REQUIRED);
            for(Pair<String, Long> transition : transitions){
                labels.add(transition.getFirst());
            }
        }

        return labels;
    }
}


