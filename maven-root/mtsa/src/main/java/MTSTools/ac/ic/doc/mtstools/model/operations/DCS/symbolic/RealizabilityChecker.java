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
    private final Map<String,BDD> transByAction;
    private final Set<String> controllableActions;
    private final Set<String> uncontrollableActions;
    private final int[] nextVarSet;
    private final List<BDD> Ji_sys; // system justice (index j: 0..n-1)
    private final List<BDD> Ji_env; // env justice (index i: 0..m-1)
    private final GR1Memory mem;    // will allocate dynamically
    private final SymbolicPlant plant; // optional reference if you need components

    public RealizabilityChecker(BDDFactory factory,
                                Map<String,BDD> transByAction,
                                Set<String> controllableActions,
                                int[] nextVarSet,
                                List<BDD> Ji_sys,
                                List<BDD> Ji_env,
                                SymbolicPlant plant) {
        this.factory = factory;
        this.transByAction = transByAction;
        this.controllableActions = new HashSet<>(controllableActions);
        // compute uncontrollable set as complement of keys of transByAction if not provided
        Set<String> all = transByAction.keySet();
        Set<String> unctrl = new HashSet<>();
        for (String a : all) if (!this.controllableActions.contains(a)) unctrl.add(a);
        this.uncontrollableActions = unctrl;
        this.nextVarSet = nextVarSet;
        this.Ji_sys = Ji_sys;
        this.Ji_env = Ji_env;
        this.plant = plant;

        // initial memory sizes, r guess (50 like your original)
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
        // Build X over next-state variables
        BDD Xnext = shiftToNext(X); // rename current -> next vars

        // Collect all transitions (controllable + uncontrollable) that go to X
        BDD allTransToX = factory.zero();
        for (Map.Entry<String, BDD> e : transByAction.entrySet()) {
            BDD t = e.getValue();
            if (t == null) continue;

            // Compute intersection with Xnext: transitions that lead into X
            BDD transToX = t.and(Xnext);
            allTransToX.orWith(transToX);
        }

        // Compute all uncontrollable transitions
        BDD uncontTrans = factory.zero();
        for (String a : transByAction.keySet()) {
            if (!controllableActions.contains(a)) {
                BDD t = transByAction.get(a);
                if (t != null) uncontTrans.orWith(t.id());
            }
        }

        // Find uncontrollable transitions that escape X
        BDD notXnext = Xnext.not();
        BDD badUncont = uncontTrans.and(notXnext); // uncontrollable escape states
        notXnext.free();
        // Project to current-state space: sources of bad uncontrollable transitions
        BDD badUncontSrc = existNext(badUncont);
        BDD safeStates = badUncontSrc.not();            // states with no uncontrollable escape

        // Free temporary BDDs
        badUncont.free();
        uncontTrans.free();
        Xnext.free();

        // Intersect: states that can reach X and have no uncontrollable escape
        BDD pre = allTransToX.and(safeStates);

        allTransToX.free();
        safeStates.free();

        // Existentially quantify next-state variables to get current states
        BDD result = existNext(pre);
        pre.free();

        return result;
    }

    // alternative cox version implementing the ∩_{u in U} ∪_{c in C} Pre_{(u,c)} semantics
    // (used if the transitions are joint (u,c) or if environment moves first)
    public BDD cox_forInterleaving(BDD X) {
        // For each uncontrollable action u, require there exists a controllable response c
        BDD result = factory.one();

        for (String u : uncontrollableActions) {
            BDD unionC = factory.zero();
            // try each controllable action c; consider joint label naming "u|c" or per-action TRs
            for (String c : controllableActions) {
                String jointLabel = u + "|" + c;
                BDD tr = transByAction.get(jointLabel);
                if (tr == null) {
                    // maybe transitions are encoded per single label c (system acts after env)
                    tr = transByAction.get(c);
                }
                if (tr == null) continue;
                BDD conj = tr.and(shiftToNext(X));
                BDD pre = existNext(conj);
                conj.free();
                unionC.orWith(pre);
            }
            result.andWith(unionC);
        }
        return result;
    }

    public boolean checkRealizability(BDD initialStates) {
        // Remove "tau" or internal actions if present
        transByAction.remove("tau");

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
                    if (m == 0) {
                        y = start.id();
                    } else {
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

        if (realizable) {
            int[] currVars = plant.getStateVars(); // e.g. {0,1,2,3}
            int[] nextVars = plant.getNextStateVars(); // e.g. {4,5,6,7}
            Set<String> sysActions = controllableActions;
            Set<String> envActions = uncontrollableActions;

            ControllerBuilder builder = new ControllerBuilder(
                    factory,
                    transByAction,
                    sysActions,
                    envActions,
                    currVars,
                    nextVars,
                    plant
            );

            BDD controller = builder.buildController(mem);
            System.out.println("Controller built: " + controller.nodeCount() + " nodes");
        }

        return realizable;
    }

    // print transitions of a per-action BDD using allsat (safe for small examples)
    public void printActionTransitions(String action) {
        BDD t = plant.transByAction.get(action);
        if (t == null || t.isZero()) {
            System.out.println(action + " : (no transitions)");
            return;
        }
        System.out.println("Transitions for action `" + action + "`:");
        List<byte[]> all = t.allsat();      // returns list of byte[] assignments
        for (byte[] cube : all) {
            int bitOffsetCurr = 0;
            int bitOffsetNext = 0;
            StringBuilder sb = new StringBuilder();
            sb.append("  ");
            long currGlobal = 0, nextGlobal = 0;
            int offset = 0;
            // build current global id and next global id using components order
            for (SymbolicPlant.SymbolicComponent c : plant.getComponents()) {
                int[] sVars = c.getStateVars();
                int[] nsVars = c.getNextStateVars();
                long curr = 0, next = 0;
                for (int i = 0; i < sVars.length; i++) {
                    byte bv = cube[sVars[i]];
                    if (bv == 1) curr |= (1L << i);
                }
                for (int i = 0; i < nsVars.length; i++) {
                    byte bv = cube[nsVars[i]];
                    if (bv == 1) next |= (1L << i);
                }
                sb.append("[").append(curr).append("→").append(next).append("] ");
            }
            System.out.println(sb.toString());
        }
    }

}
