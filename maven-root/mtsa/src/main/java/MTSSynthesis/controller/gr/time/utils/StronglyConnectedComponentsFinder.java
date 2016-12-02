package MTSSynthesis.controller.gr.time.utils;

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
    private final List<Set<T>> stronglyConnectedComponents = new ArrayList<>();
    private final AtomicInteger indexCounter = new AtomicInteger(0);
    private final Stack<T> stack = new Stack<>();
    private Map<T, Integer> lowlinks = new HashMap<>();
    private Map<T, Integer> index = new HashMap<>();

    private final ReachabilityGame<T> game;

    public StronglyConnectedComponentsFinder(ReachabilityGame<T> game){
        this.game = game;
    }


    public List<Set<T>> getStronglyConnectedComponents() {
        for(T node: game.getStates()){
            if(!lowlinks.containsKey(node)){
                strongconnect(node);
            }
        }
        return stronglyConnectedComponents;
    }

    private void strongconnect(T node) {
        int indexValue = indexCounter.getAndIncrement();
        lowlinks.put(node, indexValue);
        index.put(node,indexValue);
        stack.push(node);
        Set<T> successors = game.getSuccessors(node);
        for (T successor : successors) {
            if (!lowlinks.containsKey(successor)) {
                //Successor has not yet been visited; recurse on it
                strongconnect(successor);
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
