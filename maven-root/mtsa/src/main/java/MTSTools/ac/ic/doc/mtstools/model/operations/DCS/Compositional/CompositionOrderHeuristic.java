package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import ltsa.lts.CompactState;

import java.util.Iterator;
import java.util.Random;
import java.util.Set;
import java.util.Vector;

public abstract class CompositionOrderHeuristic {
    public abstract Set<CompactState> select(Set<Set<CompactState>> candidates, Vector<CompactState> machines);

    /** minS. Choose the candidate for which the product of the number of states in the automata is smallest **/
    public static class MinS extends CompositionOrderHeuristic {
        public Set<CompactState> select(Set<Set<CompactState>> candidates, Vector<CompactState> machines){
            Set<CompactState> minCandidate = candidates.iterator().next();
            long minStatesOfCandidate = HeuristicsFunctions.getStatesOfCompositionCandidate(minCandidate);
            for(Set<CompactState> candidate : candidates){
                long possibleMin = HeuristicsFunctions.getStatesOfCompositionCandidate(candidate);
                if(possibleMin<minStatesOfCandidate){
                    minStatesOfCandidate = possibleMin;
                    minCandidate = candidate;
                }
            }
            return minCandidate;
        }
    }

    /** maxL. Choose the candidate with the highest proportion of local events. **/
    public static class MaxL extends CompositionOrderHeuristic {
        public Set<CompactState> select(Set<Set<CompactState>> candidates, Vector<CompactState> machines){
            Set<CompactState> minCandidate = candidates.iterator().next();
            long minStatesOfCandidate = HeuristicsFunctions.getLocalEventsNumberOfCompositionCandidate(minCandidate, machines);

            for(Set<CompactState> candidate : candidates){
                long possibleMin = HeuristicsFunctions.getLocalEventsNumberOfCompositionCandidate(candidate, machines);
                if(minStatesOfCandidate<possibleMin){
                    minStatesOfCandidate = possibleMin;
                    minCandidate = candidate;
                }
            }
            return minCandidate;
        }
    }

    /** maxC. Choose the candidate with the highest proportion of common events. **/
    public static class MaxC extends CompositionOrderHeuristic {
        public Set<CompactState> select(Set<Set<CompactState>> candidates, Vector<CompactState> machines){
            Set<CompactState> maxCandidate = candidates.iterator().next();
            double commonEventsOfCandidate = HeuristicsFunctions.getProportionOfCommonEvents(maxCandidate);

            for(Set<CompactState> candidate : candidates){
                 double possibleMax = HeuristicsFunctions.getProportionOfCommonEvents(candidate);
                    if(commonEventsOfCandidate<possibleMax){
                        commonEventsOfCandidate = possibleMax;
                        maxCandidate = candidate;
                    }
            }
            return maxCandidate;
        }
    }

    /** random. It does what you think it does. **/
    public static class RandomSelection extends CompositionOrderHeuristic {
        public Set<CompactState> select(Set<Set<CompactState>> candidates, Vector<CompactState> machines){
            int n = (new Random()).nextInt(candidates.size());
            Iterator<Set<CompactState>> iter = candidates.iterator();
            while (n-- > 0) {
                iter.next();
            }
            return iter.next();
        }
    }
}
