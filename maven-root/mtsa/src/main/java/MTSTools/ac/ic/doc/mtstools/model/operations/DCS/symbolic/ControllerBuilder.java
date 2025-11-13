package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import net.sf.javabdd.*;
import java.util.*;
import java.util.function.Function;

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
    public SymbolicController buildController(GR1Memory mem, BDD z) {

        SymbolicController controllerSym = new SymbolicController(factory, plant);
        BDD controller = factory.zero();

        // Number of variables
        int numberOfVariables = currVars.length +  nextVars.length;

        int n = mem.z_mem.length; // system justice sets
        int m = (mem.x_mem[0][0][0] != null) ? mem.x_mem[0].length : 0; // may be 0

        BDD tr12 = this.controllableTrans().or(this.uncontrollableTrans());
        controllerSym.setTrans(tr12);


        // Define BDD variables for the justice counter jx
        int numJxBits = (int) Math.ceil(Math.log(n) / Math.log(2));
        int jxStartIndex = numberOfVariables /* choose a free var block start index */;
        Map<Integer, BDD> jxVars = new HashMap<>();
        Map<Integer, BDD> nextJxVars = new HashMap<>();
        factory.setVarNum((numJxBits*2)+numberOfVariables);
        for (int b = 0; b < numJxBits; b++) {
            jxVars.put(b, factory.ithVar(jxStartIndex + b));
            nextJxVars.put(b, factory.ithVar(jxStartIndex + b + numJxBits));
        }

        // Helper to encode a justice index
        Function<Integer, BDD> encodeJx = (Integer val) -> {
            BDD result = factory.one();
            for (int b = 0; b < numJxBits; b++) {
                boolean bit = ((val >> b) & 1) == 1;
                result.andWith(bit ? jxVars.get(b).id() : jxVars.get(b).not());
            }
            return result;
        };

            Function<Integer, BDD> encodeNextJx = (Integer val) -> {
                BDD result = factory.one();
                for (int b = 0; b < numJxBits; b++) {
                    boolean bit = ((val >> b) & 1) == 1;
                    result.andWith(bit ? nextJxVars.get(b).id() : nextJxVars.get(b).not());
                }
                return result;
            };

        // Iterate over system justices
//        For (j in 1...n)
//        Let jp1 := (j mod n) + 1;
//        Let trans := trans | (jx=j) & z & Ji(j,2) & trans12 & next(z) & (next(jx)=jp1);
//        End -- For (j in 1...n)
        for (int j = 0; j < n; j++) {
//            For every system justice index j,
//            when the justice counter (jx) equals j,
//            and the current state is in z,
//            and the current system-justice condition Ji(j,2) holds,
//            and the game transition (trans12) applies,
//            and the next state is in z,
//            then we can move to the next justice counter value jp1.
            int jp1 = (j + 1) % n; // next justice index

            BDD currentJx = encodeJx.apply(j);      // (jx = j)
            BDD nextJxEq = encodeNextJx.apply(jp1); // (next(jx) = jp1)
            BDD Ji2bdd = plant.getJi_sys().get(j);  // Ji(j,2) condition

            // transition formula:
            // (jx=j) & z & Ji(j,2) & trans12 & next(z) & (next(jx)=jp1)
            BDD term = currentJx
                    .and(z)
                    .and(Ji2bdd)
                    .and(tr12)
                    .and(next(z))
                    .and(nextJxEq);

            controllerSym.disjunctTrans(term);

            // cleanup
            currentJx.free();
            nextJxEq.free();
            Ji2bdd.free();
            term.free();
        }

//        for (int j = 0; j < n; j++) {
//            // ---------- ρ2: progress toward system goals ----------
//            BDD lowY = factory.zero();
//            if (mem.y_mem[j] == null) continue;
//
//            for (int r = 0; r < mem.y_mem[j].length; r++) {
//                BDD yjr = mem.y_mem[j][r];
//                if (yjr == null) break;
//
//                BDD to;
//                if (r + 1 < mem.y_mem[j].length && mem.y_mem[j][r + 1] != null) {
//                    to = mem.y_mem[j][r + 1];
//                } else {
//                    to = mem.z_mem[j]; // final target if no next y-layer
//                }
//
//                for (String act : sysActions) {
//                    BDD trans = transByAction.get(act);
//                    if (trans == null) continue;
//
//                    BDD from = yjr.and(lowY.not());   // current y-layer minus previous
//                    BDD preRel = from.and(trans).and(next(to));
//
//                    controller.orWith(preRel);
//                    from.free();
//                }
//
//                lowY.orWith(yjr.id());
//            }
//            lowY.free();
//
//            // ---------- ρ3: maintain within x sets ----------
//            if (m > 0 && mem.x_mem[j] != null) {
//                BDD lowX = factory.zero();
//                for (int r = 0; r < mem.y_mem[j].length; r++) {
//                    for (int i = 0; i < m; i++) {
//                        if (mem.x_mem[j][i] == null) continue;
//                        BDD xjri = mem.x_mem[j][i][r];
//                        if (xjri == null) continue;
//
//                        for (String act : sysActions) {
//                            BDD trans = transByAction.get(act);
//                            if (trans == null) continue;
//
//                            BDD from = xjri.and(lowX.not());
//                            BDD preRel = from.and(trans).and(next(xjri));
//                            controller.orWith(preRel);
//
//                            from.free();
//                        }
//
//                        lowX.orWith(xjri.id());
//                    }
//                }
//                lowX.free();
//            }
//        }
//        printControllerTransitions(factory, controller, currVars, nextVars);
        controllerSym.printSymbolicControllerTransitions(30);
        return controllerSym;
    }

    private BDD controllableTrans() {
        BDD controllableTrans = factory.zero();
        for (Map.Entry<String, BDD> action : transByAction.entrySet()) {
            if (envActions.contains(action.getKey())) {
                controllableTrans.orWith(action.getValue());
            }
        }
        return controllableTrans;
    }

    private BDD uncontrollableTrans() {
        BDD uncontrollableTrans = factory.zero();
        for (Map.Entry<String, BDD> action : transByAction.entrySet()) {
            if (!envActions.contains(action.getKey())) {
                uncontrollableTrans.orWith(action.getValue());
            }
        }
        return uncontrollableTrans;
    }










    /**
     * Returns the primed version of a BDD (replacing currVars with nextVars).
     */
    private BDD next(BDD X) {
        return X.replace(pairCurrToNext);
    }
}
