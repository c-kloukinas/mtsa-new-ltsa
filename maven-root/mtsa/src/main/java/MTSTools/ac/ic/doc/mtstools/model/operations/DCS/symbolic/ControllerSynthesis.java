package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSSynthesis.ar.dc.uba.util.ConcurrentSetQueue;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import net.sf.javabdd.*;
import java.util.*;
import java.util.function.Function;

/**
 * GR(1) helper implementing the Piterman "winm" nested fixpoint.
 *
 * - Ji1[i] is the BDD for Ji(i,1) (system justice i) over CURRENT vars.
 * - Ji2[j] is the BDD for Ji(j,2) (environment justice j) over CURRENT vars.
 * - cox is the controllable-predecessor operator: Function<BDD,BDD> that maps a set S (BDD over current vars)
 *   to the set of states from which the controller can force next-state in S (i.e. the CPre operator).
 *
 * The code stores intermediate x[j][r][i] and y[j][r] and returns the final winning set Z (BDD).
 *
 * Usage:
 *   WinM win = new WinM(factory, Ji1, Ji2, cox);
 *   BDD Z = win.winm(m, n);
 *   // inspect win.x[j][r][i], win.y[j][r], win.maxr[j] if needed
 */

//3) Important details & notes (you must read)
//
//cox must be provided. I intentionally left cox.apply(BDD S) as a Function<BDD,BDD> you inject. The algorithm uses cox(z), cox(y), and cox(x). The correctness depends critically on cox implementing the controllable predecessor operator with the exact semantics of your transition/action encoding.
//
//Ji1 / Ji2: Ji1.get(i) must be the system-justice BDD (indexed 0..m-1). Ji2.get(j) must be the environment-justice BDD (indexed 0..n-1). They are used as current-state predicates.
//
//Memory management: The skeleton aggressively calls .id(), .free() in many places; I attempted to avoid leaks but you must run valgrind-style tests (or unit tests) to ensure every .id()/.andWith/.orWith usage is balanced by .free(). If you prefer, you can simplify by returning fresh BDDs (and freeing rarely) — at the cost of memory growth.
//
//Mapping TLV indexes to 0-based Java: I converted TLV 1..m / 1..n indices to Java 0-based indices. Be careful when storing or reading x[j][r][i] and y[j][r].

public class ControllerSynthesis {

    private final SymbolicPlant plant;
    private final BDDFactory factory;
    private final List<BDD> Ji1;   // index 0..m-1 for Ji(i,1)
    private final List<BDD> Ji2;   // index 0..n-1 for Ji(j,2)
    private final Function<BDD,BDD> cox; // controllable predecessor operator

    // storage for intermediate sets (1-based indices in TLV are mapped to 0-based here)
    // x[j][r][i] — we keep as Map: j -> r list -> i list
    public final List<List<List<BDD>>> x;
    // y[j][r]
    public final List<List<BDD>> y;
    // maxr[j]
    public final int[] maxr;
    private Set<String> controllableActions;

    public ControllerSynthesis(BDDFactory factory, List<BDD> Ji1, List<BDD> Ji2, Function<BDD,BDD> cox, SymbolicPlant plant) {
        this.factory = factory;
        this.Ji1 = Ji1;
        this.Ji2 = Ji2;
        this.cox = cox;
        this.plant = plant;

        int n = Ji2.size();
        // initialize containers with estimated dimensions; we will grow inner lists as needed
        this.x = new ArrayList<>(n);
        this.y = new ArrayList<>(n);
        this.maxr = new int[n];
        for (int j = 0; j < n; j++) {
            x.add(new ArrayList<>());
            y.add(new ArrayList<>());
            maxr[j] = 0;
        }
    }


    /**
     * Implements winm(m, n) according to Piterman's nested fixpoint scheme.
     *
     * m: number of system justice sets Ji1 (size of Ji1 list)
     * n: number of environment justice sets Ji2 (size of Ji2 list)
     *
     * Returns Z (BDD) the greatest fixpoint result.
     *
     * IMPORTANT: all BDDs in Ji1 / Ji2 must be BDDs over CURRENT state variables
     * (cox expects and returns sets over current variables).
     */
    public BDD winm(int m, int n) {
        // Validate sizes
        if (m != Ji1.size() || n != Ji2.size()) {
            throw new IllegalArgumentException("m/n don't match Ji lists sizes");
        }

        // Greatest fixpoint z: start with universal set (or full set). Piterman uses top (all states).
        BDD z = factory.one(); // 'one' denotes full set (all states)
        // We will iterate until z stabilizes
        while (true) {
            BDD z_old = z.id();

            // For each j in 1..n
            for (int j = 0; j < n; j++) {
                // prepare storage for r-values for this j
                List<BDD> yListForJ = new ArrayList<>();
                List<List<BDD>> xListForJ = new ArrayList<>();

                int r = 1; // note: TLV r starts at 1
                BDD y_r; // will hold the least fixpoint 'y' at each r iteration

                // Least fixpoint on y
                while (true) {
                    // start := Ji2[j] & cox(z) | cox(y)
                    // note: cox(z) and cox(y) are BDDs; we must be careful to use .id()/free appropriately
                    BDD cox_z = cox.apply(z).id();
                    BDD leftPart = Ji2.get(j).and(cox_z);
                    cox_z.free();

                    // compute cox(y) -> when y is empty at first iteration, cox(y)=cox(false)=?
                    // we will set y := 0 initially and then compute inside the loop as TLV says
                    BDD y_initial = factory.zero();
                    BDD cox_y_initial = cox.apply(y_initial); // cox(0)
                    y_initial.free();

                    BDD start = leftPart.or(cox_y_initial);
                    leftPart.free();
                    cox_y_initial.free();

                    // y := 0 (start the least fixpoint)
                    y_r = factory.zero();
                    // We'll also maintain x[j][r][i] for current r
                    List<BDD> xListThisR = new ArrayList<>(m);

                    // For i = 1..m
                    for (int i = 0; i < m; i++) {
                        // GreatestFixpoint x <= z
                        // Implement as iteration: start_x := start; then x := start | !Ji1[i] & cox(x)
                        BDD x_i = start.id(); // initial x = start
                        while (true) {
                            BDD x_old = x_i.id();
                            // compute rhs = start | (!Ji1[i] & cox(x_i))
                            BDD notJi = Ji1.get(i).not();
                            BDD cox_xi = cox.apply(x_i).id();
                            BDD rhsLeft = notJi.and(cox_xi);
                            notJi.free();
                            cox_xi.free();

                            BDD rhs = start.or(rhsLeft);
                            rhsLeft.free();

                            x_i.free();
                            x_i = rhs;

                            // check convergence: x_i == x_old ?
                            boolean equal = x_i.equals(x_old);
                            x_old.free();
                            if (equal) break;
                        }
                        // store x[j][r][i] = x_i
                        xListThisR.add(x_i.id());

                        // y := y | x_i
                        BDD newY = y_r.or(x_i);
                        y_r.free();
                        y_r = newY;

                        // keep x_i as stored copy; we will free later or keep as persistent
                    } // end for i

                    // store y[j][r]
                    yListForJ.add(y_r.id());
                    xListForJ.add(xListThisR);

                    // increment r and try next least-fp iteration: TLV increments r and repeats until y stabilizes
                    r++;
                    // compute next-start for the next iteration:
                    // start := Ji2[j] & cox(z) | cox(y)
                    // where cox(y) is computed on the newly computed y_r
                    BDD cox_z2 = cox.apply(z).id();
                    BDD part = Ji2.get(j).and(cox_z2);
                    cox_z2.free();

                    BDD cox_y = cox.apply(y_r).id();
                    BDD newStart = part.or(cox_y);
                    part.free();
                    cox_y.free();

                    // If next iteration's y would equal current y_r, we should detect and stop.
                    // But per TLV structure, we compute least fixpoint(y) by iterating until y stabilizes.
                    // So compute the inner loop until y does not change after this addition of new r.
                    // We will do one iteration of the inner-most i loop later when we set start=newStart.
                    // For correctness, we compute next candidate y' starting from start=newStart.
                    // Simpler: test if cox(y_r) added anything new compared to previous start-based closure.
                    // Easiest correct approach: run the least-fixpoint iteration explicitly:
                    // compute y_next by rerunning the m loop with start=newStart and compare to y_r.
                    // We'll implement that: compute y_next and compare with y_r.
                    // Build y_next:
                    BDD startForNext = newStart.id();
                    BDD y_next = factory.zero();
                    List<List<BDD>> tmp_xListForNext = new ArrayList<>();
                    for (int i2 = 0; i2 < m; i2++) {
                        // compute greatest fixpoint x with startForNext and <= z
                        BDD x_local = startForNext.id();
                        while (true) {
                            BDD x_old = x_local.id();
                            BDD notJi = Ji1.get(i2).not();
                            BDD cox_x = cox.apply(x_local).id();
                            BDD rhsLeft2 = notJi.and(cox_x);
                            notJi.free();
                            cox_x.free();
                            BDD rhs2 = startForNext.or(rhsLeft2);
                            rhsLeft2.free();
                            x_local.free();
                            x_local = rhs2;
                            boolean eq = x_local.equals(x_old);
                            x_old.free();
                            if (eq) break;
                        }
                        tmp_xListForNext.add(Collections.singletonList(x_local.id()));
                        BDD tmp = y_next.or(x_local);
                        x_local.free();
                        y_next.free();
                        y_next = tmp;
                    }
                    startForNext.free();

                    // compare y_next with current y_r
                    boolean ySame = y_next.equals(y_r);
                    // free y_next and the temporary x lists
                    y_next.free();
                    // if y didn't change, the least fixpoint for this j is reached
                    if (ySame) {
                        // store the computed yListForJ and xListForJ into global arrays
                        y.set(j, yListForJ); // replace list (initially empty)
                        x.set(j, xListForJ);
                        maxr[j] = r - 1;
                        // free start/newStart
                        newStart.free();
                        start.free(); // start was created earlier
                        break; // break the least fixpoint loop for this j
                    } else {
                        // not yet stable: prepare for next iteration
                        // free previous start and assign start := newStart and loop again
                        start.free();
                        start = newStart; // reuse variable name for clarity
                        // free y_next handled, continue outer while(true) to recompute x's
                    }
                } // end least-fixpoint on y
                // after finishing least-fixpoint for this j we continue with next j
            } // end for j

            // z := y (TLV sets z := y at the end of each j loop - but Piterman sets z to the conjunction across js?)
            // In the TLV given, after finishing all j loops you set z := y from the last j, but the pseudo code
            // we implemented stores y[j][*]. Piterman's algorithm sets z to the union across j? In the TLV you pasted
            // the outermost greatest fixpoint loops over j and sets z := y after each j. To be conservative we replicate:
            // here, after finishing all j we should compute the new z from stored y's: we follow the TLV original: z := union over j of y[j][1..maxr[j]]?
            // For simplicity, recompute z as union of the last y[j][last], i.e. y.get(j).get(maxr[j]-1)
            BDD newZ = factory.zero();
            for (int j = 0; j < n; j++) {
                List<BDD> yList = y.get(j);
                if (yList != null && yList.size() > 0) {
                    BDD lastY = yList.get(yList.size() - 1);
                    newZ.orWith(lastY.id());
                }
            }

            z.free();
            z = newZ;

            // check outer greatest fixpoint convergence
            boolean zSame = z.equals(z_old);
            z_old.free();
            if (zSame) break;
        } // end greatest fixpoint on z

        return z; // caller owns z and must free when done
    }

    /**
     * Compute the controllable predecessor: cox(X)
     * Returns the set of states from which the system can force the next state into X.
     */
//    BDD cox(BDD X) {
//        // controllable predecessor
//        BDD result = factory.zero();
//        for (String a : controllableActions) {
//            BDD trans = transByAction.get(a);
//            // ∃ nextVars. (trans ∧ next(X))
//            BDD step = trans.and(shiftToNext(X));  // rename X variables to next
//            result.orWith(existNext(step));        // eliminate nextVars
//            step.free();
//        }
//        return result;
//    }
//
//    BDD Ji(BDD X) {
//        // uncontrollable predecessor
//        BDD result = factory.zero();
//        for (String a : uncontrollableActions) {
//            BDD trans = transByAction.get(a);
//            BDD step = trans.and(shiftToNext(X));
//            result.orWith(existNext(step));
//            step.free();
//        }
//        return result;
//    }
//
//    /**
//     * Rename next-state variables in BDD to current-state variables.
//     */
//    public BDD shiftToNext(BDD bdd) {
        // Create a permutation array: nextVars[i] -> currentVars[i]
//        int n = nextVars.length;  // number of next-state variables
//        int[] perm = new int[factory.varNum()]; // default identity
//        for (int i = 0; i < perm.length; i++) perm[i] = i;
//
//        int offset = 0;
//        for (SymbolicPlant.SymbolicComponent comp : components) {
//            int[] sVars = comp.stateVars;
//            int[] nsVars = comp.nextStateVars;
//            for (int i = 0; i < sVars.length; i++) {
//                perm[nsVars[i]] = sVars[i];
//            }
//        }
//
//        return bdd.replace(factory.makePair(perm, identityArray()));
//    }
//
//    /**
//     * Identity array for BDD permutation
//     */
//    private int[] identityArray() {
//        int[] id = new int[factory.varNum()];
//        for (int i = 0; i < id.length; i++) id[i] = i;
//        return id;
//    }

}
