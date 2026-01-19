package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlantMonolithic;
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
    enum BitValue {
        ZERO,
        ONE,
        FREE
    }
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
        BDD initialJustice = builder.encodeJx(currentJx);
        BDD initialTrans = trans.and(initial).and(initialJustice);

        BDD.BDDIterator transitionsIterator = initialTrans.iterator(initialTrans.support());
        Queue<BDD> pending = new ArrayDeque<>();
        MTSImpl lts = new MTSImpl(0L);
        BDD nextStateToAdd;
        Set<Long> visited = new HashSet<>();
        while (transitionsIterator.hasNext()){
            initialTrans = (BDD) transitionsIterator.next();
            // Obtenemos el estado actual
            long initialState = decodeState(initialTrans);

            // Construimos LTS
            lts.setInitialState(initialState);
            lts.addActions(plant.getAllActions());

            // 2) Cola de pendientes
            nextStateToAdd = nextToCurrent(initialTrans, builder.getMapCurrToNext()); // shiftea next->current
            nextStateToAdd.andWith(jxExtractNextAndBuildCurr(initialTrans));

            // Agrego transición al LTS
            Long firstDstState = decodeState(nextStateToAdd);
            String initialLabel = decodeLabel(initialTrans);
            lts.addAction(initialLabel);
            lts.addState(firstDstState);
            lts.addRequired(initialState, initialLabel, firstDstState);

            pending.add(trans.and(nextStateToAdd));
            visited.add(initialState);
            visited.add(firstDstState);
        }



        // 3) BFS simbólico
        while (!pending.isEmpty()) {
            BDD transitionsToProcess = pending.poll();
            transitionsIterator = transitionsToProcess.iterator(transitionsToProcess.support());

            while (transitionsIterator.hasNext()){

                BDD transToProcess = (BDD) transitionsIterator.next();
                // Decodificar estado source
                long src = decodeState(transToProcess);

                // Decodificar destino y label
                long dst  = decodeState(nextToCurrent(transToProcess, builder.getMapCurrToNext()).and(jxExtractNextAndBuildCurr(transToProcess)));
                String label = decodeLabel(transToProcess);
                lts.addAction(label);
                lts.addState(dst);
                lts.addState(src);

                lts.addRequired(src, label, dst);

                // 4) Si no lo visitamos, lo expandimos
                if (!visited.contains(dst)) {
                    visited.add(dst);

                    nextStateToAdd = nextToCurrent(transToProcess, builder.getMapCurrToNext()); // shiftea next->current
                    nextStateToAdd.andWith(jxExtractNextAndBuildCurr(transToProcess));
                    if(!trans.and(nextStateToAdd).isZero())
                        pending.add(trans.and(nextStateToAdd));
                }
            }

        }
        lts.removeUnreachableStates();
        return lts;
    }


    public BDD jxExtractNextAndBuildCurr(BDD bdd) {
        BDD result = factory.one();

        for (int b = 0; b < builder.numJxBits; b++) {
            int nextIdx = builder.getNextJxVars().get(b);
            int currIdx = builder.getJxVars().get(b);

            BitValue value = getBitValue(bdd, nextIdx);

            if (value != BitValue.FREE) {
                BDD lit = (value == BitValue.ONE)
                        ? factory.ithVar(currIdx)
                        : factory.nithVar(currIdx);

                result.andWith(lit);
            }
        }

        return result;
    }

    private BitValue getBitValue(BDD bdd, int varIdx) {
        BDD var = factory.ithVar(varIdx);

        BDD whenTrue  = bdd.restrict(var);
        BDD whenFalse = bdd.restrict(var.not());

        boolean satTrue  = !whenTrue.isZero();
        boolean satFalse = !whenFalse.isZero();

        whenTrue.free();
        whenFalse.free();
        var.free();

        if (satTrue && satFalse) {
            return BitValue.FREE;   // don't care
        } else if (satTrue) {
            return BitValue.ONE;
        } else if (satFalse) {
            return BitValue.ZERO;
        } else {
            throw new IllegalStateException("BDD insatisfiable");
        }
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

    private long decodeState(BDD sat) {
        long value = 0;
        BDD cube = sat.satOne();   // fija una valuación concreta

        BDDFactory f = cube.getFactory();

        // 1) Estado físico
        int[] stateVars = plant.getStateVars();
        for (int i = 0; i < stateVars.length; i++) {
            boolean bit = !cube.and(f.ithVar(stateVars[i])).isZero();
            if (bit) value |= (1L << i);
        }

        // 2) Estado de justicia (append bits)
        List<Integer> jxVars = builder.getJxVars();
        int offset = stateVars.length;

        int j = 0;
        for (Integer var : jxVars) {
            boolean bit = !cube.and(f.ithVar(var)).isZero();
            if (bit) {
                value |= (1L << (offset + j));
            }
            j++;
        }

        return value;
    }

    /**
     * Extract label ID from valuation of labelVars.
     */
    public String decodeLabel(BDD sat) {
        BDD cube = sat.satOne();   // fija una valuación concreta
        int id = 0;

        for (int i = 0; i < labelVars.length; i++) {
            int v = labelVars[i];

            BDD test = cube.and(factory.ithVar(v));
            boolean is1 = !test.isZero();
            test.free();
            if(is1)
                id |= (1 << i);   // i = peso del bit (LSB → MSB)
        }

        cube.free();
        return plant.getIntToLabel().get(id);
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
