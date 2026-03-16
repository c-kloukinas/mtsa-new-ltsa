package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSTools.ac.ic.doc.mtstools.model.CustomSymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlantMonolithic;
import net.sf.javabdd.*;
import java.util.*;


/**
 * GR(1) realizability checker based on Piterman's winm nested fixpoint.
 * Requires:
 *  - factory
 *  - transByAction (Map<String,BDD>) for each composed action TR(x,x')
 *  - controllableActions (Set<String>)
 *  - nextVarSet (BDDVarSet)
 *  - Ji_sys (List<BDD>)  // system justice sets (Ji(j,2) in TLV)
 *  - Ji_env (List<BDD>)  // environment justice sets (Ji(i,1) in TLV)
 */
public class RealizabilityChecker {
    private final BDDFactory factory;
    private final Set<String> controllableActions;
    private final Set<String> uncontrollableActions;
    private final int[] nextVarSet;
    private final List<BDD> Ji_sys; // system justice (index j: 0..n-1)
    private final List<BDD> Ji_env; // env justice (index i: 0..m-1)
    private final GR1Memory mem;    // will allocate dynamically
    private final SymbolicPlant plant; // optional reference if you need components
    private final BDD uncontLabels;
    private final BDD contLabels;
    private final BDD allLabels;
    private BDD winningRegion;
    private BDD winningStates;
    private int coxCallCount = 0;
    private BDD currentOptimizedTrans;

    // performance metrics
    private long totalNodesProcessed = 0;
    private long maxPeakNodes = 0;
    private long totalConstrainTimeNs = 0;
    private int totalCoxCalls = 0;

    public RealizabilityChecker(BDDFactory factory,
                                Set<String> controllableActions,
                                int[] nextVarSet,
                                List<BDD> Ji_sys,
                                List<BDD> Ji_env,
                                SymbolicPlant plant) {
        this.factory = factory;
        this.controllableActions = new HashSet<>(controllableActions);
        this.nextVarSet = nextVarSet;
        this.Ji_sys = Ji_sys;
        this.Ji_env = Ji_env;
        this.plant = plant;

        // compute uncontrollable set as complement of keys of transByAction if not provided
        Set<String> all = plant.getAllActions();
        uncontrollableActions = new HashSet<>();
        for (String a : all) if (!this.controllableActions.contains(a)) uncontrollableActions.add(a);

        // initial memory sizes
        int n = Ji_sys.size();
        int m = Ji_env.size();
        this.mem = new GR1Memory(n, m, 50);

        uncontLabels = factory.zero();
        contLabels = factory.zero();
        for (String label : all) {
            if(controllableActions.contains(label)){
                contLabels.orWith(plant.getLabelEncoding(label));
            }else{
                uncontLabels.orWith(plant.getLabelEncoding(label));
            }
        }
        allLabels = uncontLabels.or(contLabels);
        winningRegion = factory.one();
    }

    public RealizabilityChecker(BDDFactory factory, Set<String> controllableActions, int[] nextVars, List<BDD> jiSys, List<BDD> jiEnv, SymbolicPlantMonolithic sp, BDD winningRegion) {
        // Llamamos al constructor original que no tiene winningRegion
        this(factory, controllableActions, nextVars, jiSys, jiEnv, sp);

        // Inicializamos el nuevo parámetro
        // Usamos .id() para tener nuestra propia referencia y no depender de cambios externos
        this.winningRegion = winningRegion != null ? winningRegion.id() : factory.one();
    }

    public RealizabilityChecker(BDDFactory factory, Set<String> controllableActions, int[] nextStateVars, List<BDD> jiSys, List<BDD> jiEnv, CustomSymbolicPlant subPlant, BDD winningRegion) {
        // 1. Reutilizamos el constructor principal para inicializar alfabetos y memoria
        this(factory, controllableActions, nextStateVars, jiSys, jiEnv, subPlant);

        // 2. Inicializamos el filtro de estados permitidos
        // Si initialConstraint es null, el universo es 'factory.one()'
        this.winningRegion = (winningRegion != null) ? winningRegion.id() : factory.one();
    }


    /**
     * Strict controllable predecessor:
     * Returns the set of current states from which the system can force a transition into X
     * according to the strict semantics: all uncontrollable transitions from s0 must go into X.
     */
//    public BDD cox(BDD X) {
//        return limitedCox(X, this.winningRegion); // Replace with your actual default
//    }
    public BDD cox(BDD X) {
        BDD resultCon = limitedCox(X, this.winningRegion);
                // Retornamos el resultado filtrado para que el algoritmo progrese
        return resultCon;
    }
    public void printPerformanceMetrics() {
        System.out.println("\n===== PERFORMANCE REPORT =====");
        System.out.println("Llamadas totales a COX: " + totalCoxCalls);
        System.out.println("Peak Nodes (Explosión máx): " + maxPeakNodes);
        System.out.println("Nodos totales procesados: " + totalNodesProcessed);
        System.out.println("==============================\n");
    }
    public BDD limitedCox(BDD X, BDD limitSources) {

        totalCoxCalls++;
        // Medir el tamaño de los operandos antes de la operación crítica
        long currentNodes = X.nodeCount() + this.currentOptimizedTrans.nodeCount();
        if (currentNodes > maxPeakNodes) maxPeakNodes = currentNodes;
        totalNodesProcessed += currentNodes;

        BDD Xnext = plant.sourceToTarget(X);

        // 1. Usamos la planta que ya fue simplificada en checkRealizability
        // En lugar de: plant.getComposedTransitions().constrain(limitSources)
        BDD trans = this.currentOptimizedTrans;

        // 2. Pre-imagen controlable
        BDD toX = trans.and(Xnext);
        BDD canReachX = plant.sourceStates(toX);

        // 3. Pre-imagen incontrolable (Seguridad)
        BDD badUncont = trans.and(uncontLabels);
        badUncont.andWith(Xnext.not());
        BDD badUncontSrc = plant.sourceStates(badUncont);

        // 4. Filtrar resultado final con el conocimiento previo
        BDD result = limitSources.and(canReachX);
        result.andWith(badUncontSrc.not());

        // Limpieza de temporales
        Xnext.free();
        toX.free();
        canReachX.free();
        badUncont.free();
        badUncontSrc.free();

        return result;
    }



    public boolean checkRealizability(BDD initialStates) {
        int n = Ji_sys.size();
        int m = Ji_env.size();

        // Inicializar memoria: [j][r][i]
        mem.x_mem = new BDD[n][50][Math.max(m, 1)];
        mem.y_mem = new BDD[n][50];
        mem.z_mem = new BDD[n];
        mem.z_fixpoints = new ArrayList<>();

        // Hacemos el constrain una sola vez. Esto reduce los nodos de la planta
        // para todas las llamadas subsiguientes a limitedCox.
        BDD originalTrans = plant.getComposedTransitions();
        BDD simplifiedTrans = originalTrans.constrain(this.winningRegion);
        this.currentOptimizedTrans = simplifiedTrans;

        // Precomputar ¬Ji_env
        List<BDD> notJiEnv = new ArrayList<>(m);
        for (BDD ji : Ji_env) {
            notJiEnv.add(ji.not());
        }

        BDD z = factory.one();   // ν Z
        int zIteration = 0;

        while (true) {
            zIteration++;
            BDD z_old = z.id();

            BDD newZ = factory.one();
            BDD coxZ = cox(z);

            for (int j = 0; j < n; j++) {
                int cy = 0;  // contador de capas Y
                BDD y = factory.zero();  // μ Y

                while (true) {
                    BDD y_old = y;

                    // start = (Ji_sys[j] ∧ ◊z) ∨ ◊y
                    BDD part1 = Ji_sys.get(j).and(coxZ);
                    BDD coxY = cox(y);
                    BDD start = part1.or(coxY);
                    part1.free();
                    coxY.free();

                    // Reiniciar y para esta iteración
                    y = factory.zero();

                    // Si no hay asunciones, Y = start
                    if (m == 0) {
                        y = start.id();
                    } else {
                        // Calcular X_i para cada asunción
                        for (int i = 0; i < m; i++) {
                            BDD x = z.id();   // ν X_i
                            int xIteration = 0;

                            while (true) {
                                xIteration++;
                                if (xIteration > 1000) {
                                    System.err.println("WARNING: νX no converge para j=" + j + ", i=" + i);
                                    break;
                                }

                                BDD x_old = x.id();

                                // X_new = start ∨ (¬J_i^e ∧ ◊X)
                                BDD coxX = cox(x);
                                BDD rhs = notJiEnv.get(i).and(coxX);
                                coxX.free();

                                BDD x_new = rhs.or(start);
                                rhs.free();
                                x = x_new;

                                if (x.equals(x_old)) {
                                    x_old.free();
                                    break;
                                }
                                if (xIteration > 1000) {
                                    System.err.println(
                                            "WARNING: νX no converge para j=" + j + ", i=" + i
                                    );
                                    break;
                                }
                                x_old.free();
                            }

                            // Guardar X
                            if (cy >= mem.x_mem[j].length) {
                                mem.x_mem = GR1Memory.extendX(mem.x_mem, cy + 10);
                            }
                            if (mem.x_mem[j][cy] == null) {
                                mem.x_mem[j][cy] = new BDD[m];
                            }
                            if (mem.x_mem[j][cy][i] != null) {
                                mem.x_mem[j][cy][i].free();
                            }
                            mem.x_mem[j][cy][i] = x.id();

                            // Y = ⋁ X_i
                            BDD y_new = y.or(x);
                            y.free();
                            y = y_new;
                            x.free();
                        }
                    }

                    // Guardar Y[j][cy]
                    if (cy >= mem.y_mem[j].length) {
                        mem.y_mem = GR1Memory.extendY(mem.y_mem, cy + 10);
                    }
                    if (mem.y_mem[j][cy] != null) {
                        mem.y_mem[j][cy].free();
                    }
                    mem.y_mem[j][cy] = y.id();

                    start.free();
                    cy++;

                    // Verificar convergencia de μY
                    if (y.equals(y_old)) {
                        y_old.free();
                        break;
                    }

                    if (cy > 1000) {
                        System.err.println("WARNING: μY no converge para j=" + j + " después de " + cy + " iteraciones");
                        y_old.free();
                        break;
                    }

                    y_old.free();
                }

                // Acumular en newZ: newZ = ⋀_j Y_j
                BDD newZ_tmp = newZ.and(y);
                newZ.free();
                newZ = newZ_tmp;

                // Guardar Z[j] (para estructura cíclica)
                if (mem.z_mem[j] != null) {
                    mem.z_mem[j].free();
                }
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
                System.out.println("νZ convergió en " + zIteration + " iteraciones");
                break;
            }

            if (zIteration > 100) {
                System.err.println("WARNING: νZ no converge");
                z_old.free();
                break;
            }

            z_old.free();
        }

        winningStates = z.id();

        // Verificar realizabilidad
        BDD initAndNotZ = initialStates.and(winningStates.not());
        boolean realizable = initAndNotZ.isZero();
        initAndNotZ.free();
        return realizable;
    }

    public BDD getZ() { return winningStates; }
    public GR1Memory getMem() { return mem; }
}
