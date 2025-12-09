package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import net.sf.javabdd.*;

import java.util.*;

/**
 * Rebuilds an explicit LTS from a symbolic transitions BDD
 * encoded with (currVars → labelVars → nextVars).
 *
 * All helper utilities included.
 */
public class LTSCreator {

    private final BDDFactory factory;
    private final SymbolicPlant plant;

    private final int[] currVars;
    private final int[] nextVars;
    private final int[] labelVars;

    private final BDDPairing pairNextToCurr;
    private final ControllerBuilder builder;

    public LTSCreator(
            BDDFactory factory,
            SymbolicPlant plant,
            int[] currVars,
            int[] nextVars,
            int[] labelVars, ControllerBuilder controllerBuilder) {

        this.factory = factory;
        this.plant = plant;
        this.currVars = currVars;
        this.nextVars = nextVars;
        this.labelVars = labelVars;
        this.builder = controllerBuilder;

        this.pairNextToCurr = factory.makePair();
        for (int i = 0; i < currVars.length; i++) {
            pairNextToCurr.set(nextVars[i], currVars[i]);
        }
    }

    //--------------------------------------------------------------------
    // MAIN PUBLIC API
    //--------------------------------------------------------------------

    public MTSImpl getLTSFromTransBDD(BDD trans, BDD initial) {

        List<Integer> jxVars = builder.getJxVars();
        Integer currentJx = 0;
        // 1) Estado inicial
        BDD initialJustice = builder.encodeJx(jxVars.get(currentJx));              // si ya lo tenés, usá el tuyo
        BDD initialTrans = trans.and(initial).and(initialJustice);

        // Obtenemos el estado actual
        long initialState = decodeState(initialTrans);

        // Construimos LTS
        MTSImpl lts = new MTSImpl(initialState);

        // 2) Cola de pendientes
        BDD nextStateToAdd = nextToCurrent(initialTrans, builder.getMapCurrToNext()); // shiftea next->current
        nextStateToAdd.andWith(jxExtractNextAndBuildCurr(initialTrans));


        Queue<BDD> pending = new ArrayDeque<>(Collections.singleton(nextStateToAdd));

        Set<Long> visited = new HashSet<>();
        visited.add(initialState);

        // 3) BFS simbólico
        while (!pending.isEmpty()) {
            BDD transToProcess = pending.poll();

            // Decodificar estado source
            long src = decodeState(transToProcess);

            // Decodificar destino y label
//            long dst  = decodeState(next(transToProcess));
//            String label = decodeLabel(transToProcess);
//            lts.addAction(label);
//            lts.addState(dst);
//            lts.addTransition(src, label, dst, MTS.TransitionType.REQUIRED);
//
//            // 4) Si no lo visitamos, lo expandimos
//            if (!visited.contains(dst)) {
//                visited.add(dst);
//
//                BDD nextJustice = decodeNextToCurrentJx(transToProcess);
//
//                // nextToCurrent ya lo tenés (mapping)
//                BDD nextTrans = nextJustice.and(nextToCurrent);
//
//                pending.add(nextTrans);
//            }
//            transToProcess.free();
        }

        return lts;
    }

    public BDD jxExtractNextAndBuildCurr(BDD bdd) {
        BDD result = factory.one();

        for (int b = 0; b < builder.numJxBits; b++) {
            int nextIdx = builder.getNextJxVars().get(b);
            int currIdx = builder.getJxVars().get(b);

            boolean value = getBitValue(bdd, nextIdx);

            BDD lit = value
                    ? factory.ithVar(currIdx)
                    : factory.nithVar(currIdx);

            result.andWith(lit);
        }

        return result;
    }

    private boolean getBitValue(BDD bdd, int varIdx) {
        BDD whenTrue = bdd.restrict(factory.ithVar(varIdx));
        boolean result = !whenTrue.isZero();
        whenTrue.free();
        return result;
    }

    private BDD nextToCurrent(BDD X, Map<Integer,Integer> currToNext) {
        BDD result = factory.one();

        // curr → next
        for (Map.Entry<Integer, Integer> e : currToNext.entrySet()) {
            int curr = e.getKey();    // ej: 2
            int next = e.getValue();  // ej: 4

            // Leemos el valor de la variable next en X
            boolean bit = X.and(factory.nithVar(next)).isZero();

            // Lo fijamos en la variable curr del nuevo BDD
            if (bit) {
                result = result.and(factory.ithVar(curr));
            } else {
                result = result.and(factory.nithVar(curr));
            }
        }

        return result;
    }

    private long decodeState(BDD cube) {
        long value = 0;

        BDDFactory f = cube.getFactory();

        // 1) Estado físico
        int[] stateVars = plant.getStateVars();
        for (int i = 0; i < stateVars.length; i++) {
            boolean bit = cube.restrict(f.ithVar(stateVars[i])).isOne();
            if (bit) value |= (1L << i);
        }

        // 2) Estado de justicia (append bits)
        List<Integer> jxVars = builder.getJxVars();
        int offset = stateVars.length;

        int j = 0;
        for (Integer var : jxVars) {
            boolean bit = cube.restrict(f.ithVar(var)).isOne();
            if (bit) {
                value |= (1L << (offset + j));
            }
            j++;
        }

        return value;
    }

    /**
     * Build explicit LTS from transitionsBDD.
     */
    public MTSImpl<Long, String> buildLTS(BDD transitionsBDD, BDD initialStates) {

        MTSImpl<Long, String> lts = new MTSImpl<>(0L);

        BDD remaining = transitionsBDD.id();

        while (!remaining.isZero()) {
            BDD sat = remaining.satOne();

            long from = decodeState(sat, currVars);
            long to   = decodeState(sat, nextVars);
            String lbl = decodeLabel(sat);

            lts.addState(from);
            lts.addState(to);
            lts.addAction(lbl);
            lts.addRequired(from, lbl, to);

            // remove this exact minterm
            BDD block = exactMinterm(sat);
            remaining.andWith(block.not());

            sat.free();
        }

        // choose initial from initialStates
        BDD s0 = initialStates.satOne();
        if (s0.isZero()) {
            throw new IllegalStateException("No initial states");
        }

        long init = decodeState(s0, currVars);
        lts.setInitialState(init);

        s0.free();
        remaining.free();

        return lts;
    }

    //--------------------------------------------------------------------
    // HELPERS
    //--------------------------------------------------------------------

    /**
     * Canonical decoding of a state forced/maybe on variables[]
     */
    public long decodeState(BDD sat, int[] vars) {
        long id = 0L;

        for (int i = 0; i < vars.length; i++) {
            int v = vars[i];

            BDD force1 = sat.and(factory.ithVar(v));
            boolean can1 = !force1.isZero();
            force1.free();

            if (!can1) {
                continue; // must be 0
            }

            BDD force0 = sat.and(factory.nithVar(v));
            boolean can0 = !force0.isZero();
            force0.free();

            if (!can0) {
                // forced to 1
                id |= (1L << i);
            }
            // else ambiguous -> canonical = 0
        }

        return id;
    }

    /**
     * Extract label ID from valuation of labelVars.
     */
    public String decodeLabel(BDD sat) {
        int id = 0;
        for (int i = 0; i < labelVars.length; i++) {
            int v = labelVars[i];

            BDD test = sat.and(factory.ithVar(v));
            boolean is1 = !test.isZero();
            test.free();

            if (is1) {
                id |= (1 << i);
            }
        }
        return plant.intToLabel.get(id);
    }

    /**
     * Build cube for quantified exist.
     */
    private BDD quantificationCube(int[] vars) {
        BDD cube = factory.one();
        for (int v : vars) {
            cube.andWith(factory.ithVar(v));
        }
        return cube;
    }

    /**
     * Existentially remove given vars.
     */
    public BDD existVars(BDD b, int[] vars) {
        BDD cube = quantificationCube(vars);
        BDD r = b.exist(cube);
        cube.free();
        return r;
    }

    /**
     * Existential remove label-vars & next-vars.
     */
    public BDD existLabelAndNext(BDD b) {
        int total = labelVars.length + nextVars.length;
        int[] elim = new int[total];
        System.arraycopy(labelVars, 0, elim, 0, labelVars.length);
        System.arraycopy(nextVars, 0, elim, labelVars.length, nextVars.length);
        return existVars(b, elim);
    }

    /**
     * Rename nextVars -> currVars.
     */
    public BDD renameNextToCurr(BDD b) {
        return b.replace(pairNextToCurr);
    }

    /**
     * Enumerate all valuations of vars[] in BDD.
     *
     * WARNING: exponential but useful for local exploration.
     */
    public List<boolean[]> enumerate(BDD set, int[] vars) {
        List<boolean[]> res = new ArrayList<>();
        enumerateRec(set.id(), vars, 0, new boolean[vars.length], res);
        return res;
    }

    private void enumerateRec(BDD cur, int[] vars, int i, boolean[] acc, List<boolean[]> out) {
        if (cur.isZero()) {
            cur.free();
            return;
        }
        if (i == vars.length) {
            out.add(Arrays.copyOf(acc, acc.length));
            cur.free();
            return;
        }

        int v = vars[i];

        // try v = 0
        BDD low = cur.and(factory.nithVar(v));
        if (!low.isZero()) {
            acc[i] = false;
            enumerateRec(low, vars, i + 1, acc, out);
        } else low.free();

        // try v = 1
        BDD high = cur.and(factory.ithVar(v));
        if (!high.isZero()) {
            acc[i] = true;
            enumerateRec(high, vars, i + 1, acc, out);
        } else high.free();

        cur.free();
    }

    /**
     * Build exact minterm BDD from sat-one valuation.
     * Removes ALL vars (curr+next+label) fixed to the specific minterm.
     */
    public BDD exactMinterm(BDD sat) {
        BDD block = factory.one();

        for (int v : allVars()) {
            BDD test1 = sat.and(factory.ithVar(v));
            boolean is1 = !test1.isZero();
            test1.free();

            if (is1) {
                block.andWith(factory.ithVar(v).id());
            } else {
                block.andWith(factory.nithVar(v).id());
            }
        }

        return block;
    }

    private int[] allVars() {
        int total = currVars.length + nextVars.length + labelVars.length;
        int[] all = new int[total];
        int k = 0;
        for (int v : currVars) all[k++] = v;
        for (int v : nextVars) all[k++] = v;
        for (int v : labelVars) all[k++] = v;
        return all;
    }

}
