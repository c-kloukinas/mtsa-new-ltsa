package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.MLPairwiseModelAbstraction;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;

import java.util.*;

public class TransitionComparisonHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {
    private final DirectedControllerSynthesisGR1<State, Action> dcs;
    private MLPairwiseModelAbstraction<State, Action> model;

    public TransitionComparisonHeuristic(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        this.dcs = dcs;

        try {
            model = new MLPairwiseModelAbstraction<>(dcs, modelPath);
        } catch (OrtException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void setInitialState(Compostate<State, Action> initial) {

    }

    @Override
    public boolean somethingLeftToExplore() {
        return false;
    }

    @Override
    public void expansionDone(Compostate<State, Action> first, HAction<Action> second, Compostate<State, Action> child) {

    }

    @Override
    public Pair<Compostate<State, Action>, HAction<Action>> getNextAction() {
        return null;
    }

    @Override
    public void notifyStateIsNone(Compostate<State, Action> state) {

    }

    @Override
    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {

    }

    @Override
    public void newState(Compostate<State, Action> state) {

//    public void eval(Compostate<State, Action> compostate) { // esto ya no se usaría
//        if (!compostate.isEvaluated()) {
//            compostate.setupRecommendations(); //initiliazing recommendations, necesary for compostates
//
//            // explore HAction and children
//            for(HAction<Action> action :compostate.getTransitions()){
//                Compostate<State, Action> child = dcs.buildCompostate(compostate, action);
//
//                int predicted_child_rank = this.predictRanking(compostate, action, child);
//
//                // esto es bastante horrible
//                HEstimate estimate = new HEstimate(1, new HDist(predicted_child_rank, 1));
//                compostate.addRecommendation(action, estimate);
//            }
//            compostate.rankRecommendations(); // TODO esto ordena no controlable primero, cambiarlo?
//            compostate.initRecommendations();
//        }
//    }
    }

    @Override
    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<Action> action, Compostate<State, Action> child) {

    }

    @Override
    public boolean fullyExplored(Compostate<State, Action> state) {
        return false;
    }

    @Override
    public void initialize(Compostate<State, Action> state) {

    }
}
