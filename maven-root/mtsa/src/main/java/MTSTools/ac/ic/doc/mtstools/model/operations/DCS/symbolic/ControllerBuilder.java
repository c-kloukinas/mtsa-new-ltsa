package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import net.sf.javabdd.*;
import java.util.*;

/**
 * Builds a symbolic controller (strategy) from the fixpoint memory
 * computed during GR(1) realizability checking.
 *
 * Compatible with JavaBDD (no BDDVarSet or makePair methods).
 */
public class ControllerBuilder {

    private final BDDFactory factory;
    private final Map<String, BDD> transByAction;
    private final Set<String> sysActions;
    private final Set<String> envActions;
    private final int[] currVars;
    private final int[] nextVars;
    private final SymbolicPlant plant;
    private final BDDPairing pairCurrToNext;

    /**
     * @param factory       BDD factory used in synthesis
     * @param transByAction mapping from action name -> transition relation BDD
     * @param sysActions    controllable action names
     * @param envActions    uncontrollable action names
     * @param currVars      indices of current state variables
     * @param nextVars      indices of next state variables
     * @param plant
     */
    public ControllerBuilder(
            BDDFactory factory,
            Map<String, BDD> transByAction,
            Set<String> sysActions,
            Set<String> envActions,
            int[] currVars,
            int[] nextVars, SymbolicPlant plant) {

        this.factory = factory;
        this.transByAction = transByAction;
        this.sysActions = sysActions;
        this.envActions = envActions;
        this.currVars = currVars;
        this.nextVars = nextVars;
        this.plant = plant;
        this.pairCurrToNext = factory.makePair();

        // Prefer explicit arrays if available
        if (currVars != null && nextVars != null && currVars.length == nextVars.length) {
            for (int i = 0; i < currVars.length; i++) {
                pairCurrToNext.set(currVars[i], nextVars[i]);
            }
        } else {
            // Otherwise, build it from the plant components
            for (SymbolicPlant.SymbolicComponent c : plant.getComponents()) {
                int[] s = c.getStateVars();
                int[] ns = c.getNextStateVars();
                for (int k = 0; k < s.length; k++) {
                    pairCurrToNext.set(s[k], ns[k]);
                }
            }
        }
    }

    /**
     * Extracts a symbolic controller from the stored fixpoint memory.
     */
    public BDD buildController(GR1Memory mem) {

        BDD controller = factory.zero();

        int n = mem.x_mem.length;               // system justice sets
        int m = (mem.x_mem[0][0][0] != null) ? mem.x_mem[0].length : 0; // may be 0

        // Iterate over system justices
        for (int j = 0; j < n; j++) {
            // ---------- ρ2: progress toward system goals ----------
            BDD lowY = factory.zero();
            if (mem.y_mem[j] == null) continue;

            for (int r = 0; r < mem.y_mem[j].length; r++) {
                BDD yjr = mem.y_mem[j][r];
                if (yjr == null) break;

                BDD to;
                if (r + 1 < mem.y_mem[j].length && mem.y_mem[j][r + 1] != null) {
                    to = mem.y_mem[j][r + 1];
                } else {
                    to = mem.z_mem[j]; // final target if no next y-layer
                }

                for (String act : sysActions) {
                    BDD trans = transByAction.get(act);
                    if (trans == null) continue;

                    BDD from = yjr.and(lowY.not());   // current y-layer minus previous
                    BDD preRel = from.and(trans).and(next(to));

                    controller.orWith(preRel);
                    from.free();
                }

                lowY.orWith(yjr.id());
            }
            lowY.free();

            // ---------- ρ3: maintain within x sets ----------
            if (m > 0 && mem.x_mem[j] != null) {
                BDD lowX = factory.zero();
                for (int r = 0; r < mem.y_mem[j].length; r++) {
                    for (int i = 0; i < m; i++) {
                        if (mem.x_mem[j][i] == null) continue;
                        BDD xjri = mem.x_mem[j][i][r];
                        if (xjri == null) continue;

                        for (String act : sysActions) {
                            BDD trans = transByAction.get(act);
                            if (trans == null) continue;

                            BDD from = xjri.and(lowX.not());
                            BDD preRel = from.and(trans).and(next(xjri));
                            controller.orWith(preRel);

                            from.free();
                        }

                        lowX.orWith(xjri.id());
                    }
                }
                lowX.free();
            }
        }
        printControllerTransitions(factory, controller, currVars, nextVars);

        return controller;
    }

    public void printControllerTransitions(
            BDDFactory factory,
            BDD controller,
            int[] currVars,
            int[] nextVars) {

        System.out.println("=== Controller transitions (curr → next) ===");

        int numCurr = currVars.length;
        int numNext = nextVars.length;

        // Combine both current and next variables
        int[] allVarIndices = new int[numCurr + numNext];
        System.arraycopy(currVars, 0, allVarIndices, 0, numCurr);
        System.arraycopy(nextVars, 0, allVarIndices, numCurr, numNext);

        // Create set for iteration
        BDD varSet = factory.makeSet(allVarIndices);

        // Iterate through satisfying assignments
        BDD.BDDIterator it = controller.iterator(varSet);
        int count = 0;

        while (it.hasNext()) {
            BDD cube = (BDD) it.next();

            System.out.print("Transition " + (count++) + ": ");

            // Print current state
            System.out.print("(");
            for (int i = 0; i < numCurr; i++) {
                int varIdx = currVars[i];
                BDD var = factory.ithVar(varIdx);
                boolean value = cube.restrict(var).isOne();
                System.out.print("x" + varIdx + "=" + (value ? "1" : "0"));
                if (i < numCurr - 1) System.out.print(", ");
                var.free();
            }
            System.out.print(")");

            // Arrow
            System.out.print(" -> ");

            // Print next state
            System.out.print("(");
            for (int i = 0; i < numNext; i++) {
                int varIdx = nextVars[i];
                BDD var = factory.ithVar(varIdx);
                boolean value = cube.restrict(var).isOne();
                System.out.print("x" + varIdx + "=" + (value ? "1" : "0"));
                if (i < numNext - 1) System.out.print(", ");
                var.free();
            }
            System.out.println(")");

            cube.free();
        }

        varSet.free();
    }







    /**
     * Returns the primed version of a BDD (replacing currVars with nextVars).
     */
    private BDD next(BDD X) {
        return X.replace(pairCurrToNext);
    }
}
