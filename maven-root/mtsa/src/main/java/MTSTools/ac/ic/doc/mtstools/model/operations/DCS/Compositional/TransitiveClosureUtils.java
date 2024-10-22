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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;


public class TransitiveClosureUtils {


    public static DMatrixRMaj searchPathsWithMatrix(MTS<Long, String> env, Set<String> allowedLabels, LTSOutput output) throws InterruptedException {


        // First, i have to prepare graph of transitions
        Set<Long> states = env.getStates();

        DMatrixRMaj graph = new DMatrixRMaj(states.size()+1, states.size()+1);
        double valueone= 1;
        for (Long source : states) {
            // i have to consider if -1 is a state
            for (Pair<String, Long> edge : env.getTransitions(source, MTS.TransitionType.REQUIRED)) {
                String label = edge.getFirst();
                Long dst = edge.getSecond();

                if(dst==-1)
                    dst= (long) (states.size() - 1);

                if (allowedLabels.contains(label)) {
                    graph.set(Math.toIntExact(source), Math.toIntExact(dst), valueone);
                }
            }
            if(source!=-1){
                graph.set(source.intValue(), source.intValue(), 1);
            }
        }

        // Function to compute the transitive closure using matrix multiplication
        int n = graph.getNumRows();
        DMatrixRMaj reach = graph.copy();
        DMatrixRMaj previous = new DMatrixRMaj(reach.getNumRows(), reach.getNumCols());
        DMatrixRMaj temp = new DMatrixRMaj(n, n);

        // Apply the fixpoint multiplication
        boolean changed;
        ExecutorService executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

        do {
            /* changed = false;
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
                changed = true; */
            changed = false;
            previous.setTo(reach);

            // Perform matrix multiplication: temp = reach * reach
            CommonOps_DDRM.mult(reach, reach, temp);

            // Create a shared AtomicBoolean to track if changes occurred
            AtomicBoolean localChanged = new AtomicBoolean(false);

            // Submit parallel tasks to process rows
            CountDownLatch latch = new CountDownLatch(n);  // Sync mechanism to wait for all rows
            for (int i = 0; i < n; i++) {
                final int row = i;
                executor.submit(() -> {
                    try {
                        processRow(reach, temp, row, localChanged);
                    } finally {
                        latch.countDown();  // Signal that this row is done
                    }
                });
            }

            // Wait for all row tasks to complete
            latch.await();

            // Update 'changed' flag based on whether any row changed
            changed = localChanged.get() || !MatrixFeatures_DDRM.isIdentical(previous, reach, 1e-8);

        } while (changed);
        executor.shutdown();
        return reach;
    }
    // Process a single row of the matrix (binarization logic)
    private static void processRow(DMatrixRMaj reach, DMatrixRMaj temp, int row, AtomicBoolean localChanged) {
        int n = reach.getNumCols();

        for (int j = 0; j < n; j++) {
            double oldValue = reach.get(row, j);
            double newValue = temp.get(row, j) > 0 ? 1 : oldValue;

            if (oldValue != newValue) {
                reach.set(row, j, newValue);
                localChanged.set(true);  // Mark that a change occurred
            }
        }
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

    /**
     * Returns a Hashmap with === state -> (label1 -> <pred1, pred2, pred3>, label2 -> <pred4, pred2>) **
     **/
    public static HashMap<Long, HashMap<String, Set<Long>>> getPredecessors(MTS<Long, String> lts) {

        HashMap<Long, HashMap<String, Set<Long>>> sourceLocal = new HashMap<Long, HashMap<String, Set<Long>>>();
        Set<Long> states = lts.getStates();

        for(Long state : states){
            sourceLocal.put(state, new HashMap<String, Set<Long>>());
            for(String label : lts.getActions()){
                sourceLocal.get(state).put(label, new HashSet<>());
            }
        }
        for(Long state : states){
            BinaryRelation<String, Long> transitions
                    = lts.getTransitions(state, MTS.TransitionType.REQUIRED);

            for(Pair<String, Long> transition : transitions){
                String label = transition.getFirst();
                Long dst = transition.getSecond();

                sourceLocal.get(dst).get(label).add(state);
            }
        }
        assertEquals(sourceLocal.keySet(), lts.getStates());

        return sourceLocal;
    }


}
