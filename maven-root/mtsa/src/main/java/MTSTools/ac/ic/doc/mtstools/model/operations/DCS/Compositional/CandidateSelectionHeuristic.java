package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import ltsa.lts.CompactState;

import java.util.*;

public abstract class CandidateSelectionHeuristic {
    public abstract Set<Set<CompactState>> select(Vector<CompactState> machines);

    /** minT. Candidates are all automata pairs containing the automaton with the
     fewest transitions. **/
    public static class MinT extends CandidateSelectionHeuristic {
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

    /** maxS. Candidates are all automata pairs containing the automaton with the most states. **/
    public static class MaxS extends CandidateSelectionHeuristic {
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

    /** mustL. For each event there is a candidate, which is the set of automata using that particular event.**/
    public static class MustL extends CandidateSelectionHeuristic {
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

    /** random. It does what you think it does, returns 10 randomly selected subsets. It might break completeness of the algorithm**/
    public static class RandomSelection extends CandidateSelectionHeuristic {
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            int n = 10;
            Random r = new Random();
            Set<Set<CompactState>> result = new HashSet<>();
            for (int i = 0; i < n; i++) {
                int m = r.nextInt(machines.size());
                Collections.shuffle(machines);
                HashSet<CompactState> selection = new HashSet<>(machines.subList(0, m));
                result.add(selection);
            }
            return result;
        }
    }

}
