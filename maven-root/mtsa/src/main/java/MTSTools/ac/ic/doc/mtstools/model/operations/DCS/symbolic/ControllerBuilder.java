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
    public SymbolicController buildLegalController(GR1Memory mem, BDD winningStates) {
        SymbolicController controllerSym = new SymbolicController(factory, plant);

        int n = mem.z_mem.length;
        justiceGoalsNumber = n;
        int m = (mem.x_mem != null && mem.x_mem[0] != null && mem.x_mem[0][0] != null) ?
                mem.x_mem[0][0].length : 0;
        environmentAssumptionsNumber = m;

        // Transiciones separadas
        BDD controllableTrans = this.controllableTrans();
        BDD uncontrollableTrans = this.uncontrollableTrans();
        BDD allTrans = controllableTrans.or(uncontrollableTrans);

        // Configurar jx variables (igual que antes)
        int numberOfVariables = currVars.length + nextVars.length + lblVars.length;
        numJxBits = (int) Math.ceil(Math.log(n) / Math.log(2));
        if (n == 1) numJxBits = 1;

        int jxStartIndex = numberOfVariables;
        factory.setVarNum((numJxBits * 2) + numberOfVariables);

        jxNextToCurr = factory.makePair();
        jxCurrToNext = factory.makePair();

        for (int b = 0; b < numJxBits; b++) {
            int currIdx = jxStartIndex + b;
            int nextIdx = jxStartIndex + b + numJxBits;

            jxVarsIndex.add(jxStartIndex + b);
            jxNextVarsIndex.add(jxStartIndex + b + numJxBits);

            jxVars.put(b, factory.ithVar(jxStartIndex + b));
            nextJxVars.put(b, factory.ithVar(jxStartIndex + b + numJxBits));

            jxNextToCurr.set(nextIdx, currIdx);
            jxCurrToNext.set(currIdx, nextIdx);
        }

        // ========== PASO 1: Agregar transiciones NO CONTROLABLES LEGALES ==========
        // Incluir TODAS las transiciones no controlables que mantienen en winningStates
        BDD safeUncontrollable = uncontrollableTrans
                .and(winningStates)
                .and(next(winningStates));

        // Para cada valor de jx, agregar con jx apropiado
        for (int j = 0; j < n; j++) {
            BDD transitionsWithJx = safeUncontrollable.and(encodeJx(j));

            if (transitionsWithJx.isZero()) continue;

            // Separar: ¿cumplen J_j^s o no?
            BDD Ji_sys_j = plant.getJi_sys().get(j); // EN CURRENT VARS

            // Versión en next vars para chequear estado destino
            BDD nextJi_sys_j = next(Ji_sys_j);

            BDD fulfillsGoal = transitionsWithJx.and(nextJi_sys_j);
            BDD notFulfillsGoal = transitionsWithJx.and(nextJi_sys_j.not());

            // Caso A: No cumple objetivo → mantener mismo jx
            if (!notFulfillsGoal.isZero()) {
                BDD sameJx = notFulfillsGoal.and(encodeNextJx(j));
                controllerSym.disjunctTrans(sameJx);
            }

            // Caso B: Cumple objetivo → avanzar jx
            if (!fulfillsGoal.isZero()) {
                int jp1 = (j + 1) % n;
                BDD advancedJx = fulfillsGoal.and(encodeNextJx(jp1));
                controllerSym.disjunctTrans(advancedJx);
            }
        }


        // ========== PASO 2: rho1 (igual pero solo con controlables) ==========
        for (int j = 0; j < n; j++) {
            int jp1 = (j + 1) % n;

            BDD currentJx = encodeJx(j);
            BDD nextJxEq = encodeNextJx(jp1);
            BDD Ji2bdd = plant.getNextJi_sys().get(j).id(); // J_j^s en next vars

            // Solo transiciones CONTROLABLES
            BDD term = currentJx
                    .and(winningStates)
                    .and(Ji2bdd)
                    .and(controllableTrans)  // ← SOLO CONTROLABLES
                    .and(next(winningStates))
                    .and(nextJxEq);

            controllerSym.disjunctTrans(term);

            currentJx.free();
            nextJxEq.free();
            Ji2bdd.free();
            term.free();
        }

        // ========== PASO 3: rho2 (con !low pero solo controlables) ==========
        for (int j = 0; j < n; j++) {
            BDD[] yj = mem.y_mem[j];
            if (yj == null || yj.length == 0 || yj[1] == null) continue;

            BDD low = yj[1].id(); // y[j][1]

            for (int r = 2; r < mem.r_max[j]; r++) {
                if (yj[r] == null) break;

                // from := y[j][r] & !low (manteniendo !low)
                BDD from = yj[r].and(low.not());

                if (from.isZero()) {
                    low.orWith(yj[r].id());
                    continue;
                }

                BDD nextLow = next(low);
                BDD currentJx = encodeJx(j);
                BDD nextJxEq = encodeNextJx(j);

                // Solo transiciones CONTROLABLES
                BDD candidate = from
                        .and(controllableTrans)  // ← SOLO CONTROLABLES
                        .and(nextLow)
                        .and(currentJx)
                        .and(nextJxEq);

                if (!candidate.isZero()) {
                    controllerSym.disjunctTrans(candidate);
                }

                low.orWith(yj[r].id());

                from.free();
                nextLow.free();
                currentJx.free();
                nextJxEq.free();
                candidate.free();
            }
            low.free();
        }

        // ========== PASO 4: rho3 (solo controlables) ==========
        for (int j = 0; j < n; j++) {
            if (m > 0 && mem.x_mem[j] != null) {
                BDD lowX = factory.zero();

                for (int r = 1; r < mem.r_max[j]; r++) {
                    for (int i = 0; i < m; i++) {
                        if (mem.x_mem[j][r] == null) continue;
                        BDD xjri = mem.x_mem[j][r][i];
                        if (xjri == null) continue;

                        // Mantener !lowX
                        BDD notLowX = lowX.not();
                        BDD from = xjri.and(notLowX);

                        if (from.isZero()) {
                            lowX = lowX.or(xjri);
                            continue;
                        }

                        // ¬J_i^e en CURRENT vars
                        BDD notJi_e = next(plant.getJi_env().get(i).not());

                        BDD currentJx = encodeJx(j);
                        BDD nextJxEq = encodeNextJx(j);

                        // Solo transiciones CONTROLABLES
                        BDD candidate = from
                                .and(controllableTrans)  // ← SOLO CONTROLABLES
                                .and(notJi_e)
                                .and(next(xjri))
                                .and(currentJx)
                                .and(nextJxEq);

                        if (!candidate.isZero()) {
                            controllerSym.disjunctTrans(candidate);
                        }

                        lowX = lowX.or(xjri);

                        from.free();
                        notLowX.free();
                        notJi_e.free();
                        currentJx.free();
                        nextJxEq.free();
                        candidate.free();
                    }
                }
                lowX.free();
            }
        }

        // ========== PASO 5 (NUEVO): Agregar TODAS las transiciones controlables faltantes ==========
        // Esto asegura que estados con única transición  la tengan
        ensureAtLeastOneTransition(controllerSym, winningStates, allTrans, controllableTrans);


        symController = controllerSym;
        return controllerSym;
    }

    /**
     * Asegura que cada estado en winningStates tenga al menos una transición controlable.
     * Solo agrega transiciones si el estado no tiene ninguna ya.
     */
    private void ensureAtLeastOneTransition(SymbolicController controllerSym,
                                            BDD winningStates,
                                            BDD allTrans,
                                            BDD controllableTrans) {

        // PASO 1: Encontrar TODOS los estados sin transiciones (eficiente)
        BDD[] statesWithoutTransPerJ = findAllStatesWithNoTransitions(controllerSym, winningStates);

        // PASO 2: Para cada j, agregar transiciones si faltan
        for (int j = 0; j < justiceGoalsNumber; j++) {
            BDD statesWithoutTrans = statesWithoutTransPerJ[j];

            if (statesWithoutTrans.isZero()) {
                statesWithoutTrans.free();
                continue;
            }

            // Agregar TODAS las transiciones controlables desde estos estados
            BDD transitionsToAdd = controllableTrans
                    .and(statesWithoutTrans)
                    .and(next(winningStates))
                    .and(this.plant.getNextJi_sys().get(j).not())
                    .and(encodeNextJx(j)); // Mantener mismo jx

            if (!transitionsToAdd.isZero()) {
                controllerSym.disjunctTrans(transitionsToAdd);
            }

            // Liberar
            statesWithoutTrans.free();
            transitionsToAdd.free();
        }
    }

    private BDD[] findAllStatesWithNoTransitions(SymbolicController controllerSym,
                                                 BDD winningStates) {
        BDD[] result = new BDD[justiceGoalsNumber];

        // PASO 1: Computar UNA VES los estados con transiciones
        BDD allStatesWithTransitions = factory.zero();
        if (controllerSym.trans() != null && !controllerSym.trans().isZero()) {
            // Cubo para eliminar variables (computar UNA VES)
            int totalSize = plant.getNextStateVars().length +
                    plant.getLblVars().length +
                    jxNextVarsIndex.size();

            int[] elimVars = new int[totalSize];
            int idx = 0;

            for (int v : plant.getNextStateVars()) elimVars[idx++] = v;
            for (int v : plant.getLblVars()) elimVars[idx++] = v;
            for (int i = 0; i < jxNextVarsIndex.size(); i++) elimVars[idx++] = jxNextVarsIndex.get(i);

            allStatesWithTransitions.orWith(controllerSym.trans().id());

            BDD elimCube = factory.buildCube(0, elimVars);
            for(int v : elimVars){
                allStatesWithTransitions = this.plant.eliminateVar(allStatesWithTransitions, v);
            }


            // allStatesWithTransitions = controllerSym.trans().exist(elimCube);
            elimCube.free();
        }

        // PASO 2: Para cada j, computar estados sin transiciones
        for (int j = 0; j < justiceGoalsNumber; j++) {
            BDD statesWithJx = winningStates.and(encodeJx(j));
            result[j] = statesWithJx.and(allStatesWithTransitions.not());
            statesWithJx.free();
        }

        // Liberar
        allStatesWithTransitions.free();

        return result;
    }

    /**
     * Agrega la primera transición controlable posible para cada estado sin transiciones.
     */
    /**
     * Agrega TODAS las transiciones controlables posibles.
     * Versión ultra-simple: solo agrega, sin verificar nada más.
     */
    private void addAllControllableTransitionsSimple(SymbolicController controllerSym,
                                                     BDD winningStates,
                                                     BDD controllableTrans) {

        // Para cada índice de justicia j
        for (int j = 0; j < justiceGoalsNumber; j++) {
            BDD currentJx = encodeJx(j);

            // Todas las transiciones controlables desde estados winning con jx=j
            BDD transitions = controllableTrans
                    .and(winningStates)
                    .and(currentJx)
                    .and(next(this.winningStates))
                    .and(encodeNextJx(j)); // Mantener mismo jx (lo más simple)

            if (!transitions.isZero()) {
                controllerSym.disjunctTrans(transitions);
            }

            currentJx.free();
            transitions.free();
        }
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
