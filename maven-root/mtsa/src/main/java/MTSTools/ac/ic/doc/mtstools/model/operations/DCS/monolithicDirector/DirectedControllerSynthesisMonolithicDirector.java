package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.monolithicDirector;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MarkedWithIllegalLTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedWithIllegalLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.DirectedControllerSynthesis;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Statistics;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import gov.nasa.ltl.graph.SCC;

import java.util.*;

public class DirectedControllerSynthesisMonolithicDirector<State, Action> extends DirectedControllerSynthesis<State, Action> {

    MarkedWithIllegalLTSImpl<State, Action> plant;
    LTS<State, Action> reversedPlant;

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
        assert(ltss.get(0) instanceof MarkedWithIllegalLTSImpl);
        plant = (MarkedWithIllegalLTSImpl<State, Action>) ltss.get(0);

        buildReversedPlant();



        LTS<Long,Action> director;
        return director;
    }

    private void buildReversedPlant(){
        reversedPlant = new LTSImpl<>(plant.getInitialState());
        reversedPlant.addStates(plant.getStates());
        reversedPlant.addActions(plant.getActions());
        for (State s : plant.getStates()){
            for(Pair<Action, State> child : plant.getTransitions(s)){
                reversedPlant.addTransition(child.getSecond(), child.getFirst(), s);
            }
        }
    }

    /*receives a set of states, a part of the plant, and returns a partition of that set into Strongly
    * Connected Components. Note that a single state is a SCC because of the empty path.
    * Also, ignore loops that include states outside of the input set of states.*/
    private List<Set<State>> partitionIntoSCC(Set<State> states){
        /* Kosaraju’s algorithm
        1) Create an empty stack ‘S’ and do DFS traversal of a graph. In DFS traversal, after calling recursive DFS for
            adjacent vertices of a vertex, push the vertex to stack. In the above graph, if we start DFS from vertex 0,
            we get vertices in stack as 1, 2, 4, 3, 0.
        2) Reverse directions of all arcs to obtain the transpose graph. (reversedPlant)
        3) One by one pop a vertex from S while S is not empty. Let the popped vertex be ‘v’. Take v as source and
            do DFS (call DFSUtil(v)). The DFS starting from v prints strongly connected component of v. In the above
            example, we process vertices in order 0, 3, 4, 2, 1 (One by one popped from stack).*/
        Stack<State> SCCorder = new Stack<>();
        Set<State> visited = new HashSet<>();
        for (State current : states){
            if (!visited.contains(current)){
                forwardDFS(current, states, visited, SCCorder);
            }
        }

        List<Set<State>> result = new ArrayList<>();
        visited.clear();
        while (!SCCorder.isEmpty()){
            State current = SCCorder.pop();
            if(!visited.contains(current)){
                Set<State> currentSCC = new HashSet<>();
                backwardsDFS(current, states, visited, currentSCC);
                assert(!currentSCC.isEmpty());
                result.add(currentSCC);
            }
        }
        return result;
    }

    private void backwardsDFS(State current, Set<State> states, Set<State> visited, Set<State> currentSCC){
        if (visited.contains(current)){
            return;
        }
        visited.add(current);
        for(Pair<Action, State> child : reversedPlant.getTransitions(current)){
            if(states.contains(child.getSecond())){
                backwardsDFS(child.getSecond(), states, visited, currentSCC);
            }
        }
        currentSCC.add(current);
    }

    private void forwardDFS(State current, Set<State> states, Set<State> visited, Stack<State> SCCorder){
        if (visited.contains(current)){
            return;
        }
        visited.add(current);
        for(Pair<Action, State> child : plant.getTransitions(current)){
            if(states.contains(child.getSecond())){
                forwardDFS(child.getSecond(), states, visited, SCCorder);
            }
        }
        SCCorder.add(current);
    }

    /** Returns the statistic information about the procedure. */
    public Statistics getStatistics() {
        return statistics;
    }
}
