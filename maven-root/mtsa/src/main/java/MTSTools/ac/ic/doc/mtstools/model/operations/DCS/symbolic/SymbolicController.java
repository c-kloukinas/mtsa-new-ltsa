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



    public void free() {
        initial.free();
        trans.free();
    }
}