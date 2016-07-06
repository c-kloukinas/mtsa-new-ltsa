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
 * Created by Victor Wjugow on 10/06/15.
 */
public class UpdatingControllerSynthesizer {

	/**
	 *
	 * @param uccs
	 * @param output
	 * @author leanaha
	 */
	public static void generateController(
			UpdatingControllerCompositeState uccs, LTSOutput output) {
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
        fillTerminatingActions(environment.getActions()); // set the action events fluents terminating with any action

        Set<Fluent> specialFluentsAndActionFluents = new HashSet<Fluent>();
        specialFluentsAndActionFluents.addAll(UpdatingControllersUtils.UPDATE_FLUENTS); // bu, so, sn y reconf
        specialFluentsAndActionFluents.addAll(UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE); // fluents from events (fluents not defined in .lts)
		MTS<Long, String> metaEnvironment = ControllerUtils.removeTopStates(environment, specialFluentsAndActionFluents);

		output.outln("Environment states:"+ metaEnvironment.getStates().size());

        Pair<FluentStateValuation<Long>,Set<Long>> rarePair = buildValuations(metaEnvironment,safetyFormulasAndFluents.getSecond());
        FluentStateValuation<Long> fluentStateValuation = rarePair.getFirst();
        Set<Long> eParallelCStates = rarePair.getSecond();

        /*
		Pair<Map<Long, ArrayList<Boolean>>, HashSet<Long>> rarePair = buildValuationsManually(environment, metaEnvironment, updEnvGenerator);

		ArrayList<Fluent> propositionsForMapping = (ArrayList<Fluent>) updEnvGenerator.getPropositionsForMapping();
		FluentStateValuation<Long> fluentStateValuation = buildFluentStateValuation(metaEnvironment, valuation, propositionsForMapping);
        */

        // I think this code is useless because for synthesising safety controllable actions are useless
		makeOldActionsUncontrollable(newGoalGR.getControllableActions(), eParallelCStates, metaEnvironment);

//        addActionFluentsValuation(fluentStateValuation, metaEnvironment);

		MTS<Long, String> safetyEnv = valuateSafety(safetyFormulasAndFluents.getFirst(), metaEnvironment, fluentStateValuation);

//		Pair<CompactState,CompactState> stopAndStart = getDontDoTwiceGoals(metaEnvironment, output);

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
		
		output.outln("Synthezising GR");
		if (compactSafetyEnv.isNonDeterministic()){
			output.outln("Environment after safety is non-deterministic");
			output.outln("Solving a non-deterministic controller synthesis");
			nonBlockingGR(uccs, newGoalGR, output, safetyEnv);
		} else {
			output.outln("Environment after safety is deterministic");
			output.outln("Solving a deterministic controller synthesis");
			synthesizeGRDeterministic(uccs, newGoalGR, output, safetyEnv);
		}
		
	}

    private static Pair<FluentStateValuation<Long>,Set<Long>> buildValuations(MTS<Long, String> metaEnv, Set<Fluent> fluents) {

        FluentStateValuation<Long> fsv = new FluentStateValuation<Long>(metaEnv.getStates());
        Set<Long> eParallelCStates = new HashSet<Long>();

        // BFS
        Queue<Long> toVisit = new LinkedList<Long>();
        Long firstState = new Long(metaEnv.getInitialState());
        eParallelCStates.add(firstState);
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

                    boolean eParallelCFlag = false;

                    String action = action_toStateInMetaEnv.getFirst();
                    Long toState = action_toStateInMetaEnv.getSecond();

                    // put same fluents from last state if not terminating
                    for(Fluent fl : fsv.getFluentsFromState(actualInMetaEnv)){

                        if (!fl.getTerminatingActions().contains(action)){
                            fsv.addHoldingFluent(toState,fl);
                            eParallelCFlag = isEParallelCState(fl);

                        }
                    }

                    // Check If a new fluent turns on
                    for (Fluent fl : fluents) {

                        if (fl.getInitiatingActions().contains(action)) {
                            fsv.addHoldingFluent(toState, fl);
                            eParallelCFlag = isEParallelCState(fl);
                        }
                    }

                    // add state if is a state from E || C
                    if (eParallelCFlag) {
                        eParallelCStates.add(toState);
                    }

                    toVisit.add(toState);
                }
            }
        }

        return new Pair(fsv,eParallelCStates);
    }

    private static boolean isEParallelCState(Fluent fl) {

        return fl.getName().equals(new String("BeginUpdate"));


    }

    private static void fillTerminatingActions(Set<String> actions) {

        Set<Fluent> resultantFluents = new HashSet<Fluent>();
        for (Fluent fl : UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE){

            Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> terminating = new HashSet<>();
            for (String action : actions){

                if (!action.equals(fl.getName().split("_a")[0])){
                    terminating.add(new SingleSymbol(action));
                }
            }

            Fluent resultantFl = new FluentImpl(fl.getName(), fl.getInitiatingActions(), terminating, fl.isInitialValue());
            resultantFluents.add(resultantFl);
        }

        UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE.clear();
        UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE.addAll(resultantFluents);
    }

    private static void addActionFluentsValuation(FluentStateValuation<Long> fsv, MTS<Long, String> metaEnv) {

        HashMap<String, Fluent> actionEventsFluents = new HashMap<String, Fluent>();

        for (Fluent fl : UpdatingControllersUtils.ACTION_FLUENTS_FOR_UPDATE){
            String label = fl.getName().split("_a")[0];
            actionEventsFluents.put(label, fl);
        }

        // BFS
        Queue<Long> toVisit = new LinkedList<Long>();
        Long firstState = new Long(metaEnv.getInitialState());
        toVisit.add(firstState);
        ArrayList<Long> discovered = new ArrayList<Long>();

        while (!toVisit.isEmpty()) {
            Long actualInMetaEnv = toVisit.remove();
            if (!discovered.contains(actualInMetaEnv)) {
                discovered.add(actualInMetaEnv);

                for (Pair<String, Long> action_toStateInMetaEnv : metaEnv.getTransitions(actualInMetaEnv, MTS.TransitionType.REQUIRED)) {

                    String action = action_toStateInMetaEnv.getFirst();
                    Long toState = action_toStateInMetaEnv.getSecond();

                    if (actionEventsFluents.containsKey(action)){
                        Fluent fl = actionEventsFluents.get(action);
                        fsv.addHoldingFluent(toState, fl);
                    }

                    toVisit.add(toState);
                }
            }
        }
    }

    private static void nonBlockingGR(UpdatingControllerCompositeState uccs, GRControllerGoal<String> newGoalGR, LTSOutput output, MTS<Long, String> safetyEnv) {
		
		KnowledgeGRGame<Long, String> game;
		GRGoal<Set<Long>> grGoal;
		MTS<Set<Long>, String> perfectInfoGame;
		SubsetConstructionBuilder<Long, String> subsetConstructionBuilder;
		
		FluentUtils fluentUtils = FluentUtils.getInstance();

		subsetConstructionBuilder = new SubsetConstructionBuilder<Long, String>(safetyEnv);
		
		perfectInfoGame = subsetConstructionBuilder.build();
		
		FluentStateValuation<Set<Long>> valuation = fluentUtils.buildValuation(perfectInfoGame, newGoalGR.getFluents());
		Assumptions<Set<Long>> assumptions = formulasToAssumptions(perfectInfoGame.getStates(), newGoalGR.getAssumptions(), valuation);
		Guarantees<Set<Long>> guarantees = formulasToGuarantees(perfectInfoGame.getStates(), newGoalGR.getGuarantees(), valuation);
		Set<Set<Long>> faults = new HashSet<Set<Long>>();
		
		grGoal = new GRGoal<Set<Long>>(guarantees, assumptions, faults, newGoalGR.isPermissive());
		Set<Set<Long>> initialStates = new HashSet<Set<Long>>();
		Set<Long> initialState = new HashSet<Long>();
		initialState.add(safetyEnv.getInitialState());
		initialStates.add(initialState);
		
		game = new KnowledgeGRGame<Long, String>(initialStates, safetyEnv, perfectInfoGame, newGoalGR.getControllableActions(), grGoal);
		
		GRRankSystem<Set<Long>> system = new GRRankSystem<Set<Long>>(game.getStates(), grGoal.getGuarantees(), grGoal.getAssumptions(), grGoal.getFailures());

		KnowledgeGRGameSolver<Long, String> solver = new KnowledgeGRGameSolver<Long, String>(game, system);
		solver.solveGame();

		if (solver.isWinning(perfectInfoGame.getInitialState())) {
			Strategy<Set<Long>, Integer> strategy = solver.buildStrategy();

			Set<Pair<StrategyState<Set<Long>, Integer>, StrategyState<Set<Long>, Integer>>> worseRank = solver.getWorseRank();
			MTS<StrategyState<Set<Long>, Integer>, String> result = GameStrategyToMTSBuilder.getInstance().buildMTSFrom(perfectInfoGame, strategy, worseRank);

			result.removeUnreachableStates();
			LTSAdapter<StrategyState<Set<Long>, Integer>, String> ltsAdapter = new LTSAdapter<StrategyState<Set<Long>,Integer>, String>(result, TransitionType.POSSIBLE);
			MTS<StrategyState<Set<Long>, Integer>, String> synthesised  = new MTSAdapter<StrategyState<Set<Long>,Integer>, String>(ltsAdapter);
			MTS<Long, String> plainController = new GenericMTSToLongStringMTSConverter<StrategyState<Set<Long>, Integer>, String>().transform(synthesised);

			output.outln("Controller [" + plainController.getStates().size() + "] generated successfully.");
			CompactState compactState = MTSToAutomataConverter.getInstance().convert(plainController, uccs.getName(), false);
			uccs.setComposition(compactState);
		} else {
			output.outln("There is no controller for model " + uccs.name + " for the given setting.");
			uccs.setComposition(null);		
		}
	}

	private static void synthesizeGRDeterministic(UpdatingControllerCompositeState uccs, GRControllerGoal<String> newGoalGR, LTSOutput output, MTS<Long, String> safetyEnv) {
		GRGame<Long> game;

		game = new GRGameBuilder<Long, String>().buildGRGameFrom(safetyEnv,newGoalGR);
		GRRankSystem<Long> system = new GRRankSystem<Long>(game.getStates(),game.getGoal().getGuarantees(),
				game.getGoal().getAssumptions(), game.getGoal().getFailures());
		PerfectInfoGRGameSolver<Long> solver = new PerfectInfoGRGameSolver<Long>(game, system);
		solver.solveGame();
		
		if (solver.isWinning(safetyEnv.getInitialState())) {
			Strategy<Long, Integer> strategy = solver.buildStrategy();
			GRGameSolver<Long> grSolver = (GRGameSolver<Long>) solver;
			Set<Pair<StrategyState<Long, Integer>, StrategyState<Long, Integer>>> worseRank = grSolver.getWorseRank();
			MTS<StrategyState<Long, Integer>, String> result = GameStrategyToMTSBuilder.getInstance().buildMTSFrom(safetyEnv, strategy, worseRank, newGoalGR.getLazyness());

			if (result == null) {
				output.outln("There is no controller for model " + uccs.name + " for the given setting.");
				uccs.setComposition(null);
			} else {
				GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String> transformer = new GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String>();
				MTS<Long, String> plainController = transformer.transform(result);

				output.outln("Controller [" + plainController.getStates().size() + "] generated successfully.");
				CompactState convert = MTSToAutomataConverter.getInstance().convert(plainController, uccs.getName());
				uccs.setComposition(convert);
			}
		} else {
			output.outln("There is no controller for model " + uccs.name + " for the given setting.");
			uccs.setComposition(null);
		}
		
	}

	public static Pair<CompactState,CompactState> getDontDoTwiceGoals(MTS<Long, String> env, LTSOutput output) {

		CompositeState stop = new CompositeState();
		CompositeState start = new CompositeState();
		try {
			stop = MTSCompiler.getInstance().compileCompositeState("DONT1", "DONT1 = (stopOldSpec -> stopOldSpec -> ERROR).");
			start = MTSCompiler.getInstance().compileCompositeState("DONT2", "DONT2 = (startNewSpec -> startNewSpec -> ERROR).");

		} catch (IOException e){
			output.outln(e.getMessage());
			e.printStackTrace();
		}

		CompactState csStop = stop.getComposition();
		csStop.name = "DONT_DROP_OLD_TWICE";
		CompactState csStart = start.getComposition();
		csStart.name = "DONT_START_NEW_TWICE";

		Pair<CompactState,CompactState> pair = new Pair<CompactState,CompactState>(csStop,csStart);
		return pair;
	}


	private static MTS<Long, String> valuateSafety(List<Formula> safetyFormulas , MTS<Long, String> metaEnvironment, FluentStateValuation<Long> fluentStateValuation) {

		HashSet<Long> toBuild = new HashSet<Long>();
		formulaToStateSet(toBuild, metaEnvironment.getStates(), safetyFormulas,	fluentStateValuation);
		
		MTS<Long, String> safetyEnv = applySafetyInEnvironment(metaEnvironment, toBuild);
		return safetyEnv;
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

	private static void formulaToStateSet(Set<Long> toBuild, Set<Long> allStates, List<Formula> formulas, FluentStateValuation<Long> valuation) {

		for (Formula formula : formulas) {
            for (Long state : allStates) {
				formulaToStateSet(toBuild, formula, state, valuation);
			}
			if (toBuild.isEmpty()) {
				Logger.getAnonymousLogger().log(Level.WARNING, "No state satisfies formula: " + formula);
			}
		}
	}

	private static void formulaToStateSet(Set<Long> toBuild, Formula formula, Long state, FluentStateValuation<Long> valuation) {
		
		valuation.setActualState(state);
		if (formula.evaluate(valuation)) {
			toBuild.add(state);
		}
	}

	private static FluentStateValuation<Long> buildFluentStateValuation(
			MTS<Long, String> metaEnvironment,
			Map<Long, ArrayList<Boolean>> valuation,
			ArrayList<Fluent> propositions) {
		FluentStateValuation<Long> fluentValuation = new FluentStateValuation<Long>(
				metaEnvironment.getStates());
		for (Entry<Long, ArrayList<Boolean>> valuationEntry : valuation
				.entrySet()) {

			ArrayList<Boolean> thisValuation = valuationEntry.getValue();
			for (int i = 0; i < thisValuation.size(); i++) {
				if (thisValuation.get(i) && i < propositions.size()) {
					fluentValuation.addHoldingFluent(valuationEntry.getKey(),
							propositions.get(i));
				} else if (thisValuation.get(i) && i == propositions.size()) {
					fluentValuation.addHoldingFluent(valuationEntry.getKey(),
							UpdatingControllersUtils.beginFluent);
				} else if (thisValuation.get(i) && i == propositions.size() + 1) {
					fluentValuation.addHoldingFluent(valuationEntry.getKey(),
							UpdatingControllersUtils.stopFluent);
				} else if (thisValuation.get(i) && i == propositions.size() + 2) {
					fluentValuation.addHoldingFluent(valuationEntry.getKey(),
							UpdatingControllersUtils.startFluent);
				} else if (thisValuation.get(i) && i == propositions.size() + 3) {
					fluentValuation.addHoldingFluent(valuationEntry.getKey(),
							UpdatingControllersUtils.reconFluent);
				}
			}
		}
		return fluentValuation;
	}

	// order is: {OriginalFluents, begin, stopOld, startNew, reconfig}
	private static Pair<Map<Long, ArrayList<Boolean>>, HashSet<Long>> buildValuationsManually(
			MTS<Long, String> env, MTS<Long, String> metaEnv,
			UpdatingEnvironmentGenerator updEnvGenerator) {

		Map<Long, ArrayList<Boolean>> resultantValuation = new HashMap<Long, ArrayList<Boolean>>();
		Map<Long, Long> statesMapping = new HashMap<Long, Long>();
		HashSet<Long> eParallelCStates = new HashSet<Long>();

		statesMapping.put(metaEnv.getInitialState(), env.getInitialState());
		ArrayList<Boolean> initialValuation = new ArrayList<Boolean>(updEnvGenerator.getOldValuation(env.getInitialState()));
		initialValuation.add(false); // initial State beginUpdate is false
		initialValuation.add(false); // initial State stopOld is false
		initialValuation.add(false); // initial State startNew is false
		initialValuation.add(false); // initial State reconfig is false
		resultantValuation.put(metaEnv.getInitialState(), initialValuation);
		// BFS
		Queue<Long> toVisit = new LinkedList<Long>();
		Long firstState = new Long(metaEnv.getInitialState());
		toVisit.add(firstState);
		ArrayList<Long> discovered = new ArrayList<Long>();

		while (!toVisit.isEmpty()) {
			Long actualInMetaEnv = toVisit.remove();
			if (!discovered.contains(actualInMetaEnv)) {
				discovered.add(actualInMetaEnv);

				if (updEnvGenerator.isEParrallelCState(statesMapping.get(actualInMetaEnv))) {
					ArrayList<Boolean> valuation = new ArrayList<Boolean>(updEnvGenerator.getOldValuation(statesMapping.get(actualInMetaEnv)));
					valuation.add(false); // beginUpdate is false in E||C
					valuation.add(false); // stopOldSpec is false in E||C
					valuation.add(false); // startNewSpec is false in E||C
					valuation.add(false); // reconfigure is false in E||C
					resultantValuation.put(actualInMetaEnv, valuation);
					eParallelCStates.add(actualInMetaEnv);

				} else if (updEnvGenerator.isOldEnvironmentState(statesMapping.get(actualInMetaEnv))) {
					ArrayList<Boolean> valuation = new ArrayList<Boolean>(updEnvGenerator.getOldValuation(statesMapping.get(actualInMetaEnv)));
					valuation.add(true); // beginUpdate is true in E
					valuation.add(isTrueStop(metaEnv, actualInMetaEnv)); 
					valuation.add(IsTrueStart(metaEnv, actualInMetaEnv));
					valuation.add(false); // reconfigure is false in E
					resultantValuation.put(actualInMetaEnv, valuation);

				} else { // is new Part
//					Long magicState = updEnvGenerator.mapStateToValuationState(statesMapping.get(actualInMetaEnv));
//					ArrayList<Boolean> valuation = new ArrayList<Boolean>(updEnvGenerator.getNewValuation(magicState));
//					valuation.add(true); // beginUpdate is true in E'
//					valuation.add(isTrueStop(metaEnv, actualInMetaEnv)); 
//					valuation.add(IsTrueStart(metaEnv, actualInMetaEnv));
//					valuation.add(true); // reconfigure is true in E'
//					resultantValuation.put(actualInMetaEnv, valuation);
					resultantValuation.put(actualInMetaEnv, new ArrayList<Boolean>());
				}

				for (Pair<String, Long> action_toStateInMetaEnv : metaEnv.getTransitions(actualInMetaEnv,MTS.TransitionType.REQUIRED)) {

					toVisit.addAll(nextStatesToVisit(actualInMetaEnv, action_toStateInMetaEnv, env, statesMapping));
				}
			}
		}

		completeResultantValuationWithNewEnvironment(env, metaEnv, resultantValuation, updEnvGenerator);
		
		
		return new Pair<Map<Long, ArrayList<Boolean>>, HashSet<Long>>(resultantValuation,eParallelCStates);
	}

	private static ArrayList<Long> nextStatesToVisit(Long actualInMetaEnv,
			Pair<String, Long> action_toStateInMetaEnv, MTS<Long, String> env,
			Map<Long, Long> statesMapping) {

		ArrayList<Long> toVisit = new ArrayList<Long>();
		
		for (Pair<String, Long> action_toStateInEnv : env.getTransitions(statesMapping.get(actualInMetaEnv), MTS.TransitionType.REQUIRED)) {

			String actionInEnv = action_toStateInEnv.getFirst();
			Long toStateInEnv = action_toStateInEnv.getSecond();

			if (action_toStateInMetaEnv.getFirst().equals(actionInEnv) && !actionInEnv.equals(UpdateConstants.RECONFIGURE)) {

				Long toStateInMetaEnv = action_toStateInMetaEnv.getSecond();

				statesMapping.put(toStateInMetaEnv, toStateInEnv);
				toVisit.add(toStateInMetaEnv);

			}
		}

		return toVisit;
	}
	
	private static void completeResultantValuationWithNewEnvironment(MTS<Long, String> env, MTS<Long, String> metaEnv, Map<Long, ArrayList<Boolean>> resultantValuation, UpdatingEnvironmentGenerator updEnvGenerator) {
		
		Long initialEprimeMetaEnv = findNewEnvInitialState(metaEnv);
		Long initialEprimeEnv = findNewEnvInitialState(env);
		
		Map<Long, Long> statesMapping = new HashMap<Long, Long>();

		statesMapping.put(initialEprimeMetaEnv, initialEprimeEnv);
		Long initialStateInEPrimeWithOriginalId = updEnvGenerator.mapStateToValuationState(initialEprimeEnv);
		ArrayList<Boolean> initialValuation = new ArrayList<Boolean>(updEnvGenerator.getNewValuation(initialStateInEPrimeWithOriginalId));
		initialValuation.add(true); // beginUpdate -> reconfigure traces fires beginUpdate
		initialValuation.add(false); // beginUpdate -> reconfigure trace does not fire stopOldSpec
		initialValuation.add(false); // beginUpdate -> reconfigure trace does not fire startNewSpec
		initialValuation.add(true); // beginUpdate -> reconfigure traces fires reconfigure
		resultantValuation.put(initialEprimeMetaEnv, initialValuation);
		
		// BFS
		Queue<Long> toVisit = new LinkedList<Long>();
		Long firstState = new Long(initialEprimeMetaEnv);
		toVisit.add(firstState);
		ArrayList<Long> discovered = new ArrayList<Long>();

		while (!toVisit.isEmpty()) {
			Long actualInMetaEnv = toVisit.remove();
			if (!discovered.contains(actualInMetaEnv)) {
				discovered.add(actualInMetaEnv);
				
				Long stateInEPrimeWithOriginalId = updEnvGenerator.mapStateToValuationState(statesMapping.get(actualInMetaEnv));
				ArrayList<Boolean> valuation = new ArrayList<Boolean>(updEnvGenerator.getNewValuation(stateInEPrimeWithOriginalId));
				valuation.add(true); // beginUpdate is true in E'
				valuation.add(isTrueStop(metaEnv, actualInMetaEnv)); 
				valuation.add(IsTrueStart(metaEnv, actualInMetaEnv));
				valuation.add(true); // reconfigure is true in E'
				resultantValuation.put(actualInMetaEnv, valuation);
				
				for (Pair<String, Long> action_toStateInMetaEnv : metaEnv.getTransitions(actualInMetaEnv,MTS.TransitionType.REQUIRED)) {

					toVisit.addAll(nextStatesToVisit(actualInMetaEnv, action_toStateInMetaEnv, env, statesMapping));
				}
				
			}
		}
		
	}
	

	private static Long findNewEnvInitialState(MTS<Long, String> anyEnv) {
		
		Long beginUpdateState = null;
		Long initialState = null;
		for (Pair<String, Long> transition: anyEnv.getTransitions(anyEnv.getInitialState(), MTS.TransitionType.REQUIRED)) {
			
			if(transition.getFirst().equals(UpdateConstants.BEGIN_UPDATE)){
				beginUpdateState = transition.getSecond();
				break;
			}
		}
		
		for (Pair<String, Long> transition: anyEnv.getTransitions(beginUpdateState, MTS.TransitionType.REQUIRED)) {
			
			if(transition.getFirst().equals(UpdateConstants.RECONFIGURE)){
				initialState = transition.getSecond();
				break;
			}
		}
		
		return initialState;
		
	}

	private static Boolean IsTrueStart(MTS<Long, String> metaEnv, Long metaState) {

		for (Pair<String, Long> transition : metaEnv.getTransitions(metaState,
				MTS.TransitionType.REQUIRED)) {
			if (transition.getFirst().equals(UpdateConstants.START_NEW_SPEC)
					&& transition.getSecond().equals(metaState)) {
				return true;
			}
		}
		return false;
	}

	private static Boolean isTrueStop(MTS<Long, String> metaEnv, Long metaState) {

		for (Pair<String, Long> transition : metaEnv.getTransitions(metaState,
				MTS.TransitionType.REQUIRED)) {
			if (transition.getFirst().equals(UpdateConstants.STOP_OLD_SPEC)
					&& transition.getSecond().equals(metaState)) {
				return true;
			}
		}
		return false;

	}
	
	private static void makeOldActionsUncontrollable(Set<String> controllableActions, Set<Long> eParallelCStates, MTS<Long, String> safetyEnv) {
		for (Long state : eParallelCStates) 
		{
			List<Pair<String, Long>> toBeChanged = new ArrayList<Pair<String, Long>>();
			for (Pair<String, Long> action_toState : safetyEnv.getTransitions(state, TransitionType.REQUIRED)) {
				if (controllableActions.contains(action_toState.getFirst())) {
					toBeChanged.add(action_toState);
				}
			}
			for (Pair<String, Long> action_toState : toBeChanged) {
				String action = action_toState.getFirst();
				Long toState = action_toState.getSecond();
				safetyEnv.removeRequired(state, action, toState);
				String actionWithOld = action + UpdateConstants.OLD_LABEL;
				safetyEnv.addAction(actionWithOld);
				safetyEnv.addRequired(state, actionWithOld, toState);
			}
		}
		// add all .old accions to MTS so as to avoid problems while parallel composition
		// I think is useless
		for (String action : controllableActions) {
			if (UpdatingControllersUtils.isNotUpdateAction(action)) {
				safetyEnv.addAction(action + UpdateConstants.OLD_LABEL);
			}
		}
		
	}

	private static Assumptions<Set<Long>> formulasToAssumptions(Set<Set<Long>> states, List<Formula> formulas, FluentStateValuation<Set<Long>> valuation) {

		Assumptions<Set<Long>> assumptions = new Assumptions<Set<Long>>();
		for (Formula formula : formulas) {
			Assume<Set<Long>> assume = new Assume<Set<Long>>();
			for (Set<Long> state : states) {
				valuation.setActualState(state);
				if (formula.evaluate(valuation)) {
					assume.addState(state);
				}
			}
			if (assume.isEmpty()) {
				Logger.getAnonymousLogger().warning("There is no state satisfying formula:" + formula);
			}
			assumptions.addAssume(assume);
		}

		if (assumptions.isEmpty()) {
			Assume<Set<Long>> trueAssume = new Assume<Set<Long>>();
			trueAssume.addStates(states);
			assumptions.addAssume(trueAssume);
		}

		return assumptions;
	}

	private static Guarantees<Set<Long>> formulasToGuarantees(Set<Set<Long>> states, List<Formula> formulas, FluentStateValuation<Set<Long>> valuation) {

		Guarantees<Set<Long>> guarantees = new Guarantees<Set<Long>>();
		for (Formula formula : formulas) {
			Guarantee<Set<Long>> guarantee = new Guarantee<Set<Long>>();
			for (Set<Long> state : states) {
				valuation.setActualState(state);
				if (formula.evaluate(valuation)) {
					guarantee.addState(state);
				}
			}
			if (guarantee.isEmpty()) {
				Logger.getAnonymousLogger().warning("There is no state satisfying formula:" + formula);
			}
			guarantees.addGuarantee(guarantee);
		}

		if (guarantees.isEmpty()) {
			Guarantee<Set<Long>> trueAssume = new Guarantee<Set<Long>>();
			trueAssume.addStates(states);
			guarantees.addGuarantee(trueAssume);
		}

		return guarantees;
	}

	
}
