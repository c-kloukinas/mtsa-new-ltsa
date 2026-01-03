package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import net.sf.javabdd.*;
import java.util.*;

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
    private BDDPairing pairCurrToNext;
    private final Map<Integer, Integer> mapCurrToNext = new LinkedHashMap<>();
    private final BDD initialStates;
    private final BDD winningStates;
    private SymbolicController symController = null;
    private Map<Integer, BDD>  jxVars =  new HashMap<>();
    private Map<Integer, BDD>  nextJxVars =  new HashMap<>();
    public int numJxBits;
    private List<Integer> jxVarsIndex = new ArrayList<>();
    private List<Integer> jxNextVarsIndex = new ArrayList<>();
    private int environmentAssumptionsNumber;
    private int justiceGoalsNumber;
    public BDDPairing jxCurrToNext;
    public BDDPairing jxNextToCurr;

    /**
     * @param factory       BDD factory used in synthesis
     * @param sysActions    controllable action names
     * @param envActions    uncontrollable action names
     * @param lblVars
     * @param currVars      indices of current state variables
     * @param nextVars      indices of next state variables
     * @param plant
     * @param initialStates
     * @param winningStates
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
                int curr = currVars[i];
                int next = nextVars[i];
                pairCurrToNext.set(curr, next);
                mapCurrToNext.put(curr, next);  // ← Guardamos el mapping
            }
        } else {
            for (SymbolicPlant.SymbolicComponent c : plant.getComponents()) {
                int[] s = c.getStateVars();
                int[] ns = c.getNextStateVars();
                for (int k = 0; k < s.length; k++) {
                    int curr = s[k];
                    int next = ns[k];
                    pairCurrToNext.set(curr, next);
                    mapCurrToNext.put(curr, next); // ← Acá también
                }
            }
        }
    }

    // Helper to encode a justice index
    public BDD encodeJx(Integer val) {
        BDD result = factory.one();
        for (int b = 0; b < numJxBits; b++) {
            boolean bit = ((val >> b) & 1) == 1;
            result.andWith(bit ? jxVars.get(b).id() : jxVars.get(b).not());
        }
        return result;
    };

    public BDD encodeNextJx(Integer val){
        BDD result = factory.one();
        for (int b = 0; b < numJxBits; b++) {
            boolean bit = ((val >> b) & 1) == 1;
            result.andWith(bit ? nextJxVars.get(b).id() : nextJxVars.get(b).not());
        }
        return result;
    };

    /**
     * Extracts a symbolic controller from the stored fixpoint memory.
     */
    public SymbolicController buildController(GR1Memory mem, BDD z) {

        SymbolicController controllerSym = new SymbolicController(factory, plant);
        BDD controller = factory.zero();

        // Number of variables
        int numberOfVariables = currVars.length +  nextVars.length + lblVars.length;

        int n = mem.z_mem.length; // system justice sets
        justiceGoalsNumber = n;
        int m = (mem.x_mem[0][0][0] != null) ? mem.x_mem[0].length : 0; // may be 0
        environmentAssumptionsNumber = m;

        BDD tr12 = this.controllableTrans().or(this.uncontrollableTrans());


        // Define BDD variables for the justice counter jx
        jxNextToCurr = factory.makePair();
        jxCurrToNext = factory.makePair();
        numJxBits = (int) Math.ceil(Math.log(n) / Math.log(2));
        if(n==1)
            numJxBits = 1;

        int jxStartIndex = numberOfVariables /* choose a free var block start index */;
        factory.setVarNum((numJxBits*2)+numberOfVariables);
        for (int b = 0; b < numJxBits; b++) {
            int currIdx = jxStartIndex + b;
            int nextIdx = jxStartIndex + b + numJxBits;
            BDD curr = factory.ithVar(jxStartIndex + b);
            BDD next = factory.ithVar(jxStartIndex + b + numJxBits);

            jxVarsIndex.add(jxStartIndex+b);
            jxNextVarsIndex.add(jxStartIndex+b+numJxBits);

            jxVars.put(b, factory.ithVar(jxStartIndex + b));
            nextJxVars.put(b, factory.ithVar(jxStartIndex + b + numJxBits));

            // pairing next → curr
            jxNextToCurr.set(nextIdx, currIdx);

            // pairing curr → next (opcional pero suele ser útil)
            jxCurrToNext.set(currIdx, nextIdx);
        }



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

            BDD currentJx = encodeJx(j);      // (jx = j)
            BDD nextJxEq = encodeNextJx(jp1); // (next(jx) = jp1)
            BDD Ji2bdd = plant.getNextJi_sys().get(j);  // Ji(j,2) condition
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
            if (yj == null || yj.length == 0 || yj[1] == null) continue;

            // low := y[j][0]
            BDD low = yj[1].id();

            for (int r = 2; r < yj.length; r++) {
                if (yj[r] == null) break;

                // from := y[j][r] & !low
                BDD from = yj[r].and(low.not());

                // next(low)
                BDD nextLow = next(low);

                // (jx = j)
                BDD currentJx = encodeJx(j);      // (jx = j)

                // (next(jx) = j)
                BDD nextJxEq = encodeNextJx(j); // (next(jx) = jp1)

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

        for (int j = 0; j < n; j++) {
            // ---------- ρ3: maintain within x sets ----------
            if (m > 0 && mem.x_mem[j] != null) {
                BDD lowX = mem.y_mem[j][1].id();
                for (int r = 1; r < mem.y_mem[j].length; r++) {
                    for (int i = 0; i < m; i++) {
                        if (mem.x_mem[j][i] == null) continue;
                        BDD xjri = mem.x_mem[j][i][r];
                        if (xjri == null) continue;


                        // (jx = j)
                        BDD currentJx = encodeJx(j);      // (jx = j)

                        // (next(jx) = j)
                        BDD nextJxEq = encodeNextJx(j); // (next(jx) = jp1)
                        BDD notLowX = lowX.not().id();
                        BDD from = xjri.and(notLowX);
                        BDD Ji1bdd = plant.getJi_env().get(i).not().id();  // Ji(j,2) condition

                        // trans12 & from & next(low) & jx=j & next(jx)=j
                        BDD candidate = from.and(tr12)
                                .and(Ji1bdd)
                                .and(currentJx)
                                .and(next(xjri))
                                .and(nextJxEq);

                        controllerSym.disjunctTrans(candidate);

                        lowX.orWith(xjri.id());
                    }
                }
                lowX.free();
            }
        }

        symController = controllerSym;
        return controllerSym;
    }

    public MTSImpl<Long, String> getLTSController(){
        if (symController==null)
            throw new NullPointerException("You have to build symbolic controller first.");
        LTSCreator ltsCreator = new LTSCreator(factory, plant, currVars, nextVars, lblVars, this );
        return ltsCreator.getLTSFromTransBDD(symController.trans(), initialStates);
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
        // Build a variable pairing: currentVar -> nextVar
        BDDPairing pair = factory.makePair();

        BDD support = X.support();
        // For each component, map current state variable to its corresponding next variable
        for (SymbolicPlant.SymbolicComponent c : plant.getComponents()) {
            int[] s = c.getStateVars();       // current variables
            int[] ns = c.getNextStateVars();  // next variables

            for (int k = 0; k < s.length; k++) {
                int cur = s[k];
                int nxt = ns[k];
                boolean present = X.varProfile()[nxt] != 0;
                if(!present) {
                    pair.set(cur, nxt);
                }
            }
        }

        // Apply the renaming
        BDD res = X.replace(pair);
//        pair.free();  // free pairing resources if needed
        return res;
    }

    public List<Integer> getJxVars() { return jxVarsIndex; }
    public List<Integer> getNextJxVars() { return jxNextVarsIndex; }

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

    public BDDPairing getPairCurrToNext(){ return pairCurrToNext; }

    public Map<Integer, BDD> getJxPairing(){ return jxVars; }
    public Map<Integer, Integer> getMapCurrToNext() { return mapCurrToNext; }

    public int getJusticeGoalsNumber() {
        return justiceGoalsNumber;
    }

}
