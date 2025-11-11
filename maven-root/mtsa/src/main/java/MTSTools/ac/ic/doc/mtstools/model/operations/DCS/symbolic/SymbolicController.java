package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import net.sf.javabdd.BDD;
import net.sf.javabdd.BDDFactory;
import net.sf.javabdd.BDDPairing;

import java.util.List;
import java.util.Map;

/**
 * characterization of a set of possible controllers
 *
 * default: initial = FALSE and trans = FALSE
 *
 * @author ringert
 *
 */
public class SymbolicController {

    private SymbolicPlant plant;
    private BDDFactory factory;
    private BDD initial;
    private BDD trans;

    /**
     * creates a new controller from given BDDs (consumed)
     *
     */
    public SymbolicController(BDDFactory factory, SymbolicPlant plant) {
        this.factory = factory;
        this.initial = factory.zero();
        this.trans = factory.zero();
        this.plant = plant;
    }

    /**
     *
     * @return direct reference to BDD that describes inital states
     */
    public BDD initial() {
        return initial;
    }

    /**
     * sets the inital states
     *
     * @param init is used (don't modify or free)
     */
    public void setInit(BDD init) {
        this.initial = init;
    }

    /**
     *
     * @return direct reference to BDD that describes transitions
     */
    public BDD trans() {
        return trans;
    }

    /**
     * sets the transitions
     *
     * @param trans is used (don't modify or free)
     */
    public void setTrans(BDD trans) {
        this.trans = trans;
    }

    /**
     * adds moreTrans as a disjunction to current transitions
     *
     * @param moreTrans (BDD not freed)
     */
    public void disjunctTrans(BDD moreTrans) {
        trans.orWith(moreTrans.id());
    }

    public void disjunctTransWith(BDD moreTrans) {
        trans.orWith(moreTrans);
    }

    /**
     * restricts trans of controller to trans2
     *
     */
    public void conjunctTrans(BDD trans2) {
        trans.andWith(trans2.id());
    }

    public void conjunctTransWith(BDD trans2) {
        trans.andWith(trans2);
    }

    /**
     * <p>
     * This procedure return all states which the controller can reach in a single
     * step from given a set of state.
     * </p>
     *
     * @return The set of states which the controller can reach in a single step
     *         from the given states.
     */
//    public BDD succ(BDD from) {
//        return Env.succ(from, trans);
//    }
//
//    public BDD pred(BDD to) {
//        return Env.pred(trans, to);
//    }

    public void printSymbolicControllerTransitions(int limit) {
        System.out.println("=== Symbolic Controller Transitions (decoded) ===");
        List<SymbolicPlant.SymbolicComponent> comps = plant.getComponents();

        // For clarity, separate current and next variable indices
        int[] allVars = plant.getStateVars();
        int[] allNextVars = plant.getNextStateVars();

        // Iterate through satisfying assignments
        BDD sat = trans.id();
        int count = 0;

        while (!sat.isZero() && count < limit) {
            BDD minterm = sat.fullSatOne(); // get one satisfying assignment
            sat = sat.and(minterm.not());   // remove it

            // Decode current and next composed state
            StringBuilder sb = new StringBuilder();
            sb.append("Transition #").append(count).append("\n");

            String from = decodeComposedState(minterm, comps, false);
            String to   = decodeComposedState(minterm, comps, true);

            sb.append(from).append("  -->  ").append(to).append("\n");
            System.out.println(sb);

            count++;
        }

        sat.free();
    }

    private String decodeComposedState(BDD bdd, List<SymbolicPlant.SymbolicComponent> comps, boolean next) {
        StringBuilder sb = new StringBuilder("(");

        for (int i = 0; i < comps.size(); i++) {
            SymbolicPlant.SymbolicComponent c = comps.get(i);
            Map<Long, BDD> encodings = c.stateEncodings;

            Long decodedId = null;

            if (!next) {
                // decode using current-variable encodings
                for (Map.Entry<Long, BDD> e : encodings.entrySet()) {
                    BDD encodingBDD = e.getValue();
                    BDD inter = bdd.and(encodingBDD);
                    boolean match = !inter.isZero();
                    inter.free();
                    if (match) {
                        decodedId = e.getKey();
                        break;
                    }
                }
            } else {
                // decode using next-variable encodings by building a pairing and replacing
                int[] curVars = c.getStateVars();
                int[] nextVars = c.getNextStateVars();

                if (curVars.length != nextVars.length) {
                    throw new IllegalStateException("stateVars and nextStateVars length mismatch for component " + i);
                }

                BDDPairing pairing = factory.makePair(); // create empty pairing
                for (int b = 0; b < curVars.length; b++) {
                    pairing.set(curVars[b], nextVars[b]); // map current var -> next var
                }

                for (Map.Entry<Long, BDD> e : encodings.entrySet()) {
                    BDD encodingBDD = e.getValue();
                    BDD encodingNext = encodingBDD.replace(pairing); // now on next-vars
                    BDD inter = bdd.and(encodingNext);
                    boolean match = !inter.isZero();
                    inter.free();
                    encodingNext.free();
                    if (match) {
                        decodedId = e.getKey();
                        break;
                    }
                }
                // pairing not explicitly freed (no API), just let it be GC'd
            }

            sb.append("C").append(i).append(":");
            sb.append(decodedId != null ? decodedId : "?");
            if (i < comps.size() - 1) sb.append(", ");
        }

        sb.append(")");
        return sb.toString();
    }

    public void free() {
        initial.free();
        trans.free();
    }
}