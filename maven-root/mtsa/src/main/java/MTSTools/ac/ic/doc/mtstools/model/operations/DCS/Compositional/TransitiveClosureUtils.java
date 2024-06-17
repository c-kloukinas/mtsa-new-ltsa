package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.LTSOutput;
import org.ejml.data.DMatrixRMaj;
import org.ejml.dense.row.CommonOps_DDRM;
import org.ejml.dense.row.MatrixFeatures_DDRM;
import static org.junit.Assert.*;

import java.util.*;


public class TransitiveClosureUtils {


    public static DMatrixRMaj searchPathsWithMatrix(MTS<Long, String> env, Set<String> allowedLabels, LTSOutput output){


        // First, i have to prepare graph of transitions
        Set<Long> states = env.getStates();
        DMatrixRMaj graph = new DMatrixRMaj(states.size()+1, states.size()+1);
        double valueone= 1;
        for (Long source : states) {
            // i have to consider if -1 is a state
            for (Pair<String, Long> edge : env.getTransitions(source, MTS.TransitionType.REQUIRED)) {
                String label = edge.getFirst();
                Long dst = edge.getSecond();

                if(source==-1)
                    source= Long.valueOf(states.size());
                if(dst==-1)
                    dst= Long.valueOf(states.size());

                if (allowedLabels.contains(label)) {
                    graph.set(Math.toIntExact(source), Math.toIntExact(dst), valueone);
                }
            }
            if(source!=-1 && source!=Long.valueOf(states.size()))
                graph.set(source.intValue(), source.intValue(), 1);

        }

        // Function to compute the transitive closure using matrix multiplication
        int n = graph.getNumRows();
        DMatrixRMaj reach = graph.copy();
        DMatrixRMaj previous = new DMatrixRMaj(reach.getNumRows(), reach.getNumCols());
        DMatrixRMaj temp = new DMatrixRMaj(n, n);

        // Apply the fixpoint multiplication
        boolean changed;
        do {
            changed = false;
            previous.setTo(reach);
            CommonOps_DDRM.mult(reach, reach, temp);

            // Binarize the matrix to ensure it's only 0s and 1s
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    double oldValue = reach.get(i, j);
                    double newValue = temp.get(i, j) > 0 ? 1 : oldValue;

                    if (oldValue != newValue) {
                        reach.set(i, j, newValue);
                        changed = true;
                    }
                }
            }
            if (!MatrixFeatures_DDRM.isIdentical(previous, reach, 1e-8))
                changed = true;
        } while (changed);

        return reach;
    }

    /** searchPaths will return a Map indicating if a pair of states has a "allowedLabels" path **/
    public static Map<Long, Map<Long, Boolean>> searchPaths(MTS<Long, String> env, Set<String> allowedLabels, LTSOutput output){
        Map<Long, Map<Long, Boolean>> paths = new HashMap<>();
        Set<Long> states = env.getStates();
        for (Long source : states) {
            paths.put(source, new HashMap<>());
            for (Pair<String, Long> edge : env.getTransitions(source, MTS.TransitionType.REQUIRED)) {
                String label = edge.getFirst();
                Long dst = edge.getSecond();
                if (allowedLabels.contains(label)) {
                    paths.get(source).put(dst, true);
                }
            }
        }

        for (Long k : states) {
            for (Long i : states) {
                for (Long j : states) {

                    if (paths.get(i).containsKey(k) && paths.get(k).containsKey(j)) {

                        if(paths.get(i).get(k) && paths.get(k).get(j)){
                            paths.get(i).put(j, true);
                        }

                    }
                }
            }
        }


        // Handle paths from a node to itself
        for (Long node : states) {
            paths.get(node).put(node,true);
        }

        return paths;
    }

    public static Map<Long, HashMap<Long, Set<List<String>>>> floydWarshall(MTS<Long, String> env, HashSet<String> controllableLabels, LTSOutput output) {

        // Initialize the shortest paths with the labels of direct edges
        Map<Long, HashMap<Long, Set<List<String>>>> paths = new HashMap<>();
        Set<Long> states = env.getStates();
        for (Long source : states) {
            paths.put(source, new HashMap<>());
            for (Pair<String, Long> edge : env.getTransitions(source, MTS.TransitionType.REQUIRED)) {
                String label = edge.getFirst();
                if (!controllableLabels.contains(label)) {
                    List<String> firstPath = Collections.singletonList(label);
                    paths.get(source).put(edge.getSecond(), new HashSet<List<String>>(Collections.singleton(firstPath)));
                }
            }
        }

        for (Long k : states) {
            output.outln(k.toString());
            for (Long i : states) {
                for (Long j : states) {

                    if (paths.get(i).containsKey(k) && paths.get(k).containsKey(j)) {
                        Set<List<String>> pathIK = paths.get(i).get(k);
                        Set<List<String>> pathKJ = paths.get(k).get(j);

                        Set<List<String>> pathsToAdd = new HashSet<>();
                        for (List<String> pathsIK : pathIK) {
                            for (List<String> pathsKJ : pathKJ) {
                                List<String> newPathIJ = new ArrayList<>(pathsIK);
                                newPathIJ.addAll(pathsKJ);
                                    pathsToAdd.add(newPathIJ);
                            }
                        }

                        paths.computeIfAbsent(i, k1 -> new HashMap<>()).merge(j, pathsToAdd, (oldPaths, newPaths) -> {
                            oldPaths.addAll(newPaths);
                            return oldPaths;
                        });

                    }
                }
            }
        }

        // Handle paths from a node to itself
        for (Long node : states) {
            paths.computeIfAbsent(node, k -> new HashMap<>()).put(node, new HashSet<>());
        }

        return paths;
    }

    /**
     * Returns a Hashmap with === state -> (label1 -> <pred1, pred2, pred3>, label2 -> <pred4, pred2>) **
     **/
    public static HashMap<Long, HashMap<String, Set<Long>>> getPredecessors(MTS<Long, String> lts) {

        HashMap<Long, HashMap<String, Set<Long>>> sourceLocal = new HashMap<Long, HashMap<String, Set<Long>>>();
        Set<Long> states = lts.getStates();

        for(Long state : states){
            sourceLocal.putIfAbsent(state, new HashMap<String, Set<Long>>());
            BinaryRelation<String, Long> transitions
                    = lts.getTransitions(state, MTS.TransitionType.REQUIRED);

            for(Pair<String, Long> transition : transitions){
                String label = transition.getFirst();
                Long dst = transition.getSecond();

                sourceLocal.putIfAbsent(dst, new HashMap<>());
                HashMap<String, Set<Long>> innerHashMap = sourceLocal.get(dst);
                innerHashMap.putIfAbsent(label, new HashSet<>());
                innerHashMap.get(label).add(state);
            }
        }
        assertEquals(sourceLocal.keySet(), lts.getStates());
        return sourceLocal;
    }
}
