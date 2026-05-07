package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSTools.ac.ic.doc.mtstools.model.CustomSymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlantMonolithic;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.ClassMapInfo;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.WeakBisimulationCalculator;
import net.sf.javabdd.*;
import java.util.*;

/**
 * GR(1) realizability checker based on Piterman's winm nested fixpoint.
 *
 * Extensión con classMap:
 *   En cada iteración de μY, después de calcular el nuevo Y, se expande
 *   con todos los estados s' tales que ∀i. s_i ~Υᵢ s'_i para algún s ∈ Y.
 *
 *   Implementación: AND acumulativo sobre todos los classMaps.
 *   equivAll arranca en Y y en cada subplanta se reemplaza s_i por cualquier
 *   s'_i de la misma clase, manteniendo el contexto de las otras subplantas.
 *
 * Flag de experimento:
 *   USE_BISIM = true  → expansión activa
 *   USE_BISIM = false → baseline sin expansión
 */
public class RealizabilityChecker {

    // =========================================================
    //  FLAG EXPERIMENTAL
    // =========================================================
    private static final boolean USE_BISIM = true;

    private  BDDFactory factory;
    private  Set<String> controllableActions;
    private Set<String> uncontrollableActions;
    private  int[] nextVarSet;
    private  List<BDD> Ji_sys;
    private  List<BDD> Ji_env;
    private  GR1Memory mem;
    private  SymbolicPlant plant;
    private  BDD uncontLabels;
    private  BDD contLabels;
    private  BDD allLabels;
    private BDD winningRegion;
    private BDD winningStates;
    private BDD currentOptimizedTrans;

    private List<ClassMapInfo> classMaps = new ArrayList<>();
    private List<ClassMapInfo> classMapsMutable = null;

    // =========================================================
    //  MÉTRICAS
    // =========================================================
    private long totalNodesProcessed = 0;
    private long maxPeakNodes        = 0;
    private int  totalCoxCalls       = 0;
    private int  zIterations         = 0;
    // Iteraciones de cada punto fijo (acumuladas sobre todas las llamadas)
    private int  totalYIterations    = 0;
    private int  totalXIterations    = 0;

    // Timing buckets (nanoseconds)
    private long expandYTimeNs    = 0;
    private long coxTimeNs        = 0;
    private long fixpointOtherNs  = 0;   // todo lo demás dentro de checkRealizability

    // BDD size tracking — el "tamaño" de Y antes y después de expandir
    private long sumYNodesBeforeExpand = 0;
    private long sumYNodesAfterExpand  = 0;
    private long maxYNodesAfterExpand  = 0;
    private long expandCalls           = 0;

    // Costo por iteración: tamaño de Y al INICIO de cada cox call
    private long sumYNodesAtCoxEntry  = 0;
    private long maxYNodesAtCoxEntry  = 0;


    // =========================================================
    //  CONSTRUCTORES
    // =========================================================

    /** Constructor base — sin bisimulación. */
    public RealizabilityChecker(BDDFactory factory,
                                Set<String> controllableActions,
                                int[] nextVarSet,
                                List<BDD> Ji_sys,
                                List<BDD> Ji_env,
                                SymbolicPlant plant,
                                BDD winningRegion) {
        if(winningRegion == null){
            winningRegion = factory.one();
        }
        this.factory             = factory;
        this.controllableActions = new HashSet<>(controllableActions);
        this.nextVarSet          = nextVarSet;
        this.Ji_sys              = Ji_sys;
        this.Ji_env              = Ji_env;
        this.plant               = plant;
        this.classMaps           = Collections.emptyList();

        Set<String> all = plant.getAllActions();
        uncontrollableActions = new HashSet<>();
        for (String a : all)
            if (!this.controllableActions.contains(a)) uncontrollableActions.add(a);

        int n = Ji_sys.size();
        int m = Ji_env.size();
        this.mem = new GR1Memory(n, m, 50);

        uncontLabels = factory.zero();
        contLabels   = factory.zero();
        for (String label : all) {
            if (controllableActions.contains(label))
                contLabels.orWith(plant.getLabelEncoding(label));
            else
                uncontLabels.orWith(plant.getLabelEncoding(label));
        }
        allLabels     = uncontLabels.or(contLabels);
        this.winningRegion = winningRegion;
    }

    public RealizabilityChecker(BDDFactory factory,
                                Set<String> controllableActions,
                                int[] nextVars, List<BDD> jiSys, List<BDD> jiEnv, SymbolicPlantMonolithic sp, BDD winningRegion, List<ClassMapInfo> classMaps) {
        this(factory, controllableActions, nextVars, jiSys, jiEnv, sp, winningRegion);
        this.classMaps = classMaps;
    }


    private List<ClassMapInfo> getEffectiveClassMaps() {
        return classMapsMutable != null ? classMapsMutable : classMaps;
    }

    private boolean hasBisim() {
        return USE_BISIM && !getEffectiveClassMaps().isEmpty();
    }

    // =========================================================
    //  EXPANSIÓN DE Y
    // =========================================================

    /**
     * Expande Y con todos los estados s' tales que ∀i. s_i ~Υᵢ s'_i
     * para algún s ∈ Y.
     *
     * equivAll arranca en Y y en cada subplanta reemplaza s_i por
     * cualquier s'_i de la misma clase, manteniendo el contexto de
     * las otras subplantas fijo via el AND acumulativo.
     */
    private BDD expandY(BDD Y) {
        if (!hasBisim()) return Y.id();
        long t0 = System.nanoTime();
        long nodesBefore = Y.nodeCount();

        BDD Y_expanded = Y.id();

        for (ClassMapInfo cm : getEffectiveClassMaps()) {
            BDD newStates;

            int[] cmProfile = cm.classMap.varProfile();
            boolean hasStateVars = false;
            for (int v : cm.currentVars) {
                if (v < cmProfile.length && cmProfile[v] > 0) {
                    hasStateVars = true;
                    break;
                }
            }

            if (!hasStateVars) {
                // Una sola clase: todos los estados de esta subplanta son equivalentes.
                // Existencializar las vars de esta subplanta de Y, manteniendo
                // el contexto (otras subplantas + vars de fórmula) fijo.
                // effectiveStates tiene soporte solo sobre currentVars,
                // así el AND preserva los valores de goal y otras subplantas.
                BDD rest = Y.exist(cm.currentVarsCube);
                newStates = rest.and(cm.effectiveStates);
                rest.free();
            } else {
                // Caso general: expansión por classMap.
                // 1. Qué clases aparecen en Y para esta subplanta
                BDD classesInY = Y.relprod(cm.classMap, cm.currentVarsCube);
                // 2. Todos los estados de esas clases
                BDD expanded = classesInY.relprod(cm.classMap, cm.classBitsCube);
                classesInY.free();
                // 3. Combinar con el contexto (otras subplantas + goal) de Y
                BDD rest = Y.exist(cm.currentVarsCube);
                newStates = rest.and(expanded);
                rest.free();
                expanded.free();
            }

            BDD newY = Y_expanded.or(newStates);
            newStates.free();
            Y_expanded.free();
            Y_expanded = newY;
        }

        long nodesAfter = Y_expanded.nodeCount();
        expandCalls++;
        sumYNodesBeforeExpand += nodesBefore;
        sumYNodesAfterExpand  += nodesAfter;
        if (nodesAfter > maxYNodesAfterExpand) maxYNodesAfterExpand = nodesAfter;

        expandYTimeNs += System.nanoTime() - t0;
        return Y_expanded;
    }

    // =========================================================
    //  COX
    // =========================================================

    public BDD cox(BDD X) {
        long t0 = System.nanoTime();
        long xNodes = X.nodeCount();

        totalCoxCalls++;
        sumYNodesAtCoxEntry += xNodes;
        if (xNodes > maxYNodesAtCoxEntry) maxYNodesAtCoxEntry = xNodes;

        BDD result = limitedCox(X, this.winningRegion);

        coxTimeNs += System.nanoTime() - t0;
        return result;
    }

    public BDD limitedCox(BDD X, BDD limitSources) {

        BDD Xnext = plant.sourceToTarget(X);

        BDD constrainedTrans  = this.currentOptimizedTrans.constrain(limitSources);

        BDD toX               = constrainedTrans.and(Xnext);
        BDD canReachX         = plant.sourceStates(toX);
        BDD controlCandidates = canReachX.and(limitSources);

        BDD badUncont         = constrainedTrans.and(uncontLabels);
        badUncont.andWith(Xnext.not());
        BDD badUncontSrc      = plant.sourceStates(badUncont);
        BDD badUncontInLimit  = badUncontSrc.and(limitSources);

        BDD result = controlCandidates.and(badUncontInLimit.not());

        long currentNodes = X.nodeCount() + constrainedTrans.nodeCount();
        if (currentNodes > maxPeakNodes) maxPeakNodes = currentNodes;
        totalNodesProcessed += currentNodes;

        Xnext.free();
        constrainedTrans.free();
        toX.free();
        canReachX.free();
        controlCandidates.free();
        badUncont.free();
        badUncontSrc.free();
        badUncontInLimit.free();

        return result;
    }

    // =========================================================
    //  CHECK REALIZABILITY
    // =========================================================

    public boolean checkRealizability(BDD initialStates) {
        int n = Ji_sys.size();
        int m = Ji_env.size();

        mem.x_mem       = new BDD[n][50][Math.max(m, 1)];
        mem.y_mem       = new BDD[n][50];
        mem.z_mem       = new BDD[n];
        mem.z_fixpoints = new ArrayList<>();

        BDD originalTrans   = plant.getComposedTransitions();
        BDD simplifiedTrans = originalTrans.constrain(this.winningRegion);
        this.currentOptimizedTrans = simplifiedTrans;
        System.out.println("[DIAG] currentOptimizedTrans nodes: " + currentOptimizedTrans.nodeCount());
        System.out.println("[DIAG] winningRegion nodes:         " + winningRegion.nodeCount());
        System.out.println("[DIAG] originalTrans nodes:         " + originalTrans.nodeCount());
        System.out.println("[DIAG] factory.varNum():            " + factory.varNum());

        List<BDD> notJiEnv = new ArrayList<>(m);
        for (BDD ji : Ji_env) notJiEnv.add(ji.not());

        BDD z = factory.one();
        zIterations = 0;

        while (true) {
            zIterations++;
            BDD z_old = z.id();
            BDD newZ  = factory.one();
            BDD coxZ  = cox(z);

            for (int j = 0; j < n; j++) {
                int cy    = 0;
                BDD y     = factory.zero();
                BDD y_old = factory.zero();

                while (true) {
                    // cox opera sobre Y (posiblemente expandido del paso anterior)
                    BDD part1 = Ji_sys.get(j).and(coxZ);
                    BDD coxY  = cox(y);
                    BDD start = part1.or(coxY);
                    part1.free();
                    coxY.free();

                    y = factory.zero();

                    if (m == 0) {
                        y = start.id();
                    } else {
                        for (int i = 0; i < m; i++) {
                            BDD x          = z.id();
                            int xIteration = 0;

                            while (true) {
                                xIteration++;
                                BDD x_old = x.id();

                                BDD coxX  = cox(x);
                                BDD rhs   = notJiEnv.get(i).and(coxX);
                                coxX.free();
                                BDD x_new = rhs.or(start);
                                rhs.free();
                                x = x_new;

                                if (x.equals(x_old)) {
                                    totalXIterations += xIteration;
                                    x_old.free();
                                    break;
                                }
                                if (xIteration > 1000) {
                                    System.err.println("WARNING: νX no converge j="
                                            + j + " i=" + i);
                                    x_old.free();
                                    break;
                                }
                                x_old.free();
                            }

                            if (cy >= mem.x_mem[j].length)
                                mem.x_mem = GR1Memory.extendX(mem.x_mem, cy + 10);
                            if (mem.x_mem[j][cy] == null)
                                mem.x_mem[j][cy] = new BDD[m];
                            if (mem.x_mem[j][cy][i] != null)
                                mem.x_mem[j][cy][i].free();
                            mem.x_mem[j][cy][i] = x.id();

                            BDD y_new = y.or(x);
                            y.free();
                            y = y_new;
                            x.free();
                        }
                    }

                    if (cy >= mem.y_mem[j].length)
                        mem.y_mem = GR1Memory.extendY(mem.y_mem, cy + 10);
                    if (mem.y_mem[j][cy] != null) mem.y_mem[j][cy].free();
                    mem.y_mem[j][cy] = y.id();

                    start.free();
                    cy++;

                    // Convergencia sobre Y sin expandir — criterio correcto
                    // del punto fijo μY. La expansión no cambia el resultado
                    // final, solo pasa más estados a cox en la próxima iter.
                    if (y.equals(y_old)) {
                        totalYIterations += cy;
                        y_old.free();
                        break;
                    }
                    if (cy > 1000) {
                        System.err.println("WARNING: μY no converge j=" + j);
                        y_old.free();
                        break;
                    }
                    y_old.free();
                    y_old = y.id();

                    // Expandir Y para la próxima llamada a cox —
                    // los estados equivalentes entran en la siguiente iteración
                    // sin necesitar un paso extra de cox cada uno.
                    if (hasBisim()) {
                        BDD y_expanded = expandY(y);
                        y.free();
                        y = y_expanded;
                    }
                }

                BDD newZ_tmp = newZ.and(y);
                newZ.free();
                newZ = newZ_tmp;

                if (mem.z_mem[j] != null) mem.z_mem[j].free();
                mem.z_mem[j] = newZ.id();
                mem.r_max[j] = cy - 1;
                y.free();
            }

            coxZ.free();
            z = newZ.id();
            mem.z_fixpoints.add(z.id());
            newZ.free();

            if (z.equals(z_old)) {
                z_old.free();
                System.out.println("νZ convergió en " + zIterations + " iteraciones");
                break;
            }
            if (zIterations > 100) {
                System.err.println("WARNING: νZ no converge");
                z_old.free();
                break;
            }
            z_old.free();
        }

        winningStates = z.id();

        BDD initAndNotZ = initialStates.and(winningStates.not());
        boolean realizable = initAndNotZ.isZero();
        initAndNotZ.free();
        return realizable;
    }

    // =========================================================
    //  MÉTRICAS Y GETTERS
    // =========================================================

    public void printPerformanceMetrics() {
        boolean bisimActive = hasBisim();
        System.out.println("\n===== PERFORMANCE REPORT =====");
        System.out.printf( "Modo bisim:             %s%n",
                bisimActive ? "ACTIVA (classMap)" : "DESACTIVADA");
        System.out.println("Iteraciones νZ:         " + zIterations);
        System.out.println("Iteraciones μY (total): " + totalYIterations);
        System.out.println("Iteraciones νX (total): " + totalXIterations);
        System.out.println("Llamadas totales a COX: " + totalCoxCalls);
        System.out.println("Peak Nodes:             " + maxPeakNodes);
        System.out.println("Nodos procesados:       " + totalNodesProcessed);
        System.out.println("==============================\n");


        long total = expandYTimeNs + coxTimeNs + fixpointOtherNs;
        System.out.println("\n===== TIMING BREAKDOWN =====");
        System.out.printf("Total tracked:        %.2f s%n", total / 1e9);
        System.out.printf("  expandY:            %.2f s  (%.1f%%)%n",
                expandYTimeNs / 1e9, 100.0 * expandYTimeNs / total);
        System.out.printf("  cox:                %.2f s  (%.1f%%)%n",
                coxTimeNs / 1e9, 100.0 * coxTimeNs / total);
        System.out.printf("  otros:              %.2f s  (%.1f%%)%n",
                fixpointOtherNs / 1e9, 100.0 * fixpointOtherNs / total);

        if (expandCalls > 0) {
            System.out.println("\n----- EXPANDY -----");
            System.out.printf("Llamadas:             %d%n", expandCalls);
            System.out.printf("Tiempo promedio:      %.2f ms%n", expandYTimeNs / 1e6 / expandCalls);
            System.out.printf("Nodos Y antes (avg):  %d%n", sumYNodesBeforeExpand / expandCalls);
            System.out.printf("Nodos Y después (avg):%d%n", sumYNodesAfterExpand / expandCalls);
            System.out.printf("Inflación promedio:   %.2fx%n",
                    (double) sumYNodesAfterExpand / Math.max(sumYNodesBeforeExpand, 1));
            System.out.printf("Nodos Y después (max):%d%n", maxYNodesAfterExpand);
        }

        if (totalCoxCalls > 0) {
            System.out.println("\n----- COX -----");
            System.out.printf("Llamadas:             %d%n", totalCoxCalls);
            System.out.printf("Tiempo promedio:      %.2f ms%n", coxTimeNs / 1e6 / totalCoxCalls);
            System.out.printf("Nodos X entrada (avg):%d%n", sumYNodesAtCoxEntry / totalCoxCalls);
            System.out.printf("Nodos X entrada (max):%d%n", maxYNodesAtCoxEntry);
        }
        System.out.println("============================\n");
    }

    public BDD getZ()         { return winningStates; }
    public GR1Memory getMem() { return mem; }
}