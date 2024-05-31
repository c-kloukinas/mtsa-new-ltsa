package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import ltsa.lts.CompactState;

import java.util.*;

public class SubSystemSelectionHeuristics {

    /** returns < machinesToCompose, <alphabetOfMachines, localAlphabetOfMachines> > */
    static Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> selectSubSystem(Vector<CompactState> machines,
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
                    long possibleMin = getStatesOfCompositionCandidate(candidate);
                    if(possibleMin<minStatesOfCandidate && possibleMin>0){
                        minStatesOfCandidate = possibleMin;
                        minCandidate = candidate;
                    }
                }
            }
        }

        // now i have to extract localLabels from minStatesOfCandidate
        Set<String> totalAlphabet = new HashSet<>();
        Set<String> sharedAlphabet = new HashSet<>();
        Set<String> localAlphabet = new HashSet<>();

        for(CompactState machine : minCandidate){
            sharedAlphabet.addAll(List.of(machine.getAlphabet()));
            localAlphabet.addAll(List.of(machine.getAlphabet()));
        }

        for(CompactState machine : machines){
            if(!minCandidate.contains(machine)){
                localAlphabet.removeAll(machine.getAlphabetV());
            }
        }
        sharedAlphabet.removeAll(localAlphabet);
        totalAlphabet.addAll(sharedAlphabet);
        totalAlphabet.addAll(localAlphabet);

        Vector<String> totalAlphabetV = new Vector<>(totalAlphabet);
        Vector<String> localAlphabetV = new Vector<>(localAlphabet);

        return new Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>>(new Vector<>(minCandidate), new Pair(totalAlphabetV, localAlphabetV));

    }

    private static long getLocalEventsNumberOfCompositionCandidate(Set<CompactState> candidates, Vector<CompactState> machines) {
        // now i have to extract localLabels from minStatesOfCandidate
        Set<String> totalAlphabet = new HashSet<>();
        Set<String> sharedAlphabet = new HashSet<>();
        Set<String> localAlphabet = new HashSet<>();

        for(CompactState machine : candidates){
            sharedAlphabet.addAll(List.of(machine.getAlphabet()));
            localAlphabet.addAll(List.of(machine.getAlphabet()));
        }

        for(CompactState machine : machines){
            if(!candidates.contains(machine)){
                localAlphabet.removeAll(machine.getAlphabetV());
            }
        }
        sharedAlphabet.removeAll(localAlphabet);
        totalAlphabet.addAll(sharedAlphabet);
        totalAlphabet.addAll(localAlphabet);

        return localAlphabet.size();
    }

    private static int getStatesOfCompositionCandidate(Set<CompactState> candidate) {
        int minStatesOfCandidate = 1;
        for(CompactState automata : candidate){
            minStatesOfCandidate = minStatesOfCandidate * automata.maxStates;
        }
        return minStatesOfCandidate;
    }


    /** returns < machinesToCompose, <alphabetOfMachines, localAlphabetOfMachines> > */
    public static Set<Set<CompactState>> selectCandidates(Vector<CompactState> machines, String heuristic) {

        Set<Set<CompactState>> candidates = new HashSet<Set<CompactState>>();
        HashMap<String, Set<CompactState>> automatasWithLabel = new HashMap<>();

        if(heuristic=="mustL"){

            for(CompactState machine : machines){
                for(String label : machine.getAlphabetV()){
                    if(!label.equals("tau") && !label.equals("tau?"))
                        automatasWithLabel.computeIfAbsent(label, k -> new HashSet<>()).add(machine);
                }
            }
            automatasWithLabel.entrySet().removeIf(value -> value.getValue().size() < 2);
            candidates.addAll(automatasWithLabel.values());
        }

        return candidates;

        /** last machines to compose
        if(machines.size()<=i){
            machinesToCompose.addAll(machines);
            for(CompactState machine : machines){
                sharedAlphabet.addAll(List.of(machine.getAlphabet()));
            }
        }else{
            Integer countMachines = 0;
            for(CompactState machine : machines){
                if(countMachines < i){
                    machinesToCompose.add(machine);
                    sharedAlphabet.addAll(List.of(machine.getAlphabet()));
                    localAlphabet.addAll(List.of(machine.getAlphabet()));
                    countMachines++;
                }else{
                    localAlphabet.removeAll(List.of(machine.getAlphabet()));
                }
            }
        }

        Vector<String> sharedAlphabetV = new Vector<>(sharedAlphabet);
        Vector<String> localAlphabetV = new Vector<>(localAlphabet);

        if(machines.size()<=i){
            //localAlphabetV.addAll(sharedAlphabetV);
        }
        Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> machinesToComposeWithAlphabet = new Pair<>(machinesToCompose, new Pair<>(sharedAlphabetV, localAlphabetV));
        return machinesToComposeWithAlphabet;**/
    }
}
