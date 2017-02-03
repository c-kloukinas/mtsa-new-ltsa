package MTSSynthesis.controller.gr.time.utils;

import MTSSynthesis.controller.game.model.Graph;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGame;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import synoptic.algorithms.StronglyConnectedComponents;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Created by ezecastellano on 11/21/16.
 */
public class StronglyConnectedComponentsFinder<T> {
    private List<Set<T>> stronglyConnectedComponents;
    private AtomicInteger indexCounter;
    private Stack<T> stack;
    private Map<T, Integer> lowlinks;
    private Map<T, Integer> index;

    public List<Set<T>> getStronglyConnectedComponents(Graph<T> game) {
        stronglyConnectedComponents = new ArrayList<>();
        indexCounter = new AtomicInteger(0);
        stack = new Stack<>();
        lowlinks = new HashMap<>();
        index = new HashMap<>();
        for(T node: game.getStates()){
            if(!lowlinks.containsKey(node)){
                strongconnect(node,game);
            }
        }
        return stronglyConnectedComponents;
    }

    private void strongconnect(T node, Graph<T> game) {
        int indexValue = indexCounter.getAndIncrement();
        lowlinks.put(node, indexValue);
        index.put(node,indexValue);
        stack.push(node);
        Set<T> successors = game.getSuccessors(node);
        for (T successor : successors) {
            if (!lowlinks.containsKey(successor)) {
                //Successor has not yet been visited; recurse on it
                strongconnect(successor,game);
                lowlinks.put(node, Math.min(lowlinks.get(node), lowlinks.get(successor)));
            } else if (stack.contains(successor)) {
                // the successor is in the stack and hence in the current strongly connected component (SCC)
                lowlinks.put(node, Math.min(lowlinks.get(node), lowlinks.get(successor)));
            }
        }

        //If `node` is a root node, pop the stack and generate an SCC

        if (lowlinks.get(node).equals(index.get(node)))
            stronglyConnectedComponents.add(popSCC(stack, node));
    }


    private Set<T> popSCC(Stack<T> stack, T node) {
        Set<T> scc = new HashSet<>();
        T member;
        do {
            member = stack.pop();
            scc.add(member);
        } while (member != node);
        return scc;
    }


}
