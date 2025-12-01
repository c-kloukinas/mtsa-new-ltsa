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
    private BDD winningStates;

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

        int n = Ji_sys.size();
        int m = Ji_env.size();

        mem.x_mem = new BDD[n][Math.max(m,1)][50];
        mem.y_mem = new BDD[n][50];
        mem.z_mem = new BDD[n];
        mem.z_fixpoints = new ArrayList<>();

        BDD z = factory.one();   // ν Z

        while (true) {

            BDD z_old = z.id();

            // NUEVO: acumulador de intersección de justicias de SISTEMA
            BDD newZ = factory.one();

            for (int j = 0; j < n; j++) {

                int cy = 0;
                BDD y = factory.zero();  // μ Y

                while (true) {

                    BDD y_old = y.id();

                    // start = (Ji_sys[j] ∧ Pre(Z)) ∨ Pre(Y)
                    BDD coxZ = cox(z);
                    BDD part1 = Ji_sys.get(j).and(coxZ).id();
                    coxZ.free();

                    BDD coxY = cox(y);
                    BDD start = part1.or(coxY).id();
                    part1.free();
                    coxY.free();

                    y.free();
                    y = factory.zero();

                    // --- Inner GR(1) X sets ---
                    if (m > 0) {

                        for (int i = 0; i < m; i++) {

                            BDD x = z.id();   // ν X_i

                            while (true) {

                                BDD x_old = x.id();

                                BDD notJi = Ji_env.get(i).not();
                                BDD coxX = cox(x);
                                BDD rhsLeft = notJi.and(coxX).id();
                                notJi.free();
                                coxX.free();

                                BDD rhs = start.or(rhsLeft).id();
                                rhsLeft.free();

                                x.free();
                                x = rhs;

                                if (x.equals(x_old)) {
                                    x_old.free();
                                    break;
                                }
                                x_old.free();
                            }

                            // store x
                            if (cy >= mem.x_mem[j][i].length) {
                                mem.x_mem = GR1Memory.extendX(mem.x_mem, cy + 10);
                            }
                            mem.x_mem[j][i][cy] = x.id();

                            // accumulate into Y
                            BDD tmpY = y.or(x).id();
                            y.free();
                            y = tmpY;

                            x.free();
                        }

                    } else {
                        // ✅ CORRECCIÓN: m == 0 es μX.(start ∨ Pre(X))

                        BDD x = z.id();

                        while (true) {

                            BDD x_old = x.id();

                            BDD coxX = cox(x);
                            BDD rhs = start.or(coxX).id();
                            coxX.free();

                            x.free();
                            x = rhs;

                            if (x.equals(x_old)) {
                                x_old.free();
                                break;
                            }
                            x_old.free();
                        }

                        y.free();
                        y = x.id();
                        x.free();
                    }

                    start.free();

                    // --- guardar y[j][cy] ---
                    if (cy >= mem.y_mem[j].length) {
                        mem.y_mem = GR1Memory.extendY(mem.y_mem, cy + 10);
                    }
                    mem.y_mem[j][cy] = y.id();
                    cy++;

                    // --- fixpoint μY ---
                    if (y.equals(y_old)) {
                        y_old.free();
                        break;
                    }
                    y_old.free();
                }

                // ✅ CORRECCIÓN: intersección acumulativa sobre j
                BDD tmpZ = newZ.and(y).id();
                newZ.free();
                newZ = tmpZ;

                mem.z_mem[j] = newZ.id();

                y.free();
            }

            z.free();
            z = newZ.id();
            newZ.free();

            mem.z_fixpoints.add(z.id());

            // --- fixpoint νZ ---
            if (z.equals(z_old)) {
                z_old.free();
                break;
            }
            z_old.free();
        }

        winningStates = z;

        BDD initAndNotZ = initialStates.and(z.not());
        boolean realizable = initAndNotZ.isZero();
        initAndNotZ.free();

        return realizable;
    }



    public BDD getZ() { return winningStates; }
    public GR1Memory getMem() { return mem; }
}
