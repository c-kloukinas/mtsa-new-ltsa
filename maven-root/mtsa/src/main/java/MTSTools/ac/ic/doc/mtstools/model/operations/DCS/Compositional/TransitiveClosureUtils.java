package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.LTSOutput;
import org.ejml.data.DMatrixRMaj;

import static org.junit.Assert.*;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;


public class TransitiveClosureUtils {


    static BitSet[] multiply(BitSet[] a, BitSet[] b) {
        int n = a.length;
        BitSet[] result = new BitSet[n];
        for (int i = 0; i < n; i++) {
            result[i] = new BitSet(n);
            for (int k = a[i].nextSetBit(0); k >= 0; k = a[i].nextSetBit(k + 1)) {
                result[i].or(b[k]);
            }
        }
        return result;
    }

    public static BitSet[] searchPathsWithMatrix(MTS<Long, String> env, Set<String> allowedLabels, LTSOutput output) throws InterruptedException {

        // First, i have to prepare graph of transitions
        Set<Long> states = env.getStates();
        int n = env.getStates().size();
        int n1= n+1;
        BitSet[] closure = new BitSet[n+1];
        for (int i = 0; i < n+1; i++) {
            closure[i] = new BitSet(n+1);
        }
        for (Long source : states) {
            int sourceIndex = (source == -1) ? n : source.intValue();

            for (Pair<String, Long> edge : env.getTransitions(source, MTS.TransitionType.REQUIRED)) {
                String label = edge.getFirst();
                Long dst = edge.getSecond();
                int dstIndex = (dst == -1) ? n : dst.intValue();

                if (allowedLabels.contains(label)) {
                    closure[sourceIndex].set(dstIndex);
                }
            }

            // Reflexive closure
            closure[sourceIndex].set(sourceIndex);
        }

        boolean changed;
        do {
            changed = false;
            BitSet[] product = multiply(closure, closure);
            for (int i = 0; i < n; i++) {
                BitSet old = (BitSet) closure[i].clone();
                closure[i] = (BitSet) product[i].clone();
                if (!closure[i].equals(old)) {
                    changed = true;
                }
            }
        } while (changed);

        return closure;


        /***********************

        DMatrixRMaj graph = new DMatrixRMaj(states.size()+1, states.size()+1);
        double valueone= 1;
        for (Long source : states) {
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
                changed = true;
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
        ***/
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

class BitMatrix {
    private final int rows, cols;
    private final BitSet[] data;

    public BitMatrix(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        this.data = new BitSet[rows];
        for (int i = 0; i < rows; i++) {
            data[i] = new BitSet(cols);
        }
    }

    public void set(int row, int col, boolean value) {
        data[row].set(col, value);
    }

    public boolean get(int row, int col) {
        return data[row].get(col);
    }

    public int getRows() { return rows; }
    public int getCols() { return cols; }

    public BitMatrix multiply(BitMatrix other) {
        if (this.cols != other.rows) throw new IllegalArgumentException("Incompatible matrix sizes");
        BitMatrix result = new BitMatrix(this.rows, other.cols);

        for (int i = 0; i < this.rows; i++) {
            for (int k = data[i].nextSetBit(0); k >= 0; k = data[i].nextSetBit(k + 1)) {
                result.data[i].or(other.data[k]);
            }
        }
        return result;
    }

    public boolean equals(BitMatrix other) {
        if (this.rows != other.rows || this.cols != other.cols) return false;
        for (int i = 0; i < rows; i++) {
            if (!this.data[i].equals(other.data[i])) return false;
        }
        return true;
    }

    public void or(BitMatrix other) {
        for (int i = 0; i < rows; i++) {
            this.data[i].or(other.data[i]);
        }
    }

    public BitMatrix copy() {
        BitMatrix copy = new BitMatrix(rows, cols);
        for (int i = 0; i < rows; i++) {
            copy.data[i] = (BitSet) this.data[i].clone();
        }
        return copy;
    }
}