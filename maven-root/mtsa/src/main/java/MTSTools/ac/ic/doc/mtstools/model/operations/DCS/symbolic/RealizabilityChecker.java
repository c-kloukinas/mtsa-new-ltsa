package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSTools.ac.ic.doc.mtstools.model.CustomSymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlantMonolithic;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.WeakBisimulationCalculator;
import net.sf.javabdd.*;
import java.util.*;

/**
 * GR(1) realizability checker based on Piterman's winm nested fixpoint.
 *
 * Extensión con classMap (sin mirrorVars ni replace):
 *   Cada subplanta i tiene un classMap_i(s_i, classBits_i).
 *   La expansión de X en cox() usa dos relprod por subplanta:
 *
 *     clasesEnX_i  = classMap_i.relprod(X_expanded, currentVarsCube_i)
 *     X_expanded  |= classMap_i.relprod(clasesEnX_i, classBitsCube_i)
 *
 *   No requiere replace() — relprod sobre classBits pequeños y contiguos.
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

    private final BDDFactory factory;
    private final Set<String> controllableActions;
    private final Set<String> uncontrollableActions;
    private final int[] nextVarSet;
    private final List<BDD> Ji_sys;
    private final List<BDD> Ji_env;
    private final GR1Memory mem;
    private final SymbolicPlant plant;
    private final BDD uncontLabels;
    private final BDD contLabels;
    private final BDD allLabels;
    private BDD winningRegion;
    private BDD winningStates;
    private BDD currentOptimizedTrans;

    // ClassMaps de las subplantas — vacío si no hay bisim
    private final List<WeakBisimulationCalculator.ClassMapInfo> classMaps;

    // Campo mutable para cuando se pasan por constructor con bisim
    private List<WeakBisimulationCalculator.ClassMapInfo> classMapsMutable = null;

    // =========================================================
    //  MÉTRICAS
    // =========================================================
    private long totalNodesProcessed = 0;
    private long maxPeakNodes        = 0;
    private int  totalCoxCalls       = 0;
    private int  bisimCoxCalls       = 0;
    private int  zIterations         = 0;

    // =========================================================
    //  CONSTRUCTORES
    // =========================================================

    /** Constructor base — sin bisimulación. */
    public RealizabilityChecker(BDDFactory factory,
                                Set<String> controllableActions,
                                int[] nextVarSet,
                                List<BDD> Ji_sys,
                                List<BDD> Ji_env,
                                SymbolicPlant plant) {
        this.factory              = factory;
        this.controllableActions  = new HashSet<>(controllableActions);
        this.nextVarSet           = nextVarSet;
        this.Ji_sys               = Ji_sys;
        this.Ji_env               = Ji_env;
        this.plant                = plant;
        this.classMaps            = Collections.emptyList();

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
        winningRegion = factory.one();
    }

    /** Constructor con winningRegion — sin bisimulación (SymbolicPlantMonolithic). */
    public RealizabilityChecker(BDDFactory factory,
                                Set<String> controllableActions,
                                int[] nextVars,
                                List<BDD> jiSys,
                                List<BDD> jiEnv,
                                SymbolicPlantMonolithic sp,
                                BDD winningRegion) {
        this(factory, controllableActions, nextVars, jiSys, jiEnv, sp);
        this.winningRegion = winningRegion != null ? winningRegion.id() : factory.one();
    }

    /** Constructor con winningRegion — sin bisimulación (CustomSymbolicPlant). */
    public RealizabilityChecker(BDDFactory factory,
                                Set<String> controllableActions,
                                int[] nextStateVars,
                                List<BDD> jiSys,
                                List<BDD> jiEnv,
                                CustomSymbolicPlant subPlant,
                                BDD winningRegion) {
        this(factory, controllableActions, nextStateVars, jiSys, jiEnv, subPlant);
        this.winningRegion = winningRegion != null ? winningRegion.id() : factory.one();
    }

    /**
     * Constructor principal — con lista de ClassMapInfo.
     *
     * @param classMaps una ClassMapInfo por subplanta procesada compositionally.
     */
    public RealizabilityChecker(BDDFactory factory,
                                Set<String> controllableActions,
                                int[] nextVars,
                                List<BDD> jiSys,
                                List<BDD> jiEnv,
                                SymbolicPlantMonolithic sp,
                                BDD winningRegion,
                                List<WeakBisimulationCalculator.ClassMapInfo> classMaps) {
        this(factory, controllableActions, nextVars, jiSys, jiEnv, sp, winningRegion);
        this.classMapsMutable = classMaps;
    }

    private List<WeakBisimulationCalculator.ClassMapInfo> getEffectiveClassMaps() {
        return classMapsMutable != null ? classMapsMutable : classMaps;
    }

    private boolean hasBisim() {
        return !getEffectiveClassMaps().isEmpty();
    }

    // =========================================================
    //  COX
    // =========================================================

    /**
     * Controllable predecessor con expansión por classMap.
     *
     * Para cada subplanta i:
     *   1. clasesEnX_i = classMap_i.relprod(X_expanded, currentVarsCube_i)
     *      — qué clases de i están representadas en X_expanded
     *   2. X_expanded |= classMap_i.relprod(clasesEnX_i, classBitsCube_i)
     *      — agregar todos los estados cuya clase_i está en clasesEnX_i
     *
     * Dos relprod por subplanta, sin replace(). Las classBits son pocas
     * (ceil(log2(numEstados))) y contiguas — operaciones baratas.
     */
    public BDD cox(BDD X) {
        totalCoxCalls++;

        if (!USE_BISIM || !hasBisim()) {
            return limitedCox(X, this.winningRegion);
        }

        bisimCoxCalls++;

        BDD X_expanded = X.id();
        for (WeakBisimulationCalculator.ClassMapInfo cm : getEffectiveClassMaps()) {
            // Paso 1: qué clases de esta subplanta están en X_expanded
            BDD clasesEnX = cm.classMap.relprod(X_expanded, cm.currentVarsCube);
            // Paso 2: todos los estados de esas clases
            BDD equivalentes = cm.classMap.relprod(clasesEnX, cm.classBitsCube);
            clasesEnX.free();
            X_expanded = X_expanded.orWith(equivalentes);
        }

        BDD result = limitedCox(X_expanded, this.winningRegion);
        X_expanded.free();
        return result;
    }

    public BDD limitedCox(BDD X, BDD limitSources) {
        BDD Xnext = plant.sourceToTarget(X);

        BDD constrainedTrans  = plant.getComposedTransitions().id();

        BDD toX               = constrainedTrans.and(Xnext);
        BDD canReachX         = plant.sourceStates(toX);
        BDD controlCandidates = canReachX.and(limitSources);

        BDD badUncont         = constrainedTrans.and(uncontLabels);
        badUncont.andWith(Xnext.not());
        BDD badUncontSrc      = plant.sourceStates(badUncont);

        BDD result = controlCandidates.and(badUncontSrc.not());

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
        BDD simplifiedTrans = originalTrans.id();
        this.currentOptimizedTrans = simplifiedTrans;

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
                int cy = 0;
                BDD y  = factory.zero();

                while (true) {
                    BDD y_old = y;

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

                                if (x.equals(x_old)) { x_old.free(); break; }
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

                    if (y.equals(y_old)) { y_old.free(); break; }
                    if (cy > 1000) {
                        System.err.println("WARNING: μY no converge j=" + j);
                        y_old.free();
                        break;
                    }
                    y_old.free();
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
        boolean bisimActive = USE_BISIM && hasBisim();
        System.out.println("\n===== PERFORMANCE REPORT =====");
        System.out.printf( "Modo bisim:             %s%n",
                bisimActive ? "ACTIVA (classMap)" : "DESACTIVADA");
        System.out.println("Iteraciones νZ:         " + zIterations);
        System.out.println("Llamadas totales a COX: " + totalCoxCalls);
        if (bisimActive) {
            System.out.println("  → con expansión bisim:" + bisimCoxCalls);
            System.out.println("  → sin expansión:      "
                    + (totalCoxCalls - bisimCoxCalls));
            System.out.println("  → subplantas activas: "
                    + getEffectiveClassMaps().size());
        }
        System.out.println("Peak Nodes:             " + maxPeakNodes);
        System.out.println("Nodos procesados:       " + totalNodesProcessed);
        System.out.println("==============================\n");
    }

    public BDD getZ()         { return winningStates; }
    public GR1Memory getMem() { return mem; }
}