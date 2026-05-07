package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Central profiling sink. One instance per run.
 *
 * Buffers measurements in memory and flushes three CSV files on shutdown:
 *   - {prefix}_perrun.csv   — one row, totals/counters
 *   - {prefix}_periter.csv  — one row per nuZ/muY/nuX iteration
 *   - {prefix}_percox.csv   — one row per cox() call
 *
 * Designed for low overhead on the hot path:
 *   - Per-cox rows are stored as primitive arrays in chunks (no boxing).
 *   - No I/O until flush().
 *   - All time fields in nanoseconds; convert in Python.
 *
 * Usage:
 *   ProfileLogger p = ProfileLogger.start("results/AT_n5_k3");
 *   p.runMeta("AT", 5, 3, 0);                // problem, n, k, repetition
 *   ... // synthesizer reads p via getCurrent()
 *   p.flush();
 *
 * Thread-safety: single-threaded use assumed (matches your synthesizer).
 */
public final class ProfileLogger {

    // =========================================================
    //  SINGLETON ACCESS (avoids threading every method through a parameter)
    // =========================================================

    private static ProfileLogger CURRENT = null;

    public static ProfileLogger getCurrent() { return CURRENT; }
    public static boolean active() { return CURRENT != null; }

    public static ProfileLogger start(String pathPrefix) {
        CURRENT = new ProfileLogger(pathPrefix);
        return CURRENT;
    }

    public static void stop() {
        if (CURRENT != null) {
            try { CURRENT.flush(); }
            catch (IOException e) { System.err.println("[PROFILE] flush failed: " + e); }
            CURRENT = null;
        }
    }

    // =========================================================
    //  RUN METADATA
    // =========================================================

    private final String pathPrefix;
    private String  problem = "";
    private int     n = -1, k = -1, repetition = 0;
    private boolean realizable = false;
    private String  status = "ok";

    // Wall-clock anchors
    private final long runStartNs;
    private long preprocStartNs   = -1, preprocEndNs   = -1;
    private long synthStartNs     = -1, synthEndNs     = -1;

    // Per-run counters (extend existing CSV columns)
    long  totalCoxCalls   = 0;
    long  totalCoxTimeNs  = 0;
    long  maxCoxTimeNs    = 0;

    long  zIterations       = 0;
    long  totalYIterations  = 0;
    long  totalXIterations  = 0;

    long  zTotalTimeNs   = 0;
    long  yTotalTimeNs   = 0;
    long  xTotalTimeNs   = 0;

    long  expandYCalls   = 0;
    long  expandYTimeNs  = 0;

    // Composition
    public long composeCalls       = 0;
    public long composeTotalTimeNs = 0;
    public int  composeFinalNodes  = 0;

    // Bisimulation per-batch (sums)
    long bisimBatches            = 0;
    long bisimTotalTimeNs        = 0;
    long bisimRefinementTimeNs   = 0;
    long bisimRefinementIters    = 0;
    long bisimTauStarTimeNs      = 0;
    long bisimClassMapTimeNs     = 0;
    long bisimNumStatesSum       = 0;
    long bisimNumClassesSum      = 0;

    // Cox sub-step totals (filled by limitedCox)
    long coxSourceToTargetNs = 0;
    long coxConstrainNs      = 0;
    long coxRelProdNs        = 0;  // .and / sourceStates blocks together
    long coxBadUncontNs      = 0;

    // BDD factory snapshot at end
    int  bddFactoryVarNum = -1;
    int  bddFactoryNodeCount = -1;

    // =========================================================
    //  PER-ITERATION BUFFER
    // =========================================================
    // One row per fixpoint iteration. Columns:
    //   fixpoint(0=Z,1=Y,2=X), z_idx, y_idx, x_idx, j, i,
    //   iter_time_ns, cox_calls_in_iter, body_nodes_after
    //
    // Stored column-major in primitive arrays for low overhead.

    private static final int ITER_INITIAL_CAP = 4096;
    int[]  iterFixpoint   = new int[ITER_INITIAL_CAP];
    int[]  iterZIdx       = new int[ITER_INITIAL_CAP];
    int[]  iterYIdx       = new int[ITER_INITIAL_CAP];
    int[]  iterXIdx       = new int[ITER_INITIAL_CAP];
    int[]  iterJ          = new int[ITER_INITIAL_CAP];
    int[]  iterI          = new int[ITER_INITIAL_CAP];
    long[] iterTimeNs     = new long[ITER_INITIAL_CAP];
    int[]  iterCoxCalls   = new int[ITER_INITIAL_CAP];
    int[]  iterBodyNodes  = new int[ITER_INITIAL_CAP];
    int    iterCount      = 0;

    public void recordIteration(int fixpoint, int zIdx, int yIdx, int xIdx,
                                int j, int i, long timeNs, int coxCalls,
                                int bodyNodes) {
        if (iterCount == iterFixpoint.length) growIter();
        iterFixpoint[iterCount]  = fixpoint;
        iterZIdx[iterCount]      = zIdx;
        iterYIdx[iterCount]      = yIdx;
        iterXIdx[iterCount]      = xIdx;
        iterJ[iterCount]         = j;
        iterI[iterCount]         = i;
        iterTimeNs[iterCount]    = timeNs;
        iterCoxCalls[iterCount]  = coxCalls;
        iterBodyNodes[iterCount] = bodyNodes;
        iterCount++;
    }

    private void growIter() {
        int newCap = iterFixpoint.length * 2;
        iterFixpoint  = Arrays.copyOf(iterFixpoint,  newCap);
        iterZIdx      = Arrays.copyOf(iterZIdx,      newCap);
        iterYIdx      = Arrays.copyOf(iterYIdx,      newCap);
        iterXIdx      = Arrays.copyOf(iterXIdx,      newCap);
        iterJ         = Arrays.copyOf(iterJ,         newCap);
        iterI         = Arrays.copyOf(iterI,         newCap);
        iterTimeNs    = Arrays.copyOf(iterTimeNs,    newCap);
        iterCoxCalls  = Arrays.copyOf(iterCoxCalls,  newCap);
        iterBodyNodes = Arrays.copyOf(iterBodyNodes, newCap);
    }

    // =========================================================
    //  PER-COX BUFFER
    // =========================================================
    // Columns: cox_id, fixpoint, z_idx, y_idx, x_idx, j, i,
    //          time_ns, x_nodes_in, result_nodes_out, peak_nodes_during

    private static final int COX_INITIAL_CAP = 8192;
    int[]  coxFixpoint = new int[COX_INITIAL_CAP];
    int[]  coxZIdx     = new int[COX_INITIAL_CAP];
    int[]  coxYIdx     = new int[COX_INITIAL_CAP];
    int[]  coxXIdx     = new int[COX_INITIAL_CAP];
    int[]  coxJ        = new int[COX_INITIAL_CAP];
    int[]  coxI        = new int[COX_INITIAL_CAP];
    long[] coxTimeNs   = new long[COX_INITIAL_CAP];
    int[]  coxXNodesIn = new int[COX_INITIAL_CAP];
    int[]  coxResNodes = new int[COX_INITIAL_CAP];
    int[]  coxPeakNodes = new int[COX_INITIAL_CAP];
    int    coxCount    = 0;

    public void recordCox(int fixpoint, int zIdx, int yIdx, int xIdx,
                          int j, int i, long timeNs,
                          int xNodesIn, int resNodes, int peakNodes) {
        if (coxCount == coxFixpoint.length) growCox();
        coxFixpoint[coxCount]  = fixpoint;
        coxZIdx[coxCount]      = zIdx;
        coxYIdx[coxCount]      = yIdx;
        coxXIdx[coxCount]      = xIdx;
        coxJ[coxCount]         = j;
        coxI[coxCount]         = i;
        coxTimeNs[coxCount]    = timeNs;
        coxXNodesIn[coxCount]  = xNodesIn;
        coxResNodes[coxCount]  = resNodes;
        coxPeakNodes[coxCount] = peakNodes;
        coxCount++;

        totalCoxCalls++;
        totalCoxTimeNs += timeNs;
        if (timeNs > maxCoxTimeNs) maxCoxTimeNs = timeNs;
    }

    private void growCox() {
        int newCap = coxFixpoint.length * 2;
        coxFixpoint = Arrays.copyOf(coxFixpoint, newCap);
        coxZIdx     = Arrays.copyOf(coxZIdx,     newCap);
        coxYIdx     = Arrays.copyOf(coxYIdx,     newCap);
        coxXIdx     = Arrays.copyOf(coxXIdx,     newCap);
        coxJ        = Arrays.copyOf(coxJ,        newCap);
        coxI        = Arrays.copyOf(coxI,        newCap);
        coxTimeNs   = Arrays.copyOf(coxTimeNs,   newCap);
        coxXNodesIn = Arrays.copyOf(coxXNodesIn, newCap);
        coxResNodes = Arrays.copyOf(coxResNodes, newCap);
        coxPeakNodes = Arrays.copyOf(coxPeakNodes, newCap);
    }

    // =========================================================
    //  CONTEXT TRACKING
    // =========================================================
    // Synthesizer updates these as it descends into nested loops
    // so cox() / iter records can be tagged without passing args.

    public int ctxFixpoint = -1;  // 0=Z, 1=Y, 2=X
    public int ctxZIdx = -1, ctxYIdx = -1, ctxXIdx = -1;
    public int ctxJ = -1, ctxI = -1;

    /** Per-iteration cox counter, reset by recordIteration callers. */
    public int ctxCoxInIter = 0;

    // =========================================================
    //  CONSTRUCTOR
    // =========================================================

    private ProfileLogger(String pathPrefix) {
        this.pathPrefix = pathPrefix;
        this.runStartNs = System.nanoTime();
    }

    // =========================================================
    //  PUBLIC API
    // =========================================================

    public void runMeta(String problem, int n, int k, int repetition) {
        this.problem = problem; this.n = n; this.k = k; this.repetition = repetition;
    }

    public void setStatus(String s)        { this.status = s; }
    public void setRealizable(boolean r)   { this.realizable = r; }

    public void markPreprocStart() { preprocStartNs = System.nanoTime(); }
    public void markPreprocEnd()   { preprocEndNs   = System.nanoTime(); }
    public void markSynthStart()   { synthStartNs   = System.nanoTime(); }
    public void markSynthEnd()     { synthEndNs     = System.nanoTime(); }

    public void noteFactory(int varNum, int nodeCount) {
        this.bddFactoryVarNum = varNum;
        this.bddFactoryNodeCount = nodeCount;
    }

    // =========================================================
    //  FLUSH
    // =========================================================

    public void flush() throws IOException {
        long runEndNs = System.nanoTime();

        // Ensure parent dir exists.
        Path prefix = Paths.get(pathPrefix);
        if (prefix.getParent() != null) Files.createDirectories(prefix.getParent());

        flushPerRun(runEndNs);
        flushPerIter();
        flushPerCox();
    }

    private void flushPerRun(long runEndNs) throws IOException {
        Path p = Paths.get(pathPrefix + "_perrun.csv");
        boolean writeHeader = !Files.exists(p);
        try (BufferedWriter w = Files.newBufferedWriter(p,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            if (writeHeader) {
                w.write(perRunHeader());
                w.write('\n');
            }
            w.write(perRunRow(runEndNs));
            w.write('\n');
        }
    }

    private String perRunHeader() {
        return String.join(",",
                // identity
                "problem","n","k","repetition","status","realizable",
                // wall-clock
                "total_time_ns","preproc_time_ns","synth_time_ns",
                // cox
                "cox_calls","cox_total_time_ns","cox_max_time_ns",
                "cox_source_to_target_ns","cox_constrain_ns",
                "cox_relprod_ns","cox_bad_uncont_ns",
                // fixpoints
                "nuZ_iters","muY_iters_total","nuX_iters_total",
                "nuZ_total_time_ns","muY_total_time_ns","nuX_total_time_ns",
                // expandY
                "expandY_calls","expandY_total_time_ns",
                // composition
                "compose_calls","compose_total_time_ns","compose_final_nodes",
                // bisim
                "bisim_batches","bisim_total_time_ns","bisim_refinement_time_ns",
                "bisim_refinement_iters","bisim_tau_star_time_ns",
                "bisim_classmap_time_ns","bisim_num_states_sum","bisim_num_classes_sum",
                // bdd factory
                "bdd_var_num","bdd_node_count"
        );
    }

    private String perRunRow(long runEndNs) {
        long totalNs = runEndNs - runStartNs;
        long preprocNs = (preprocStartNs > 0 && preprocEndNs > 0)
                ? preprocEndNs - preprocStartNs : 0;
        long synthNs = (synthStartNs > 0 && synthEndNs > 0)
                ? synthEndNs - synthStartNs : 0;
        return String.join(",",
                csv(problem), s(n), s(k), s(repetition), csv(status), s(realizable ? 1 : 0),
                s(totalNs), s(preprocNs), s(synthNs),
                s(totalCoxCalls), s(totalCoxTimeNs), s(maxCoxTimeNs),
                s(coxSourceToTargetNs), s(coxConstrainNs), s(coxRelProdNs), s(coxBadUncontNs),
                s(zIterations), s(totalYIterations), s(totalXIterations),
                s(zTotalTimeNs), s(yTotalTimeNs), s(xTotalTimeNs),
                s(expandYCalls), s(expandYTimeNs),
                s(composeCalls), s(composeTotalTimeNs), s(composeFinalNodes),
                s(bisimBatches), s(bisimTotalTimeNs), s(bisimRefinementTimeNs),
                s(bisimRefinementIters), s(bisimTauStarTimeNs),
                s(bisimClassMapTimeNs), s(bisimNumStatesSum), s(bisimNumClassesSum),
                s(bddFactoryVarNum), s(bddFactoryNodeCount)
        );
    }

    private void flushPerIter() throws IOException {
        Path p = Paths.get(pathPrefix + "_periter.csv");
        boolean writeHeader = !Files.exists(p);
        try (BufferedWriter w = Files.newBufferedWriter(p,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            if (writeHeader) {
                w.write("problem,n,k,repetition,fixpoint,z_idx,y_idx,x_idx,j,i,"
                        + "iter_time_ns,cox_calls_in_iter,body_nodes_after\n");
            }
            StringBuilder sb = new StringBuilder(iterCount * 80);
            String idPrefix = csv(problem) + "," + n + "," + k + "," + repetition + ",";
            for (int r = 0; r < iterCount; r++) {
                sb.append(idPrefix);
                sb.append(iterFixpoint[r]).append(',');
                sb.append(iterZIdx[r]).append(',');
                sb.append(iterYIdx[r]).append(',');
                sb.append(iterXIdx[r]).append(',');
                sb.append(iterJ[r]).append(',');
                sb.append(iterI[r]).append(',');
                sb.append(iterTimeNs[r]).append(',');
                sb.append(iterCoxCalls[r]).append(',');
                sb.append(iterBodyNodes[r]).append('\n');
            }
            w.write(sb.toString());
        }
    }

    private void flushPerCox() throws IOException {
        Path p = Paths.get(pathPrefix + "_percox.csv");
        boolean writeHeader = !Files.exists(p);
        try (BufferedWriter w = Files.newBufferedWriter(p,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            if (writeHeader) {
                w.write("problem,n,k,repetition,cox_id,fixpoint,z_idx,y_idx,x_idx,j,i,"
                        + "time_ns,x_nodes_in,result_nodes,peak_nodes\n");
            }
            StringBuilder sb = new StringBuilder(coxCount * 80);
            String idPrefix = csv(problem) + "," + n + "," + k + "," + repetition + ",";
            for (int r = 0; r < coxCount; r++) {
                sb.append(idPrefix).append(r).append(',');
                sb.append(coxFixpoint[r]).append(',').append(coxZIdx[r]).append(',')
                        .append(coxYIdx[r]).append(',').append(coxXIdx[r]).append(',')
                        .append(coxJ[r]).append(',').append(coxI[r]).append(',')
                        .append(coxTimeNs[r]).append(',').append(coxXNodesIn[r]).append(',')
                        .append(coxResNodes[r]).append(',').append(coxPeakNodes[r]).append('\n');
            }
            w.write(sb.toString());
        }
    }

    // ---- helpers ----
    private static String s(long v)    { return Long.toString(v); }
    private static String s(int v)     { return Integer.toString(v); }
    private static String csv(String s){
        if (s == null) return "";
        if (s.indexOf(',') < 0 && s.indexOf('"') < 0) return s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}