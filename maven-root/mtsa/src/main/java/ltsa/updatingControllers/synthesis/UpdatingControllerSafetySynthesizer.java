package ltsa.updatingControllers.synthesis;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.*;
import ltsa.lts.chart.util.FormulaUtils;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.ui.StandardOutput;
import ltsa.updatingControllers.UpdateConstants;
import ltsa.updatingControllers.structures.UpdatingControllerCompositeState;

import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

import static ltsa.updatingControllers.UpdateConstants.START_NEW_SPEC;
import static ltsa.updatingControllers.UpdateConstants.STOP_OLD_SPEC;

/**
 * Created by lnahabedian on 06/07/16.
 */
public class UpdatingControllerSafetySynthesizer {

    private static Set<Fluent> embeddedFluents = new HashSet<>();

    public static MTS<Long, String> synthesizeSafety(UpdatingControllerCompositeState uccs, LTSOutput output, MTS<Long, String> E_u, Set<String> controllableActions) {

        embeddedFluents.clear();
        Set<Fluent> actualFormulaFluents = new HashSet<Fluent>();
        Formula actualFormula = null;
        Set<String> alphabet = E_u.getActions();
        MTS<Long, String> safetyEnvToBuild = E_u;
        for (Symbol safetyDefinition : uccs.getUpdateSafetyGoals().getSafetyDefinitions()) {

            output.outln("Processing formula for update: " + safetyDefinition.getName());
            output.outln("States in safety Environment: " + Integer.toString(safetyEnvToBuild.getStates().size()));
            AssertDefinition def = AssertDefinition.getConstraint(safetyDefinition.getName());

            if (def != null) {
                actualFormula = FormulaUtils.adaptFormulaAndCreateFluents(def.getFormula(false), actualFormulaFluents);

            } else {
                Diagnostics.fatal("Assertion not defined ["	+ safetyDefinition.getName() + "].");
            }

            fillTerminatingActions(alphabet, actualFormulaFluents); // set the action events fluents terminating with any action

            safetyEnvToBuild = synthesizeSafetyFormula(safetyEnvToBuild, actualFormulaFluents, actualFormula, controllableActions, output);

        }
        makeOldActionsUncontrollable(controllableActions,safetyEnvToBuild);
        return safetyEnvToBuild;
    }

    public static MTS<Long, String> synthesizeSafetyFormula(MTS<Long, String> safetyEnvToBuild, Set<Fluent> formulaFluents, Formula formula, Set<String> controllableActions, LTSOutput output) {

        Set<Fluent> fluentsToEmbed = new HashSet<Fluent>(formulaFluents);
        fluentsToEmbed.removeAll(embeddedFluents);
        MTS<Long, String> metaEnv = ControllerUtils.removeTopStates(safetyEnvToBuild, fluentsToEmbed);
        embeddedFluents.addAll(fluentsToEmbed);

        FluentStateValuation<Long> fluentStateValuation = buildValuations(metaEnv, formulaFluents);

        MTS<Long, String> safetyEnv = valuateSafety(formula, metaEnv, fluentStateValuation);

        return safetyEnv;

    }

    private static FluentStateValuation<Long> buildValuations(MTS<Long, String> metaEnv, Set<Fluent> fluents) {

        FluentStateValuation<Long> fsv = new FluentStateValuation<Long>(metaEnv.getStates());

        // BFS
        Queue<Long> toVisit = new LinkedList<Long>();
        Long firstState = new Long(metaEnv.getInitialState());
        toVisit.add(firstState);
        ArrayList<Long> discovered = new ArrayList<Long>();

        // add initially true fluents to the initial state
        for (Fluent fl : fluents){

            if (fl.isInitialValue()){
                fsv.addHoldingFluent(firstState,fl);
            }
        }

        while (!toVisit.isEmpty()) {
            Long actualInMetaEnv = toVisit.remove();
            if (!discovered.contains(actualInMetaEnv)) {
                discovered.add(actualInMetaEnv);

                for (Pair<String, Long> action_toStateInMetaEnv : metaEnv.getTransitions(actualInMetaEnv,MTS.TransitionType.REQUIRED)) {

                    String action = action_toStateInMetaEnv.getFirst();
                    Long toState = action_toStateInMetaEnv.getSecond();

//                    if (UpdatingControllersUtils.isOld(action)){
//                        action = UpdatingControllersUtils.withoutOld(action);
//                    }

                    // put same fluents from last state if not terminating
                    for(Fluent fl : fsv.getFluentsFromState(actualInMetaEnv)){

                        if (!fl.getTerminatingActions().contains(new SingleSymbol(action))){
                            fsv.addHoldingFluent(toState,fl);
                        }
                    }

                    // Check If a new fluent turns on
                    for (Fluent fl : fluents) {

                        if (fl.getInitiatingActions().contains(new SingleSymbol(action))) {
                            fsv.addHoldingFluent(toState, fl);
                        }
                    }

                    toVisit.add(toState);
                }
            }
        }

        return fsv;
    }

    private static MTS<Long, String> valuateSafety(Formula formula , MTS<Long, String> metaEnv, FluentStateValuation<Long> valuation) {

        HashSet<Long> errorStates = new HashSet<Long>();
        formulaToStateSet(errorStates, metaEnv.getStates(), formula, valuation);

        avoidRemovingStatesBeforeUpdate(metaEnv, errorStates); // Process that replaces tagging actions with .old

        MTS<Long, String> safetyEnv = applySafetyInEnvironment(metaEnv, errorStates);
        return safetyEnv;
    }

    private static void formulaToStateSet(Set<Long> toBuild, Set<Long> allStates, Formula formula, FluentStateValuation<Long> valuation) {

//        for (Formula formula : formula) {
        Set<Long> errorStates = new HashSet<>();
        for (Long state : allStates) {
            formulaToStateSet(errorStates, formula, state, valuation);
        }
        if (errorStates.isEmpty()) {
            Logger.getAnonymousLogger().log(Level.WARNING, "No state satisfies formula: " + formula);
        }
        toBuild.addAll(errorStates);
//        }
    }

    private static void formulaToStateSet(Set<Long> errorStates, Formula formula, Long state, FluentStateValuation<Long> valuation) {

        valuation.setActualState(state);
        if (formula.evaluate(valuation)) {
            errorStates.add(state);
        }
    }

    private static MTS<Long, String> applySafetyInEnvironment(MTS<Long, String> metaEnvironment, HashSet<Long> toBuild) {

        MTS<Long, String> result = new MTSImpl<Long, String>(metaEnvironment.getInitialState());

        for (Long state : metaEnvironment.getStates()) {
            result.addState(state);
            if (!toBuild.contains(state)){
                for (Pair<String, Long> transition : metaEnvironment.getTransitions(state, MTS.TransitionType.REQUIRED)) {

                    result.addState(transition.getSecond());
                    result.addAction(transition.getFirst());

                    result.addRequired(state, transition.getFirst(), transition.getSecond());
                }
            }

        }
        result.removeUnreachableStates();
        return result;

    }

    private static void avoidRemovingStatesBeforeUpdate(MTS<Long, String> metaEnv, HashSet<Long> errorStates) {

        Set<Fluent> fluentSet = new HashSet<Fluent>();
        fluentSet.add(UpdatingControllersUtils.beginFluent);

        FluentStateValuation<Long> beginUpdateValuation = FluentUtils.getInstance().buildValuation(metaEnv, fluentSet);

        Set<Long> notErrorStates = new HashSet<Long>();
        for (Long state : errorStates) {
            if (! beginUpdateValuation.isTrue(state, UpdatingControllersUtils.beginFluent)) {
                notErrorStates.add(state);
            }
        }
        errorStates.removeAll(notErrorStates);
    }


    private static void makeOldActionsUncontrollable(Set<String> controllableActions, MTS<Long, String> env) {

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
                    String action = action_toState.getFirst();
                    Long toState = action_toState.getSecond();
                    env.removeRequired(state, action, toState);
                    String actionWithOld = action + UpdateConstants.OLD_LABEL;
                    env.addAction(actionWithOld);
                    env.addRequired(state, actionWithOld, toState);
                }
            }
        }
        // add all .old accions to MTS so as to avoid problems while parallel composition
        // I think is useless but I want to keep the structure consistent
        for (String action : controllableActions) {
            if (UpdatingControllersUtils.isNotUpdateAction(action)) {
                env.addAction(action + UpdateConstants.OLD_LABEL);
            }
        }
    }

    public static MTS<Long, String> applyDontDoTwiceGoals(MTS<Long, String> SafetyEnv) {

        Vector<CompactState> machinesToCompose = new Vector<CompactState>();
        machinesToCompose.add(MTSToAutomataConverter.getInstance().convert(SafetyEnv, "safetyEnv"));

        // add machines from models that specify that special events cant be done twice
        machinesToCompose.add(dontDoTwiceModel(STOP_OLD_SPEC, SafetyEnv.getActions()));
        machinesToCompose.add(dontDoTwiceModel(START_NEW_SPEC, SafetyEnv.getActions()));

        CompositeState c = new CompositeState(machinesToCompose);
        c.compose(new StandardOutput());
        return AutomataToMTSConverter.getInstance().convert(c.composition);
    }

    private static CompactState dontDoTwiceModel(String dontDoTwiceAction, Set<String> alphabet) {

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

        // In state 0 and 1 we can signaled any action
        for(String action : alphabet){

            if (! action.equals(dontDoTwiceAction)){
                model.addAction(action);
                model.addRequired(initialState,action,initialState);
                model.addRequired(secondState,action,secondState);
            }
        }
        return MTSToAutomataConverter.getInstance().convert(model,"dontDo"+dontDoTwiceAction.toUpperCase());
    }

    /**
     * Event actions fluents are define as <"actionName",{}, false>. This method fill
     * the empty set with all actions from the alphabet but not the action "actionName".
     *
     * @param actions
     * @param goalFluents
     */
    private static void fillTerminatingActions(Set<String> actions, Set<Fluent> goalFluents) {

        Set<Fluent> resultantFluents = new HashSet<Fluent>();
        for (Fluent fl : UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE){

            goalFluents.remove(fl);

            Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> terminating = new HashSet<>();
            for (String action : actions){

                if (!action.equals(fl.getName().split("_a")[0])){
                    if (!action.equals("tau")) {
                        terminating.add(new SingleSymbol(action));
                    }
                }
            }

            Fluent resultantFl = new FluentImpl(fl.getName(), fl.getInitiatingActions(), terminating, fl.isInitialValue());
            resultantFluents.add(resultantFl);
            goalFluents.add(resultantFl);
        }

        UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE.clear();
        UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE.addAll(resultantFluents);
    }

}
