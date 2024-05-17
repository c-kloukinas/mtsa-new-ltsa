package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.LTSOutput;
import org.ejml.data.DMatrixRMaj;

import java.util.*;


public class TransitiveClosureUtils {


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
            output.outln(k.toString());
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

    private static void fillMatrixWithVectors(DMatrixRMaj matrix, int[]... vectors) {
        for (int col = 0; col < vectors.length; col++) {
            int[] vector = vectors[col];
            for (int row = 0; row < vector.length; row++) {
                matrix.set(row, col, vector[row]);
            }
        }
    }
}
