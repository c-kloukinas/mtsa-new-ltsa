package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.monolithicDirector;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.DirectedControllerSynthesis;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Statistics;

import java.util.HashMap;
import java.util.List;
import java.util.Set;

public class DirectedControllerSynthesisMonolithicDirector<State, Action> extends DirectedControllerSynthesis<State, Action> {

    LTS<State, Action> plant;

    /** This method starts the monolithic directed synthesis of a director.
     *  @param ltss, a list of only one MarkedLTSs, the composed environment.
     *  @param controllable, the set of controllable actions.
     *  @param reachability, a boolean indicating whether to pursue reachability or liveness. Always false
     *  @param guarantees not used in nonblocking
     *  @param assumptions not used in nonblocking
     *  @return the controller for the environment in the form of an LTS that
     *      when composed with the environment reaches the goal, only by
     *      enabling or disabling controllable actions and monitoring
     *      uncontrollable actions. Or null if no such controller exists. */
    public LTS<Long,Action> synthesize(
            List<LTS<State, Action>> ltss,
            Set<Action> controllable,
            boolean reachability,
            HashMap<Integer, Integer> guarantees,
            HashMap<Integer, Integer> assumptions)
    {
        plant = ltss.get(0);



        LTS<Long,Action> director;
        return director;
    }

    /*receives a set of states, a part of the plant, and returns a partition of that set into Strongly
    * Connected Components. Note that a single state is a SCC because of the empty path.
    * Also, ignore loops that include states outside of the input set of states.*/
    private List<Set<Long>> partitionIntoSCC(Set<Long> states){
        /*1) Create an empty stack ‘S’ and do DFS traversal of a graph. In DFS traversal, after calling recursive DFS for
            adjacent vertices of a vertex, push the vertex to stack. In the above graph, if we start DFS from vertex 0,
            we get vertices in stack as 1, 2, 4, 3, 0.
        2) Reverse directions of all arcs to obtain the transpose graph.
        3) One by one pop a vertex from S while S is not empty. Let the popped vertex be ‘v’. Take v as source and
            do DFS (call DFSUtil(v)). The DFS starting from v prints strongly connected component of v. In the above
            example, we process vertices in order 0, 3, 4, 2, 1 (One by one popped from stack).*/

    }

    /** Returns the statistic information about the procedure. */
    public Statistics getStatistics() {
        return statistics;
    }
}
