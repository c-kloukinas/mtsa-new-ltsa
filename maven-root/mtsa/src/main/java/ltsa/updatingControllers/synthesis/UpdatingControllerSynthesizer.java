package ltsa.updatingControllers.synthesis;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.UpdatingEnvironment;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.ControllerGoalDefinition;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.*;
import ltsa.lts.chart.util.FormulaUtils;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.updatingControllers.structures.UpdatingControllerCompositeState;

import java.util.*;

/**
 * Created by lnahabedian on 10/06/15.
 */
public class UpdatingControllerSynthesizer {

	public static void generateController(UpdatingControllerCompositeState uccs, LTSOutput output) {

		// set environment
		MTS<Long, String> oldC = uccs.getOldController();
        MTS<Long, String> mapping = uccs.getMapping();

        UpdatingEnvironmentGenerator updEnvGenerator = new UpdatingEnvironmentGenerator(oldC, mapping);
		updEnvGenerator.generateEnvironment();

        long tStart = System.currentTimeMillis();

        solveControlProblem(uccs, updEnvGenerator.getUpdEnv(), output);

        long tEnd = System.currentTimeMillis();
        long tDelta = tEnd - tStart;
        output.outln("DCU built in: " + tDelta +"ms");

	}

	private static void solveControlProblem(UpdatingControllerCompositeState uccs, UpdatingEnvironment updEnv, LTSOutput output) {

        CompactState E_u = buildUpdEnvWithUncontrollables(uccs.getUpdateGRGoal().getControllableActions(), updEnv);

        output.outln("Environment states:"+ updEnv.getStates().size());
        output.outln("Solving safety goals for the controller synthesis");

        Vector<CompactState> safetyMachines = new Vector<CompactState>();
        safetyMachines.add(E_u);

        ControllerGoalDefinition pendingGoal = uccs.getUpdateSafetyGoals();
        safetyMachines.addAll(CompositionExpression.preProcessSafetyReqs(pendingGoal, output));
        CompositeState c = new CompositeState(safetyMachines);
        c.compose(output);

        CompactState finishedSafetyEnv = UpdatingControllerSafetySynthesizer.getDontDoTwiceGoals(c.getComposition());

//        Pair<List<Formula>,Set<Fluent>> safetyFormulasAndFluents = getSafetyFormulas(uccs.getUpdateSafetyGoals(), output); // plain safety(G_u)
//        List<Formula> safetyFormulas = safetyFormulasAndFluents.getFirst();
//        Set<Fluent> goalFluents = safetyFormulasAndFluents.getSecond();
//
//        fillTerminatingActions(E_u.getActions(), goalFluents); // set the action events fluents terminating with any action
//
//        MTS<Long, String> metaEnvironment = ControllerUtils.removeTopStates(E_u, goalFluents);

//        MTS<Long, String> safetyEnv = UpdatingControllerSafetySynthesizer.synthesizeSafety(metaEnvironment, goalFluents, safetyFormulas, uccs.getUpdateGRGoal().getControllableActions());

        output.outln("Environment states after safety: "+ (finishedSafetyEnv.states.length -1));

        Vector<CompactState> machines = new Vector<CompactState>();
        machines.add(finishedSafetyEnv);
		//machines.addAll(safetyMachines);

        uccs.setMachines(machines);

        UpdatingControllerGRSynthesizer.synthesizeGR(finishedSafetyEnv, uccs, AutomataToMTSConverter.getInstance().convert(finishedSafetyEnv), output);

//        if (uccs.getComposition() == null){
//            output.outln("Running in debug mode");
//            machines.clear();
//            machines.add(compactEnv); // 0
//            uccs.setComposition(machines.get(0));
//
//        }

        UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE.clear();

	}

    /**
     *  get the list of safety formulas from old and new and the set of propositions used in every formula
     *
     * @param newGoalDef
     * @param output
     * @return
     */
    private static Pair<List<Formula>, Set<Fluent>> getSafetyFormulas(ControllerGoalDefinition newGoalDef, LTSOutput output) {
        Set<Fluent> safetyFluents = new HashSet<Fluent>();
        List<Formula> safetyFormulas = new ArrayList<Formula>();
        for (Symbol safetyDefinition : newGoalDef.getSafetyDefinitions()) {

            output.outln("Processing formula for update: " + safetyDefinition.getName());
            AssertDefinition def = AssertDefinition.getConstraint(safetyDefinition.getName());

            if (def != null) {
                safetyFormulas.add(FormulaUtils.adaptFormulaAndCreateFluents(def.getFormula(false), safetyFluents));
                // do something here for apply safety per formula

            } else {
                Diagnostics.fatal("Assertion not defined ["	+ safetyDefinition.getName() + "].");
            }
        }
        return new Pair<List<Formula>,Set<Fluent>>(safetyFormulas,safetyFluents);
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

    public static MTS<Long, String> UpdateEnvironment2MTS(UpdatingEnvironment lts) {
        MTS<Long, String> mts = new MTSImpl<Long, String>(lts.getInitialState());
        mts.addStates(lts.getStates());
        mts.addActions(lts.getActions());

        for (Long from : lts.getStates()) {
            for (Pair<String, Long> action_to : lts.getTransitionsFrom(from)) {
                String action = action_to.getFirst();
                Long to = action_to.getSecond();

                mts.addRequired(from, action, to);
            }
        }
        return mts;
    }

    public static CompactState buildUpdEnvWithUncontrollables(Set<String> controllableActions, UpdatingEnvironment lts) {

        MTS<Long, String> updateEnv = UpdateEnvironment2MTS(lts);
        UpdatingControllerSafetySynthesizer.makeOldActionsUncontrollable(controllableActions, updateEnv);

        return MTSToAutomataConverter.getInstance().convert(updateEnv, "UpdatingEnvironment", false);
    }

}
