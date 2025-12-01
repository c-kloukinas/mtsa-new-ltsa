package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import net.sf.javabdd.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Builds a symbolic controller (strategy) from the fixpoint memory
 * computed during GR(1) realizability checking.
 *
 * Compatible with JavaBDD (no BDDVarSet or makePair methods).
 */
public class ControllerBuilder {

    private static BDDFactory factory;
    private final Map<String, BDD> transByAction;
    private final Set<String> sysActions;
    private final Set<String> envActions;
    private final int[] lblVars;
    private final int[] currVars;
    private final int[] nextVars;
    private final SymbolicPlant plant;
    private final BDDPairing pairCurrToNext;
    private final BDD initialStates;
    private final BDD winningStates;
    private SymbolicController symController = null;

    /**
     * @param factory       BDD factory used in synthesis
     * @param sysActions    controllable action names
     * @param envActions    uncontrollable action names
     * @param lblVars
     * @param currVars      indices of current state variables
     * @param nextVars      indices of next state variables
     * @param plant
     * @param initialStates
     * @param z
     */
    public ControllerBuilder(
            BDDFactory factory,
            Set<String> sysActions,
            Set<String> envActions,
            int[] lblVars, int[] currVars,
            int[] nextVars, SymbolicPlant plant,
            BDD initialStates,
            BDD winningStates) {

        this.factory = factory;
        this.transByAction = new HashMap<>();
        this.sysActions = sysActions;
        this.envActions = envActions;
        this.lblVars = lblVars;
        this.currVars = currVars;
        this.nextVars = nextVars;
        this.plant = plant;
        this.pairCurrToNext = factory.makePair();
        this.initialStates = initialStates;
        this.winningStates = winningStates;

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
        int numberOfVariables = currVars.length +  nextVars.length + lblVars.length;

        int n = mem.z_mem.length; // system justice sets
        int m = (mem.x_mem[0][0][0] != null) ? mem.x_mem[0].length : 0; // may be 0

        BDD tr12 = this.controllableTrans().or(this.uncontrollableTrans());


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

        for (int j = 0; j < n; j++) {
            // ---------- ρ2: progress toward system goals ----------
            BDD[] yj = mem.y_mem[j];
            if (yj == null || yj.length == 0 || yj[0] == null) continue;

            // low := y[j][0]
            BDD low = yj[0].id();

            for (int r = 1; r < yj.length; r++) {
                if (yj[r] == null) break;

                // from := y[j][r] & !low
                BDD from = yj[r].and(low.not());

                // next(low)
                BDD nextLow = next(low);

                // (jx = j)
                BDD currentJx = encodeJx.apply(j);      // (jx = j)

                // (next(jx) = j)
                BDD nextJxEq = encodeNextJx.apply(j); // (next(jx) = jp1)

                // trans12 & from & next(low) & jx=j & next(jx)=j
                BDD candidate = from.and(tr12)
                        .and(nextLow)
                        .and(currentJx)
                        .and(nextJxEq);

                controllerSym.disjunctTrans(candidate);

                // update low := low ∪ y[j][r]
                low.orWith(yj[r].id());

                from.free();
                nextLow.free();
                currentJx.free();
                nextJxEq.free();
            }
            low.free();
        }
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
        symController = controllerSym;
        return controllerSym;
    }

    public MTSImpl<Long, String> getLTSController(){
        if (symController==null)
            throw new NullPointerException("You have to build symbolic controller first.");
        LTSCreator ltsCreator = new LTSCreator(factory, plant, currVars, nextVars, lblVars);
        return ltsCreator.buildLTS(symController.trans(), initialStates);
//        return buildLTSFromBDD(symController.trans(), lblVars, currVars, nextVars, plant, initialStates, winningStates);
    }

    private BDD controllableTrans() {
        BDD result = factory.zero();
        Set<String> allActions = plant.getAllActions();
        for (String a : allActions) {
            if(envActions.contains(a)) continue;
            BDD lblBDD = plant.getComponents().get(0).encodeLabelAsBDD(a);   // over labelVars
            result.orWith(lblBDD);                     // accumulation
        }
        result.andWith(plant.getComposedTransitions());
        return result;
    }

    private BDD uncontrollableTrans() {
        BDD result = factory.zero();
        Set<String> allActions = plant.getAllActions();
        for (String a : allActions) {
            if(sysActions.contains(a)) continue;
            BDD lblBDD = plant.getComponents().get(0).encodeLabelAsBDD(a);   // over labelVars
            result.orWith(lblBDD);                     // accumulation
        }
        result.andWith(plant.getComposedTransitions());
        return result;
    }

    /**
     * Returns the primed version of a BDD (replacing currVars with nextVars).
     */
    private BDD next(BDD X) {
        return X.replace(pairCurrToNext);
    }


    /**
     * Builds an LTS (MTSImpl) from a BDD representing transitions.
     * <p>
     * Each satisfying assignment of `transitionsBDD` defines exactly one transition:
     * <p>
     * (current-state bits → next-state bits)
     * <p>
     * States are represented as Long, obtained by decoding the currVars / nextVars bits.
     *
     * @param transitionsBDD BDD encoding the transition relation
     * @param lblVars
     * @param currVars       array of BDD variable indices representing current-state bits
     * @param nextVars       array of BDD variable indices representing next-state bits
     * @param plant
     * @param initialStates
     * @param winningStates
     * @return MTSImpl<Long, String> with all states and REQUIRED transitions labeled "tau"
     */
    public MTSImpl<Long, String> buildLTSFromBDD(
            BDD transitionsBDD,
            int[] lblVars, int[] currVars,
            int[] nextVars,
            SymbolicPlant plant,
            BDD initialStates,
            BDD winningStates) {

        MTSImpl<Long, String> lts = new MTSImpl<>(0L);

        int[] filteredCurrVars = Arrays.stream(currVars)
                .filter(v -> !plant.fluentVars.contains(v))
                .toArray();
        int[] filteredNextVars = Arrays.stream(nextVars)
                .filter(v -> !plant.fluentVars.contains(v))
                .toArray();


        // ✅ restrict transitions to winning states
        BDD winningCurr = projectWinningToCurrVars(winningStates, currVars, nextVars, lblVars, plant.fluentVars, factory);
        BDD restrictedTransitions = transitionsBDD.and(winningCurr);

        BDD remaining = restrictedTransitions.id();

        while (!remaining.isZero()) {

            BDD sat = remaining.satOne();

            long from = decodeControllerState(sat, currVars, factory);
            long to   = decodeControllerState(sat, nextVars, factory);

            lts.addState(from);
            lts.addState(to);

            String label = extractLabel(sat);
            lts.addAction(label);
            lts.addRequired(from, label, to);

            // ✅ exact minterm elimination
            BDD block = sat.and(remaining.id()).not();
            remaining.andWith(block);
            sat.free();
        }

        // ✅ real initial state
        BDD init = initialStates.and(this.winningStates);
        BDD satInit = init.satOne();

        if (satInit.isZero()) {
            throw new IllegalStateException("No winning initial state");
        }

        long realInitial = decodeControllerState(satInit, currVars, factory);
        lts.setInitialState(realInitial);

        satInit.free();
        init.free();
        remaining.free();
        restrictedTransitions.free();
        winningCurr.free();

        return lts;
    }

    private BDD projectWinningToCurrVars(BDD winningStates,
                                         int[] currVars,
                                         int[] nextVars,
                                         int[] lblVars,
                                         Set<Integer> fluentVars,
                                         BDDFactory factory) {

        // Construir conjunto explícito de vars a eliminar:
        // todo excepto currVars
        Set<Integer> toQuantify = new HashSet<>();

        for (int v : nextVars) toQuantify.add(v);
        for (int v : lblVars)  toQuantify.add(v);
        for (int v : fluentVars) toQuantify.add(v);

        // Construir cube de cuantificación
        BDD cube = factory.one();
        for (int v : toQuantify) {
            cube.andWith(factory.ithVar(v));
        }

        BDD projected = winningStates.exist(cube);
        cube.free();

        return projected;
    }



    public String extractLabel(BDD fullTransitionBDD) {
        int labelId = 0;

        for (int i = 0; i < plant.getComponents().get(0).labelVars.length; i++) {
            int var = plant.getComponents().get(0).labelVars[i];

            // Check if bit is 1
            BDD restricted = fullTransitionBDD.restrict(factory.ithVar(var));

            boolean bitIsOne = !restricted.isZero();
            restricted.free();

            if (bitIsOne) {
                labelId |= (1 << i);
            }
        }

        return plant.intToLabel.get(labelId);
    }



    /**
     * Deterministically extracts the controller state from a symbolic valuation.
     *
     * Rule:
     *  - If variable is forced to 1 -> bit = 1
     *  - If variable is free or forced to 0 -> bit = 0
     *
     * This guarantees:
     *  - Same logical state => same ID
     *  - No state explosion
     */
    private static long decodeControllerState(BDD sat, int[] vars, BDDFactory factory) {

        long bits = 0L;

        for (int i = 0; i < vars.length; i++) {
            int v = vars[i];

            // Can v be 1?
            BDD with1 = sat.and(factory.ithVar(v));
            boolean canBe1 = !with1.isZero();
            with1.free();

            if (!canBe1) {
                // cannot be 1 -> must be 0
                continue;
            }

            // Can v be 0?
            BDD with0 = sat.and(factory.nithVar(v));
            boolean canBe0 = !with0.isZero();
            with0.free();

            if (!canBe0) {
                // forced to 1
                bits |= (1L << i);
            }
            // else: don't care -> canonical = 0
        }

        return bits;
    }



    static boolean valueFor(int v, BDD sat) {
        BDD high = sat.restrict(factory.ithVar(v));        // x=1
        if (!high.isZero()) {
            high.free();
            return true;
        }
        BDD low = sat.restrict(factory.nithVar(v));        // x=0
        boolean result = !low.isZero();
        low.free();
        return result;
    }
}
