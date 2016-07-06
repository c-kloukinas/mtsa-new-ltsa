package ltsa.updatingControllers.synthesis;

import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.model.language.*;
import MTSSynthesis.controller.game.gr.GRGameSolver;
import MTSSynthesis.controller.game.gr.GRRankSystem;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.gr.knowledge.KnowledgeGRGame;
import MTSSynthesis.controller.game.gr.knowledge.KnowledgeGRGameSolver;
import MTSSynthesis.controller.game.gr.perfect.PerfectInfoGRGameSolver;
import MTSSynthesis.controller.game.model.*;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import MTSSynthesis.controller.game.util.GRGameBuilder;
import MTSSynthesis.controller.game.util.GameStrategyToMTSBuilder;
import MTSSynthesis.controller.game.util.SubsetConstructionBuilder;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSSynthesis.controller.model.gr.GRGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.utils.GenericMTSToLongStringMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.ControllerGoalDefinition;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.*;
import ltsa.lts.Symbol;
import ltsa.lts.chart.util.FormulaUtils;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.updatingControllers.UpdateConstants;
import ltsa.updatingControllers.structures.UpdatingControllerCompositeState;

import java.io.IOException;
import java.util.*;
import java.util.Map.Entry;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Created by lnahabedian on 10/06/15.
 */
public class UpdatingControllerSynthesizer {

	public static void generateController(UpdatingControllerCompositeState uccs, LTSOutput output) {

        Set<String> contActions = uccs.getControllableActions();

		// set environment
		MTS<Long, String> oldC = uccs.getOldController();
		MTS<Long, String> oldE = uccs.getOldEnvironment();
//		MTS<Long, String> hatE = uccs.getHatEnvironment();
		MTS<Long, String> newE = uccs.getNewEnvironment();
//		List<Fluent> propositions = uccs.getUpdProperties();
		List<Fluent> oldPropositions = uccs.getOldPropositions();
		List<Fluent> newPropositions = uccs.getNewPropositions();
//		UpdatingEnvironmentGenerator updEnvGenerator = new UpdatingEnvironmentGenerator(oldC, oldE, hatE, newE, propositions);
		UpdatingEnvironmentGenerator updEnvGenerator = new UpdatingEnvironmentGenerator(oldC, oldE, newE, oldPropositions, newPropositions);
		updEnvGenerator.generateEnvironment(contActions, output);

		if (!uccs.debugModeOn() && uccs.getCheckTrace().isEmpty()) {

			try {
				solveControlProblem(uccs, updEnvGenerator, uccs.getNewGoalGR(), uccs.getNewGoalDef(), output);
			} catch (IOException e) {
				e.printStackTrace();
			}

		} else {
			if (!uccs.debugModeOn()) {
				// removed support for debugging
//				 updateHandler.checkMappingValue(uccs.getCheckTrace(), output);
			}
		}
	}

	private static void solveControlProblem(
			UpdatingControllerCompositeState uccs, UpdatingEnvironmentGenerator updEnvGenerator,
			GRControllerGoal<String> newGoalGR,
			ControllerGoalDefinition newGoalDef, LTSOutput output) throws IOException {

		MTS<Long, String> environment = updEnvGenerator.getUpdEnv(); // plain E_u
        Pair<List<Formula>,Set<Fluent>> safetyFormulasAndFluents = getSafetyFormulas(newGoalDef, output); // plain safety(G_u)
        List<Formula> safetyFormulas = safetyFormulasAndFluents.getFirst();
        Set<Fluent> goalFluents = safetyFormulasAndFluents.getSecond();

        fillTerminatingActions(environment.getActions(), goalFluents); // set the action events fluents terminating with any action

        Set<Fluent> specialFluentsAndActionFluents = new HashSet<Fluent>();
        specialFluentsAndActionFluents.addAll(UpdatingControllersUtils.UPDATE_FLUENTS); // bu, so, sn y reconf
        specialFluentsAndActionFluents.addAll(UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE); // fluents from events (fluents not defined in .lts)
		MTS<Long, String> metaEnvironment = ControllerUtils.removeTopStates(environment, specialFluentsAndActionFluents);

		output.outln("Environment states:"+ metaEnvironment.getStates().size());

        MTS<Long, String> safetyEnv = UpdatingControllerSafetySynthesizer.synthesizeSafety(metaEnvironment, goalFluents, safetyFormulas);

        output.outln("Environment states after safety: "+ safetyEnv.getStates().size());

        uccs.setUpdateEnvironment(safetyEnv);

        CompactState compactSafetyEnv = MTSToAutomataConverter.getInstance().convert(safetyEnv, "E_u||G(safety)", false);
//		CompactState compactMetaEnv = MTSToAutomataConverter.getInstance().convert(metaEnvironment, "meta E_u", false);
//		CompactState compactEnv = MTSToAutomataConverter.getInstance().convert(environment, "E_u", false);

        Vector<CompactState> machines = new Vector<CompactState>();
        machines.add(compactSafetyEnv);
//		machines.add(compactMetaEnv);
//		machines.add(compactEnv);
//		machines.add(stopAndStart.getFirst());
//		machines.add(stopAndStart.getSecond());

        uccs.setMachines(machines);

        UpdatingControllerGRSynthesizer.synthesizeGR(compactSafetyEnv, uccs, newGoalGR, safetyEnv, output);

        UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE.clear();

	}

    private static Pair<List<Formula>, Set<Fluent>> getSafetyFormulas(ControllerGoalDefinition newGoalDef, LTSOutput output) {
        Set<Fluent> safetyFluents = new HashSet<Fluent>();
        List<Formula> safetyFormulas = new ArrayList<Formula>();
        for (Symbol safetyDefinition : newGoalDef.getSafetyDefinitions()) {

            output.outln("Processing formula for update: " + safetyDefinition.getName());
            AssertDefinition def = AssertDefinition.getConstraint(safetyDefinition.getName());

            if (def != null) {
                safetyFormulas.add(FormulaUtils.adaptFormulaAndCreateFluents(def.getFormula(false), safetyFluents));

            } else {
                Diagnostics.fatal("Assertion not defined ["	+ safetyDefinition.getName() + "].");
            }
        }
        return new Pair<List<Formula>,Set<Fluent>>(safetyFormulas,safetyFluents);
    }

    private static void fillTerminatingActions(Set<String> actions, Set<Fluent> goalFluents) {

        Set<Fluent> resultantFluents = new HashSet<Fluent>();
        for (Fluent fl : UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE){

            goalFluents.remove(fl);

            Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> terminating = new HashSet<>();
            for (String action : actions){

                if (!action.equals(fl.getName().split("_a")[0])){
                    terminating.add(new SingleSymbol(action));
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
