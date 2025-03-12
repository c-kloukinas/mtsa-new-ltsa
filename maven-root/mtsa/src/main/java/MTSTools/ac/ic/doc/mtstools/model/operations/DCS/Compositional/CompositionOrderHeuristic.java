package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import ltsa.lts.CompactState;
import java.util.Set;
import java.util.Vector;

public abstract class CompositionOrderHeuristic {
    public abstract Set<CompactState> select(Set<Set<CompactState>> candidates, Vector<CompactState> machines);

    /** minS. Choose the candidate for which the product of the number of states in the automata is smallest **/
    public static class HeuristicMinS extends CompositionOrderHeuristic {
        public Set<CompactState> select(Set<Set<CompactState>> candidates, Vector<CompactState> machines){
            long minStatesOfCandidate = -1;
            Set<CompactState> minCandidate=null;
            for(Set<CompactState> candidate : candidates){
                if(minStatesOfCandidate==-1){
                    // first check
                    minCandidate = candidate;
                    minStatesOfCandidate=1;
                    minStatesOfCandidate = HeuristicsFunctions.getStatesOfCompositionCandidate(candidate);
                }else{
                    long possibleMin = HeuristicsFunctions.getStatesOfCompositionCandidate(candidate);
                    if(possibleMin<minStatesOfCandidate && possibleMin>0){
                        minStatesOfCandidate = possibleMin;
                        minCandidate = candidate;
                    }
                }
            }
            return minCandidate;
        }
    }

    /** minS. Choose the candidate for which the product of the number of states in the automata is smallest **/
    public static class HeuristicMaxL extends CompositionOrderHeuristic {
        public Set<CompactState> select(Set<Set<CompactState>> candidates, Vector<CompactState> machines){
            Set<CompactState> minCandidate=null;
            long minStatesOfCandidate = -1;

            for(Set<CompactState> candidate : candidates){

                if(minStatesOfCandidate==-1){
                    // first check
                    minCandidate = candidate;
                    minStatesOfCandidate=1;
                    minStatesOfCandidate = HeuristicsFunctions.getLocalEventsNumberOfCompositionCandidate(candidate, machines);
                }else{
                    long possibleMin = HeuristicsFunctions.getLocalEventsNumberOfCompositionCandidate(candidate, machines);
                    if(minStatesOfCandidate<possibleMin && possibleMin>0){
                        minStatesOfCandidate = possibleMin;
                        minCandidate = candidate;
                    }
                }
            }
            return minCandidate;
        }
    }

}
