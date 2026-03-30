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
            int[] nextVars,
            SymbolicPlant plant,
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
        if (!(currVars != null && nextVars != null && currVars.length == nextVars.length)) {
            currVars = plant.getStateVars();
            nextVars = plant.getNextStateVars();
            assert(currVars != null && nextVars != null && currVars.length == nextVars.length);
        }
        for (int i = 0; i < currVars.length; i++) {
            int curr = currVars[i];
            int next = nextVars[i];
            pairCurrToNext.set(curr, next);
            mapCurrToNext.put(curr, next);  // ← Guardamos el mapping
        }

        // Esto lo cambie por lo de arriba para zafar de getComponents. Revisar
//        if (currVars != null && nextVars != null && currVars.length == nextVars.length) {
//            for (int i = 0; i < currVars.length; i++) {
//                int curr = currVars[i];
//                int next = nextVars[i];
//                pairCurrToNext.set(curr, next);
//                mapCurrToNext.put(curr, next);  // ← Guardamos el mapping
//            }
//        } else {
//            for (SymbolicPlantMonolithic.SymbolicComponent c : plant.getComponents()) {
//                int[] s = c.getStateVars();
//                int[] ns = c.getNextStateVars();
//                for (int k = 0; k < s.length; k++) {
//                    int curr = s[k];
//                    int next = ns[k];
//                    pairCurrToNext.set(curr, next);
//                    mapCurrToNext.put(curr, next); // ← Acá también
//                }
//            }
//        }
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
    public SymbolicController buildLegalController(GR1Memory mem, BDD winningStates, List<BDD> jiEnv, List<BDD> jiSys) {
        SymbolicController controllerSym = new SymbolicController(factory, plant);

        try {
            int n = jiSys.size();
            justiceGoalsNumber = n;
            int m = jiEnv.size();
            environmentAssumptionsNumber = m;

            // Transiciones separadas
            BDD allTrans = plant.getComposedTransitions().and(winningStates);

            // Configurar jx variables (igual que antes)
            int numberOfVariables = currVars.length + nextVars.length + lblVars.length;
            numJxBits = (int) Math.ceil(Math.log(n) / Math.log(2));
            if (n == 1) numJxBits = 1;

            int jxStartIndex = numberOfVariables;

            int requiredVars = (numJxBits * 2) + numberOfVariables;

            // Solo actualizamos si el requerimiento actual supera lo que la factory ya tiene
            if (requiredVars > factory.varNum()) {
                factory.setVarNum(requiredVars);
            } else {
                // Opcional: Log para debug
                // System.out.println("Factory ya tiene " + factory.varNum() + " variables, no se reduce a " + requiredVars);
            }
            //        factory.setVarNum((numJxBits * 2) + numberOfVariables);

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

            BDD[] encJ = new BDD[n];
            BDD[] encNextJ = new BDD[n];

            for (int j = 0; j < n; j++) {
                encJ[j] = encodeJx(j);
                encNextJ[j] = encodeNextJx(j);
            }
            BDD[] notJiEnv = new BDD[m];
            for (int i = 0; i < m; i++) {
                notJiEnv[i] = plant.getJi_env().get(i).not();
            }

            // ========== rho1 ==========
            BDD nextWin = plant.sourceToTarget(winningStates);
            BDD restrictedTrans = plant.getComposedTransitions().and(winningStates).and(nextWin);
            nextWin.free();
            BDD ctrlTrans = allTrans.id(); // si ya es solo controlable
            for (int j = 0; j < n; j++) {
                int jp1 = (j + 1) % n;

                BDD currentJx = encJ[j];
                BDD nextJxEq = encNextJ[jp1];
                BDD Ji2bdd = plant.getJi_sys().get(j);
                BDD term = currentJx
                        .and(restrictedTrans)
                        .and(nextJxEq)
                        .and(Ji2bdd)
                        .and(ctrlTrans);

                //            BDD term = currentJx
                //                    .and(nextJxEq)
                //                    .and(Ji2bdd)
                //                    .and(winningStates)
                //                    .and(ctrlTrans)
                //                    .and(nextWin);

                controllerSym.disjunctTrans(term);
                Ji2bdd.free();
                term.free();
            }
            ctrlTrans.free();

            // ========== rho2 ==========
            for (int j = 0; j < n; j++) {
                BDD[] yj = mem.y_mem[j];
                if (yj == null || yj.length == 0 || yj[1] == null) continue;

                BDD low = yj[0].id(); // y[j][1]
                BDD nextLow = plant.sourceToTarget(low); // inicial
                BDD currentJx = encJ[j];
                BDD nextJxEq = encNextJ[j];
                for (int r = 1; r < mem.r_max[j]; r++) {
                    if (yj[r] == null) break;

                    // from := y[j][r] & !low (manteniendo !low)
                    BDD from = yj[r].id();
                    from.andWith(low.not());

                    if (from.isZero()) {
                        low.orWith(yj[r].id());
                        continue;
                    }

                    BDD candidate = from
                            .and(currentJx)
                            .and(nextJxEq)
                            .and(nextLow)
                            .and(allTrans);

                    if (!candidate.isZero()) {
                        controllerSym.disjunctTrans(candidate);
                    }

                    low.orWith(yj[r].id());
                    nextLow.free();
                    nextLow = plant.sourceToTarget(low);

                    from.free();
                    candidate.free();
                }
                low.free();
            }

            // ========== rho3 ==========
            for (int j = 0; j < n; j++) {
                if (m > 0 && mem.x_mem[j] != null) {
                    BDD currentJx = encJ[j];
                    BDD nextJxEq = encNextJ[j];

                    BDD lowX = factory.zero();

                    for (int r = 0; r < mem.r_max[j]; r++) {
                        for (int i = 0; i < m; i++) {
                            if (mem.x_mem[j][r] == null) continue;
                            BDD xjri = mem.x_mem[j][r][i];
                            if (xjri == null) continue;

                            // from = xjri \ lowX
                            BDD from = xjri.id();
                            from.andWith(lowX.not());

                            if (from.isZero()) {
                                lowX.orWith(xjri.id());
                                from.free();
                                continue;
                            }

                            BDD nextX = plant.sourceToTarget(xjri);
                            if (!nextX.isZero()) {
                                BDD candidate = from
                                        .and(currentJx)
                                        .and(nextJxEq)
                                        .and(notJiEnv[i]) // ¬J_i^e en CURRENT vars
                                        .and(nextX)
                                        .and(allTrans);

                                if (!candidate.isZero()) {
                                    controllerSym.disjunctTrans(candidate);
                                }
                                candidate.free();
                            }

                            lowX = lowX.or(xjri);

                            from.free();
                        }
                    }
                    lowX.free();
                }
            }

            for (int j = 0; j < n; j++) {
                encJ[j].free();
                encNextJ[j].free();
            }

        } catch (OutOfMemoryError e) {
            System.err.println("OutOfMemoryError durante buildLegalController");
            System.err.println("Controlador parcialmente construido: " + controllerSym);

            // Liberar recursos BDD pendientes
            e.printStackTrace();
            throw e; // Relanzar para que el llamador también lo vea
        }
        symController = controllerSym;
        return controllerSym;
    }

    public MTSImpl<Long, String> getLTSController(){
        if (symController==null)
            throw new NullPointerException("You have to build symbolic controller first.");
        LTSCreator ltsCreator = new LTSCreator(factory, plant, currVars, nextVars, lblVars, this );
        return ltsCreator.getLTSFromTransBDD(symController.trans(), initialStates);
    }

    public List<Integer> getJxVars() { return jxVarsIndex; }
    public List<Integer> getNextJxVars() { return jxNextVarsIndex; }
    public Map<Integer, Integer> getMapCurrToNext() { return mapCurrToNext; }


}
