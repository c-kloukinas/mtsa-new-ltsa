package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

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

    /**
     * Strict controllable predecessor:
     * Returns the set of current states from which the system can force a transition into X
     * according to the strict semantics: all uncontrollable transitions from s0 must go into X.
     */
//    public BDD cox(BDD X) {
//        return limitedCox(X, this.winningRegion); // Replace with your actual default
//    }
    public BDD cox(BDD X) {
        // --- 1. Ejecución SIN FILTRO (Llamada con factory.one()) ---
        BDD universe = factory.one();
        long tSinStart = System.nanoTime();
        BDD resultSin = limitedCox(X, universe);
        long tSinEnd = System.nanoTime();
        universe.free();

        // --- 2. Ejecución CON FILTRO (Llamada con winningRegion) ---
        long tConStart = System.nanoTime();
        BDD resultCon = limitedCox(X, this.winningRegion);
        long tConEnd = System.nanoTime();

        // --- 3. AUDITORÍA DE RENDIMIENTO ---
        // Solo auditamos si el filtro realmente contiene información (no es 'one')
        if (!this.winningRegion.isOne()) {
            double msSin = (tSinEnd - tSinStart) / 1000000.0;
            double msCon = (tConEnd - tConStart) / 1000000.0;
            double ahorro = (msSin > 0) ? ((msSin - msCon) / msSin) * 100 : 0;

            // Medimos la "potencia" del filtro en términos de estados eliminados
            // Usamos support() del resultado sin filtro para que la métrica sea justa
            BDD support = plant.getComposedTransitions().support();
            BDD stateCube = support;
            double statesSin = resultSin.satCount(stateCube);
            double statesCon = resultCon.satCount(stateCube);
            stateCube.free();

            System.out.println(String.format(
                    "[Cox Exp] Estados: %.0f -> %.0f | Tiempo: %.4f ms -> %.4f ms | Ganancia: %.1f%%",
                    statesSin, statesCon, msSin, msCon, ahorro
            ));
        }

        // Liberamos el resultado que no vamos a usar para la síntesis real
        resultSin.free();

        // Retornamos el resultado filtrado para que el algoritmo progrese
        return resultCon;
    }
    public BDD limitedCox(BDD X, BDD limitSources) {
        // 1. Shift X to next-state vars
        BDD Xnext = plant.sourceToTarget(X);

        // All transitions that go into X
        BDD transToX = plant.getComposedTransitions().and(Xnext);

        // this would be the optimization because I want to limit transitions
        // just for source's states cointained in limitSources
        BDD originalTrans = plant.getComposedTransitions().and(Xnext);

    // Aplicamos el filtro
        BDD filteredTrans = originalTrans.and(limitSources);
        transToX = transToX.and(limitSources);

        // ---------- Uncontrollable transitions ----------
        // uncontrollable transitions = T ∧ uncontrollable label
        BDD uncontTrans = plant.getComposedTransitions().and(uncontLabels);

        // uncontrollable transitions that escape X
        BDD badUncont = uncontTrans.and(Xnext.not());

        // Source states of bad uncontrollable transitions
        BDD badUncontSrc = plant.sourceStates(badUncont);
        BDD safeStates = badUncontSrc.not();

        // ---------- Combine legal predecessors ----------
        BDD goodPre = transToX.and(safeStates);

        // Existentially remove label and next-state variables
        BDD result = plant.sourceStates(goodPre);

        // Free
        Xnext.free();
        transToX.free();
        uncontTrans.free();
        badUncont.free();
        badUncontSrc.free();
        safeStates.free();
        goodPre.free();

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
