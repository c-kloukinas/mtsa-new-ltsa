package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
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

    public RealizabilityChecker(BDDFactory factory,
                                Set<String> controllableActions,
                                int[] nextVarSet,
                                List<BDD> Ji_sys,
                                List<BDD> Ji_env,
                                SymbolicPlant plant) {
        this.factory = factory;
        this.controllableActions = new HashSet<>(controllableActions);

        // compute uncontrollable set as complement of keys of transByAction if not provided
        Set<String> all = plant.getAllActions();
        Set<String> unctrl = new HashSet<>();
        for (String a : all) if (!this.controllableActions.contains(a)) unctrl.add(a);
        this.uncontrollableActions = unctrl;
        this.nextVarSet = nextVarSet;
        this.Ji_sys = Ji_sys;
        this.Ji_env = Ji_env;
        this.plant = plant;

        // initial memory sizes
        int n = Ji_sys.size();
        int m = Ji_env.size();
        this.mem = new GR1Memory(n, m, 50);
    }

    private BDD shiftToNext(BDD X) {
        // Build a variable pairing: currentVar -> nextVar
        BDDPairing pair = factory.makePair();

        // For each component, map current state variable to its corresponding next variable
        for (SymbolicPlant.SymbolicComponent c : plant.getComponents()) {
            int[] s = c.getStateVars();       // current variables indices
            int[] ns = c.getNextStateVars();  // next variables indices
            for (int k = 0; k < s.length; k++) {
                pair.set(s[k], ns[k]);        // map x_i -> x'_i
            }
        }

        // Apply the renaming
        BDD res = X.replace(pair);
//        pair.free();  // free pairing resources if needed
        return res;
    }

    // helper: existential quantify next vars
    private BDD existNext(BDD b) {
        BDD result = b.id();  // make a copy because we’ll mutate it
        for (int var : plant.getComponents().get(0).labelVars) {  // assume this array holds the indices of “next” variables
            BDD tmp = result.exist(factory.ithVar(var));
            result.free();
            result = tmp;
        }
        for (int var : nextVarSet) {  // assume this array holds the indices of “next” variables
            BDD tmp = result.exist(factory.ithVar(var));
            result.free();
            result = tmp;
        }
        return result;
    }



    /**
     * Strict controllable predecessor:
     * Returns the set of current states from which the system can force a transition into X
     * according to the strict semantics: all uncontrollable transitions from s0 must go into X.
     */
    public BDD cox(BDD X) {

        // 1. Shift X to next-state vars
        BDD Xnext = shiftToNext(X);

        // All transitions that go into X
        BDD transToX = plant.getComposedTransitions().and(Xnext);

        // ---------- Uncontrollable transitions ----------
        // Compute BDD for (label ∈ uncontrollableCodes)
        BDD uncontLabelBDD = encodeUncontrollableLabels();

        // uncontrollable transitions = T ∧ uncontrollable label
        BDD uncontTrans = plant.getComposedTransitions().and(uncontLabelBDD);

        // uncontrollable transitions that escape X
        BDD badUncont = uncontTrans.and(Xnext.not());

        // Source states of bad uncontrollable transitions
        BDD badUncontSrc = existNext(badUncont);
        BDD safeStates = badUncontSrc.not();

        // ---------- Combine legal predecessors ----------

        BDD goodPre = transToX.and(safeStates);

        // Existentially remove label and next-state variables
        BDD result = existNext(goodPre);

        // Free
        Xnext.free();
        transToX.free();
        uncontLabelBDD.free();
        uncontTrans.free();
        badUncont.free();
        badUncontSrc.free();
        safeStates.free();
        goodPre.free();

        return result;
    }

    private BDD encodeUncontrollableLabels() {
        BDD result = factory.zero();
        Set<String> allActions = plant.getAllActions();
        for (String a : allActions) {
            if(controllableActions.contains(a)) continue;
            BDD lblBDD = plant.getComponents().get(0).encodeLabelAsBDD(a);   // over labelVars
            result.orWith(lblBDD);                     // accumulation
        }
        return result;
    }

    public boolean checkRealizability(BDD initialStates) {
        // Remove "tau" or internal actions if present

        int n = Ji_sys.size();       // number of system justice sets
        int m = Ji_env.size();       // number of environment justice sets

        // Prepare memory arrays
        mem.x_mem = new BDD[n][Math.max(m,1)][50]; // ensure at least 1 for m=0
        mem.y_mem = new BDD[n][50];
        mem.z_mem = new BDD[n];
        mem.z_fixpoints = new ArrayList<>();

        // Outer greatest fixpoint Z: initialize to all states
        BDD z = factory.one();

        while (true) {
            BDD z_old = z.id();

            for (int j = 0; j < n; j++) {
                int cy = 0;
                BDD y = factory.zero(); // start least fixpoint for y

                while (true) {
                    BDD y_old = y.id();

                    // start := (Ji_sys[j] & cox(z)) | cox(y)
                    BDD coxZ = cox(z);
                    BDD part1 = Ji_sys.get(j).and(coxZ);
                    coxZ.free();

                    BDD coxY = cox(y);
                    BDD start = part1.or(coxY);
                    part1.free();
                    coxY.free();

                    y.free();
                    y = factory.zero();

                    // --- Inner greatest fixpoint over env justice sets ---
                    if (m > 0) {
                        for (int i = 0; i < m; i++) {
                            BDD x = z.id();

                            while (true) {
                                BDD x_old = x.id();

                                BDD notJi = Ji_env.get(i).not();
                                BDD coxX = cox(x);
                                BDD rhsLeft = notJi.and(coxX);
                                notJi.free();
                                coxX.free();

                                BDD rhs = start.or(rhsLeft);
                                rhsLeft.free();

                                x.free();
                                x = rhs;

                                if (x.equals(x_old)) {
                                    x_old.free();
                                    break;
                                }
                                x_old.free();
                            }

                            // Store x[j][i][cy]
                            if (cy >= mem.x_mem[j][i].length) {
                                mem.x_mem = GR1Memory.extendX(mem.x_mem, cy + 10);
                            }
                            mem.x_mem[j][i][cy] = x.id();

                            // Accumulate into y
                            BDD tmpY = y.or(x);
                            y.free();
                            y = tmpY;

                            x.free();
                        }
                    }else{
                        y = start.id();
                    }

                    // --- Store current y[j][cy] always ---
                    if (cy >= mem.y_mem[j].length) {
                        mem.y_mem = GR1Memory.extendY(mem.y_mem, cy + 10);
                    }
                    mem.y_mem[j][cy] = y.id();
                    cy++;

                    // --- Check least fixpoint stabilization ---
                    if (y.equals(y_old)) {
                        y_old.free();
                        break;
                    }
                    start.free();
                    y_old.free();
                }

                // --- After finishing j ---
                z.free();
                z = y.id();
                mem.z_mem[j] = z.id();
            }

            mem.z_fixpoints.add(z.id());

            // --- Outer fixpoint stabilization ---
            if (z.equals(z_old)) {
                z_old.free();
                break;
            }
            z_old.free();
        }


        // Check if initial states are subset of winning set Z
        BDD initAndNotZ = initialStates.and(z.not());
        boolean anyBadInitial = !initAndNotZ.isZero();
        initAndNotZ.free();

        boolean realizable = !anyBadInitial;

        // TODO: refactor para mover este código de acá
        if (realizable) {
            int[] lblVars = plant.getLblVars();
            int[] currVars = plant.getStateVars(); // e.g. {0,1,2,3}
            int[] nextVars = plant.getNextStateVars(); // e.g. {4,5,6,7}
            Set<String> sysActions = controllableActions;
            Set<String> envActions = uncontrollableActions;

            ControllerBuilder builder = new ControllerBuilder(
                    factory,
                    sysActions,
                    envActions,
                    lblVars,
                    currVars,
                    nextVars,
                    plant
            );

            SymbolicController controller = builder.buildController(mem, z);
            System.out.println("Controller built: " + controller.toString() + " nodes");
        }

        return realizable;
    }



}
