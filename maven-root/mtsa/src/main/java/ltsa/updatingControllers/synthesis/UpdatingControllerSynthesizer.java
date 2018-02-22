package ltsa.updatingControllers.synthesis;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.UpdatingEnvironment;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;
import ltsa.lts.LTSOutput;
import ltsa.updatingControllers.structures.UpdatingControllerCompositeState;

import java.util.HashSet;
import java.util.Set;
import java.util.Vector;

/**
 * Better safety Update Created by lnahabedian on 22/02/18.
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

	private static void solveControlProblem(
            UpdatingControllerCompositeState uccs, UpdatingEnvironment updEnv, LTSOutput output) {

        MTS<Long, String> E_u = ControllerUtils.UpdateEnvironment2MTS(updEnv);
        Set<String> controllableActions = uccs.getUpdateGRGoal().getControllableActions();

        MTS<Long, String> safetyEnv = UpdatingControllerSafetySynthesizer.synthesizeSafety(uccs, output, E_u, controllableActions);

        safetyEnv = UpdatingControllerSafetySynthesizer.applyDontDoTwiceGoals(safetyEnv);

        output.outln("Environment states after safety: "+ (safetyEnv.getStates().size() -1));

        CompactState compactSafetyEnv = MTSToAutomataConverter.getInstance().convert(safetyEnv, "E_u||G(safety)", false);
//		CompactState compactMetaEnv = MTSToAutomataConverter.getInstance().convert(metaEnvironment, "meta E_u", false);
//		CompactState compactEnv = MTSToAutomataConverter.getInstance().convert(E_u, "E_u", false);

        Vector<CompactState> machines = new Vector<CompactState>();
        machines.add(compactSafetyEnv);
//		machines.add(compactMetaEnv);
//		machines.add(compactEnv);

        uccs.setMachines(machines);

        UpdatingControllerGRSynthesizer.synthesizeGR(compactSafetyEnv, uccs, safetyEnv, output);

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
//    private static Pair<List<Formula>, Set<Fluent>> getSafetyFormulas(ControllerGoalDefinition newGoalDef, LTSOutput output) {
//        Set<Fluent> safetyFluents = new HashSet<Fluent>();
//        List<Formula> safetyFormulas = new ArrayList<Formula>();
//        for (Symbol safetyDefinition : newGoalDef.getSafetyDefinitions()) {
//
//            output.outln("Processing formula for update: " + safetyDefinition.getName());
//            AssertDefinition def = AssertDefinition.getConstraint(safetyDefinition.getName());
//
//            if (def != null) {
//                safetyFormulas.add(FormulaUtils.adaptFormulaAndCreateFluents(def.getFormula(false), safetyFluents));
//
//            } else {
//                Diagnostics.fatal("Assertion not defined ["	+ safetyDefinition.getName() + "].");
//            }
//        }
//        return new Pair<List<Formula>,Set<Fluent>>(safetyFormulas,safetyFluents);
//    }

}
