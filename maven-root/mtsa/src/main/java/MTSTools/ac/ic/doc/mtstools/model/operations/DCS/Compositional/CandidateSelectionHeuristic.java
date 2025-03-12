package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import ltsa.lts.CompactState;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Vector;

public abstract class CandidateSelectionHeuristic {
    public abstract Set<Set<CompactState>> select(Vector<CompactState> machines);

    public static class HeuristicMinT extends CandidateSelectionHeuristic {
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            Set<Set<CompactState>> candidates = new HashSet<Set<CompactState>>();
            for(CompactState fstCandidate : HeuristicsFunctions.getAutomatasWithLessStates(machines)){
                for(CompactState sndCandidate : machines){
                    if(!fstCandidate.equals(sndCandidate)) {
                        Set<CompactState> actualPair = new HashSet<>();
                        actualPair.add(fstCandidate);
                        actualPair.add(sndCandidate);
                        candidates.add(actualPair);
                    }
                }
            }
            return candidates;
        }
    }

    /**
     *
     * maxS. Candidates are all automata pairs containing the automaton with the most states.
     * **/

    public static class HeuristicMaxS extends CandidateSelectionHeuristic {
        // * minT. Candidates are all automata pairs containing the automaton with the fewest transitions.
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            Set<Set<CompactState>> candidates = new HashSet<Set<CompactState>>();
            for(CompactState fstCandidate : HeuristicsFunctions.getAutomatasWithMostStates(machines)){
                for(CompactState sndCandidate : machines){
                    if(!fstCandidate.equals(sndCandidate)) {
                        Set<CompactState> actualPair = new HashSet<>();
                        actualPair.add(fstCandidate);
                        actualPair.add(sndCandidate);
                        candidates.add(actualPair);
                    }
                }
            }
            return candidates;
        }
    }

    /**
     *
     * mustL. For each event there is a candidate, which is the set of automata using that particular event.
     * **/

    public static class HeuristicMustL extends CandidateSelectionHeuristic {
        // * minT. Candidates are all automata pairs containing the automaton with the fewest transitions.
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            HashMap<String, Set<CompactState>> automatasWithLabel = new HashMap<>();
            for(CompactState machine : machines){
                for(String label : machine.getAlphabetV()){
                    if(!label.equals("tau") && !label.equals("tau?"))
                        automatasWithLabel.computeIfAbsent(label, k -> new HashSet<>()).add(machine);
                }
            }
            automatasWithLabel.entrySet().removeIf(value -> value.getValue().size() < 2);
            return new HashSet<Set<CompactState>>(automatasWithLabel.values());
        }
    }

}
