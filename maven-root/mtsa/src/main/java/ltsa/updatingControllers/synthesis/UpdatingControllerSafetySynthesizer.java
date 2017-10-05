package ltsa.updatingControllers.synthesis;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Vector;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.ControllerGoalDefinition;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.CompositionExpression;
import ltsa.lts.LTSOutput;
import ltsa.updatingControllers.UpdateConstants;
import ltsa.updatingControllers.structures.UpdatingControllerCompositeState;

import static ltsa.updatingControllers.UpdateConstants.START_NEW_SPEC;
import static ltsa.updatingControllers.UpdateConstants.STOP_OLD_SPEC;

/**
 * Created by lnahabedian on 06/07/16.
 */
public class UpdatingControllerSafetySynthesizer {


    public static CompositeState synthesizeSafety(UpdatingControllerCompositeState uccs, CompactState E_u, LTSOutput output) {

        Vector<CompactState> safetyMachines = new Vector<CompactState>();

        ControllerGoalDefinition pendingGoal = uccs.getUpdateSafetyGoals();
        safetyMachines.addAll(CompositionExpression.preProcessSafetyReqs(pendingGoal, output));
        safetyMachines = completeSafetyMachinesWithUncontrollables(uccs.getUpdateGRGoal().getControllableActions(), safetyMachines);
        safetyMachines.addAll(getDontDoTwiceGoals());
        safetyMachines.add(E_u);
        Collections.reverse(safetyMachines);

        CompositeState safetyComposition = new CompositeState(safetyMachines);
        safetyComposition.compose(output);
        return safetyComposition;

    }

    private static Vector<CompactState> completeSafetyMachinesWithUncontrollables(Set<String> controllableActions, Vector<CompactState> safetyMachines) {

        Vector<CompactState> result = new Vector<CompactState>();

        for (CompactState machine : safetyMachines) {
            MTS<Long, String> lts = AutomataToMTSConverter.getInstance().convert(machine);

            for(Long state : lts.getStates()) {
                for (Pair<String, Long> actionToState : lts.getTransitions(state, MTS.TransitionType.REQUIRED)) {
                    String action = actionToState.getFirst();
                    if (!action.equals(UpdateConstants.RECONFIGURE) && !action.equals(UpdateConstants.START_NEW_SPEC) &&
                            !action.equals(UpdateConstants.STOP_OLD_SPEC) && controllableActions.contains(action)) {

                        addOLDTransition(lts, state, action, actionToState.getSecond());
                    }
                }
            }

            result.add(MTSToAutomataConverter.getInstance().convert(lts, machine.getName()));
        }

        return result;

    }

    private static void relabel(MTS<Long, String> lts, Long state, String action, Long toState) {

        lts.removeRequired(state, action, toState);
        addOLDTransition(lts, state, action, toState);
    }

    private static void addOLDTransition(MTS<Long, String> lts, Long state, String action, Long toState) {
        String actionWithOld = action + UpdateConstants.OLD_LABEL;
        lts.addAction(actionWithOld);
        lts.addRequired(state, actionWithOld, toState);
    }

    public static void makeOldActionsUncontrollable(Set<String> controllableActions, MTS<Long, String> env) {

        Set<Fluent> fluentSet = new HashSet<Fluent>();
        fluentSet.add(UpdatingControllersUtils.beginFluent);

        FluentStateValuation<Long> beginUpdateValuation = FluentUtils.getInstance().buildValuation(env, fluentSet);

        for (Long state : env.getStates()) {
            if (! beginUpdateValuation.isTrue(state, UpdatingControllersUtils.beginFluent)) {

                List<Pair<String, Long>> toBeChanged = new ArrayList<Pair<String, Long>>();
                for (Pair<String, Long> action_toState : env.getTransitions(state, MTS.TransitionType.REQUIRED)) {
                    if (controllableActions.contains(action_toState.getFirst())) {
                        toBeChanged.add(action_toState);
                    }
                }
                for (Pair<String, Long> action_toState : toBeChanged) {
                    relabel(env, state, action_toState.getFirst(), action_toState.getSecond());
                }
            }
        }
        // If there's no transition with a controllable action, its .old action will not be present in env.
        for (String action : controllableActions) {
            if (UpdatingControllersUtils.isNotUpdateAction(action)) {
                env.addAction(action + UpdateConstants.OLD_LABEL);
            }
        }
    }

    public static Vector<CompactState> getDontDoTwiceGoals() {

        Vector<CompactState> dontDoTwiceMachines = new Vector<CompactState>();

        // add machines from models that specify that special events cant be done twice
        dontDoTwiceMachines.add(dontDoTwiceModel(STOP_OLD_SPEC));
        dontDoTwiceMachines.add(dontDoTwiceModel(START_NEW_SPEC));

        return dontDoTwiceMachines;
    }

    private static CompactState dontDoTwiceModel(String dontDoTwiceAction) {

        // states
        Long initialState = new Long(0);
        Long secondState = new Long(1);
        Long errorState = new Long(-1);

        // add states to model
        MTS<Long, String> model = new MTSImpl<Long, String>(initialState);
        model.addState(secondState);
        model.addState(errorState);

        // when I do the action twice I must go to ERROR
        model.addAction(dontDoTwiceAction);
        model.addRequired(initialState,dontDoTwiceAction,secondState);
        model.addRequired(secondState,dontDoTwiceAction,errorState);

        return MTSToAutomataConverter.getInstance().convert(model,"dontDo"+dontDoTwiceAction.toUpperCase());
    }

}
