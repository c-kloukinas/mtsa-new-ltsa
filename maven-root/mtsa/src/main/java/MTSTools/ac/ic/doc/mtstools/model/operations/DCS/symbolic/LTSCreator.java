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

    public LTSCreator(
            BDDFactory factory,
            SymbolicPlant plant,
            int[] currVars,
            int[] nextVars,
            int[] labelVars) {

        this.factory = factory;
        this.plant = plant;
        this.currVars = currVars;
        this.nextVars = nextVars;
        this.labelVars = labelVars;

        this.pairNextToCurr = factory.makePair();
        for (int i = 0; i < currVars.length; i++) {
            pairNextToCurr.set(nextVars[i], currVars[i]);
        }
    }

    //--------------------------------------------------------------------
    // MAIN PUBLIC API
    //--------------------------------------------------------------------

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
