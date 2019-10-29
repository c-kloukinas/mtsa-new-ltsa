package ltsa.updatingControllers.synthesis;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;


import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.condition.FluentPropositionalVariable;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.ControllerUpdateMTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.ControllerGoalDefinition;
import ltsa.lts.CompositeState;
import ltsa.lts.Diagnostics;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSOutput;
import ltsa.lts.Symbol;
import ltsa.lts.UpdatingControllersDefinition;
import ltsa.lts.UpdatingControllersGoalsMaker;
import ltsa.lts.chart.util.FormulaUtils;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.lts.ltl.Formula;
import ltsa.lts.ltl.FormulaFactory;
import ltsa.lts.ltl.PredicateDefinition;
import ltsa.updatingControllers.UpdateConstants;

import static ltsa.updatingControllers.UpdateConstants.BEGIN_UPDATE;
import static ltsa.updatingControllers.UpdateConstants.RECONFIGURE;
import static ltsa.updatingControllers.UpdateConstants.START_NEW_SPEC;
import static ltsa.updatingControllers.UpdateConstants.STOP_OLD_SPEC;

public class UpdatingControllersUtils {

	public static final Set<Fluent> UPDATE_FLUENTS = new HashSet<Fluent>();
	public static final Fluent beginFluent;
	public static final Fluent stopFluent;
	public static final Fluent reconFluent;
	public static final Fluent startFluent;
	public static final Set<Fluent> ACTION_FLUENTS_FOR_UPDATE = new HashSet<Fluent>();

	private static final MTSSynthesis.ar.dc.uba.model.language.Symbol beginSymbol =
			new SingleSymbol(UpdateConstants.BEGIN_UPDATE);
	private static final MTSSynthesis.ar.dc.uba.model.language.Symbol stopSymbol =
			new SingleSymbol(UpdateConstants.STOP_OLD_SPEC);
	private static final MTSSynthesis.ar.dc.uba.model.language.Symbol reconfigureSymbol =
			new SingleSymbol(UpdateConstants.RECONFIGURE);
	private static final MTSSynthesis.ar.dc.uba.model.language.Symbol startSymbol =
			new SingleSymbol(UpdateConstants.START_NEW_SPEC);

	static {
		HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol> beginAction = new HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol>();
		HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol> stopAction = new HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol>();
		HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol> reconfigureAction = new HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol>();
		HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol> startAction = new HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol>();
		beginAction.add(beginSymbol);
		stopAction.add(stopSymbol);
		reconfigureAction.add(reconfigureSymbol);
		startAction.add(startSymbol);

		beginFluent = new FluentImpl(UpdateConstants.BEGIN_UPDATE_FLUENT_NAME, beginAction, new HashSet(), false);
		stopFluent = new FluentImpl(UpdateConstants.STOP_OLD_SPEC_FLUENT_NAME, stopAction, beginAction, false);
		reconFluent = new FluentImpl(UpdateConstants.RECONFIGURE_FLUENT_NAME, reconfigureAction, beginAction, false);
		startFluent = new FluentImpl(UpdateConstants.START_NEW_SPEC_FLUENT_NAME, startAction, beginAction, false);
		
		UpdatingControllersUtils.UPDATE_FLUENTS.add(beginFluent);
		UpdatingControllersUtils.UPDATE_FLUENTS.add(stopFluent);
		UpdatingControllersUtils.UPDATE_FLUENTS.add(reconFluent);
		UpdatingControllersUtils.UPDATE_FLUENTS.add(startFluent);
	}


	public static Set<Fluent> compileFluents(List<Symbol> updPropertyDef) {
		Set<Fluent> compiledFluents = new HashSet<Fluent>();
		for (Symbol toCompileProperty : updPropertyDef) {

			Set<Fluent> involvedFluents = new HashSet<Fluent>();

			LTSCompiler.makeFluents(toCompileProperty, involvedFluents);

			if (involvedFluents.size() == 1) {
				compiledFluents.add(involvedFluents.iterator().next());
			} else {
//				System.out.println("TWO OR MORE FLUENT NOT EXPECTED");
			}
		}
		return compiledFluents;
	}

	public static GRControllerGoal<String> generateGRUpdateGoal(UpdatingControllersDefinition updContDef,
																ControllerGoalDefinition oldGoalDef,
																ControllerGoalDefinition newGoalDef, List<Symbol> livenessNewGoals,
																Set<String> controllableSet) {
		//Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> happenedActions = getHappenedActions(controllableSet);

		GRControllerGoal<String> grcg = new GRControllerGoal<String>();

		grcg.setNonBlocking(updContDef.isNonblocking());
		grcg.addAllControllableActions(controllableSet);
		Set<Fluent> involvedFluents = new HashSet<Fluent>();

		addFluentAndAssumption(grcg, involvedFluents, BEGIN_UPDATE);
		addFluentAndGuarantee(grcg, involvedFluents, STOP_OLD_SPEC);
		addFluentAndGuarantee(grcg, involvedFluents, START_NEW_SPEC);
		addFluentAndGuarantee(grcg, involvedFluents, RECONFIGURE);

		for (ltsa.lts.Symbol guaranteeDefinition : livenessNewGoals) {
			AssertDefinition def = AssertDefinition.getDefinition(guaranteeDefinition.getName());
			if (def!=null){
				grcg.addGuarantee(FormulaUtils.adaptFormulaAndCreateFluents(def.getFormula(true), involvedFluents));
			} else {
				PredicateDefinition fdef = PredicateDefinition.get(guaranteeDefinition.getName());
				if (fdef != null)
					grcg.addGuarantee(FormulaUtils.adaptFormulaAndCreateFluents(new FormulaFactory().make
							(guaranteeDefinition), involvedFluents));
				else
					//Diagnostics.fatal("Assertion not defined [" + guaranteeDefinition.getName() + "].");
					Diagnostics.fatal("Fluent/assertion not defined [" + guaranteeDefinition.getName() + "].");
			}
		}

		//addUpdateEventsAsAConjuntionGuarantee(grcg, involvedFluents);
		//addExecGuarantee(grcg, involvedFluents, happenedActions); // this is only for workflows (with enables, disables, happeneds and exec)
		addFailures(grcg, involvedFluents, oldGoalDef);
		addFailures(grcg, involvedFluents, newGoalDef);
		grcg.addAllFluents(involvedFluents);
		return grcg;
	}

	private static Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> getHappenedActions(Set<String> controllableSet) {

		Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> result = new HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol>();
		for (String action: controllableSet) {
			if (action.endsWith("enable")){
				String[] actionSplited = action.split("\\.");
				result.add(new SingleSymbol(actionSplited[0]+".happened"));
			}
		}
		return result;
	}

	private static Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> stringsToSymbol(Set<String> nonControllableStrings) {

		Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> nonControllableSymbols = new HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol>();
		for (String action: nonControllableStrings) {
			nonControllableSymbols.add(new SingleSymbol(action));
		}
		return nonControllableSymbols;
	}

	public static ControllerGoalDefinition generateSafetyGoalDef(UpdatingControllersDefinition updContDef,
																 ControllerGoalDefinition oldGoalDef,
																 ControllerGoalDefinition newGoalDef, Symbol
																	 controllableSetSymbol, LTSOutput output) {
		ControllerGoalDefinition cgd = new ControllerGoalDefinition(updContDef.getName());
		//cgd.addAssumeDefinition(new Symbol(Symbol.UPPERIDENT, UpdateConstants.BEGIN_UPDATE)); //is this useless?we use the assumption in GR not here
		//cgd.addGuaranteeDefinition(new Symbol(Symbol.UPPERIDENT, UpdateConstants.STOP_OLD_SPEC_FLUENT_NAME)); //is this useless? we use Guarantee in GR not here
		//cgd.addGuaranteeDefinition(new Symbol(Symbol.UPPERIDENT, UpdateConstants.START_NEW_SPEC_FLUENT_NAME)); //besides the symbol redirects to nothing.
		//cgd.addGuaranteeDefinition(new Symbol(Symbol.UPPERIDENT, UpdateConstants.RECONFIGURE_FLUENT_NAME));
		//addFailures(cgd, oldGoalDef); //same here, failures are for liveness right?
		//addFailures(cgd, newGoalDef);

		cgd.setControllableActionSet(controllableSetSymbol);
		cgd.setNonBlocking(updContDef.isNonblocking());

		generateUpdateGoals(oldGoalDef, newGoalDef, updContDef.getTransitionGoals(), cgd);

		// adding ControllerGoalDefinition
		ControllerGoalDefinition.addDefinition(cgd.getNameString(), cgd);
		AssertDefinition.compileAll(output); // this is for filling the fac attribute in constraints added before
		return cgd;
	}

	private static void addExecGuarantee(GRControllerGoal<String> grcg, Set<Fluent> fluents, Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> happenedActions) {
		Fluent execFluent = createExecFluent(happenedActions);
		fluents.add(execFluent);
		grcg.addGuarantee(new FluentPropositionalVariable(execFluent));
	}

	private static Fluent createExecFluent(Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> happenedActions) {
		Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> initiatingActions = new HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol>();
		initiatingActions.add(new SingleSymbol("exec"));

		return new FluentImpl("ExecFluent", initiatingActions, happenedActions, false);
	}

	/**
	 * @param action
	 * @return whether action is not one of the controller update special actions.
	 */
	public static boolean isNotUpdateAction(String action) {
		return !START_NEW_SPEC.equals(action) && !STOP_OLD_SPEC.equals(action) &&
			!RECONFIGURE.equals(action);
	}

	/**
	 * @param action
	 * @return whether action is one of the controller update special actions.
	 */
	public static boolean isUpdateAction(String action) {
		return !isNotUpdateAction(action);
	}

	public static boolean isBegin(String action) {
		return BEGIN_UPDATE.equals(action);
	}

	/**
	 * @param cgd
	 * @param controllerGoalDef
	 */
	private static void addFailures(ControllerGoalDefinition cgd, ControllerGoalDefinition controllerGoalDef) {
		//Check with dipi. we are not sure if this will work as expected
		List<Symbol> faultsDefinitions = controllerGoalDef.getFaultsDefinitions();
		for (Symbol faultsDefinition : faultsDefinitions) {
			cgd.addFaultDefinition(faultsDefinition);
		}
	}

	/**
	 * @param grcg
	 * @param involvedFluents
	 * @param controllerGoalDefinition
	 */
	private static void addFailures(GRControllerGoal<String> grcg, Set<Fluent> involvedFluents,
									ControllerGoalDefinition controllerGoalDefinition) {
		// TODO: refactor, code copied from GoalDefToControllerGoal.
		// Check with dipi. we are not sure if this will work as expected
		Set<Fluent> fluentsInFaults = new HashSet<Fluent>();
		for (ltsa.lts.Symbol faultsDefinition : controllerGoalDefinition.getFaultsDefinitions()) {
			AssertDefinition def = AssertDefinition.getDefinition(faultsDefinition.getName());
			if (def != null) {
				grcg.addFault(FormulaUtils.adaptFormulaAndCreateFluents(def.getFormula(true), fluentsInFaults));
			} else {
				Diagnostics.fatal("Assertion not defined [" + faultsDefinition.getName() + "].");
			}
		}
		involvedFluents.addAll(fluentsInFaults);
		grcg.addAllFluentsInFaults(fluentsInFaults);
	}

	/**
	 * @param grcg
	 * @param fluents
	 * @param action
	 */
	private static void addFluentAndAssumption(GRControllerGoal<String> grcg, Set<Fluent> fluents, String action) {
		FluentPropositionalVariable fluentPropositionalVariable = generateAndAddFluent(fluents, action);
		grcg.addAssume(fluentPropositionalVariable);
	}

	/**
	 * @param grcg
	 * @param fluents
	 * @param action
	 */
	private static void addFluentAndGuarantee(GRControllerGoal<String> grcg, Set<Fluent> fluents, String action) {
		FluentPropositionalVariable fluentPropositionalVariable = generateAndAddFluent(fluents, action);
		grcg.addGuarantee(fluentPropositionalVariable);
	}

//	private static void addUpdateEventsAsAConjuntionGuarantee(GRControllerGoal<String> grcg, Set<Fluent> fluents) {
//		FluentPropositionalVariable fpvStopOldSpec = generateAndAddFluent(fluents, STOP_OLD_SPEC);
//		FluentPropositionalVariable fpvStartNewSpec = generateAndAddFluent(fluents, START_NEW_SPEC);
//		FluentPropositionalVariable fpvReconfigure = generateAndAddFluent(fluents, RECONFIGURE);
//		//Symbol and = new Symbol(Symbol.AND);
//		grcg.addGuarantee(fluentPropositionalVariable);
//	}

	/**
	 * @param fluents
	 * @param action
	 * @return
	 */
	private static FluentPropositionalVariable generateAndAddFluent(Set<Fluent> fluents, String action) {
		Fluent turnOnFluent = createOnlyTurnOnFluent(action);
		fluents.add(turnOnFluent);
		FluentPropositionalVariable fluentPropositionalVariable = new FluentPropositionalVariable(turnOnFluent);
		return fluentPropositionalVariable;
	}

	/**
	 * Changes the safety goals of each controller to (!StopOldSpec -> OLD) and (StartNewSpec -> NEW). Adds T too.
	 *
	 * @param oldGoalDef
	 * @param newGoalDef
	 * @param transitionGoalDef
	 * @param cgd
	 */
	private static void generateUpdateGoals(ControllerGoalDefinition oldGoalDef, ControllerGoalDefinition newGoalDef,
											List<Symbol> transitionGoalDef, ControllerGoalDefinition cgd) {
		UpdatingControllersGoalsMaker.addUpdateFluents();
		for (Symbol formula : oldGoalDef.getSafetyDefinitions()) {
			UpdatingControllersGoalsMaker.addOldGoals(formula, cgd);
		}
		for (Symbol formula : newGoalDef.getSafetyDefinitions()) {
			UpdatingControllersGoalsMaker.addImplyUpdatingGoal(formula, cgd);
		}
		for (Symbol transitionSymbol : transitionGoalDef) {
			cgd.addSafetyDefinition(transitionSymbol);
		}
	}

	/**
	 * Marks the states of the update controller (Cu) where Update has already finished
	 *
	 * @param controller
	 * @return a minimized CompactState of controller.
	 */
	public static <S> ControllerUpdateMTS<S> markCuFinishedUpdateStates(MTS<S, String> controller) {
		FluentStateValuation<S> valuation = FluentUtils.getInstance().buildValuation(controller, UPDATE_FLUENTS);
		Set<S> finished = filterUpdateFinishedStates(controller, valuation);
		Set<S> notStarted = filterUpdateNotStartedStates(controller, valuation);
		return new ControllerUpdateMTS<>(controller, controller.getInitialState(), notStarted, finished);
	}

    private static Fluent createOnlyTurnOnFluent(String initAction) {
        HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol> initiatingActions = new HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol>();
        initiatingActions.add(new SingleSymbol(initAction));

        Fluent onlyTurnOnFluent = new FluentImpl(new String(initAction), initiatingActions, new HashSet<MTSSynthesis.ar.dc.uba.model.language.Symbol>(), false);
        return onlyTurnOnFluent;
    }

	/////////////////////////////THIS CODE IS FOR RELABELING ACTIONS ///////////////////////////////
	public static void removeOldTransitions(CompositeState cs) {

		MTS<Long, String> mts = AutomataToMTSConverter.getInstance().convert(cs.composition);
		MTS<Long, String> resultMts = new MTSImpl<Long, String>(mts.getInitialState());
		for (String action : mts.getActions()) {
			if (!isOld(action)){
				resultMts.addAction(action);
			}
		}

		for (Long state : mts.getStates()) {

			resultMts.addState(state);

			for (Pair<String, Long> action_toState : mts.getTransitions(state, MTS.TransitionType.REQUIRED)) {

				if (!isOld(action_toState.getFirst())){
					resultMts.addState(action_toState.getSecond());
					resultMts.addRequired(state, action_toState.getFirst(), action_toState.getSecond());

				} else {
					resultMts.addState(action_toState.getSecond());
					resultMts.addRequired(state, withoutOld(action_toState.getFirst()), action_toState.getSecond());
				}
			}
		}
		cs.composition = MTSToAutomataConverter.getInstance().convert(resultMts, cs.composition.getName(), false);

	}

	public static String withoutOld(String action) {

		return action.substring(0, action.length() - UpdateConstants.OLD_LABEL.length());
	}

	public static boolean isOld(String action) {

		return action.contains(UpdateConstants.OLD_LABEL);
	}

	public static Set<String> removeUpdateActions(Collection<String> actions) {
		return actions.stream().filter(action -> !UpdateConstants.UPDATE_ACTIONS.contains(action)).collect(Collectors.toSet());
	}

	public static List<Fluent> removeUpdateFluents(ArrayList<Fluent> fluents) {
		return fluents.stream().filter(fluent ->
				!fluent.getInitiatingActions().contains(beginSymbol) &&
						!fluent.getInitiatingActions().contains(stopSymbol) &&
						!fluent.getInitiatingActions().contains(reconfigureSymbol) &&
						!fluent.getInitiatingActions().contains(startSymbol))
				.collect(Collectors.toList());
	}

	private static <S, A> Set<S> filterUpdateFinishedStates(MTS<S, A> controller, FluentStateValuation<S> valuation) {
		return filterStatesByFluentValuation(controller, valuation, set -> set.equals(UPDATE_FLUENTS));
	}

	private static <S, A> Set<S> filterUpdateNotStartedStates(MTS<S, A> controller, FluentStateValuation<S> valuation) {
		return filterStatesByFluentValuation(controller, valuation, set -> set.isEmpty());
	}

	private static <S, A> Set<S> filterStatesByFluentValuation(MTS<S, A> controller, FluentStateValuation<S> valuation,
			Function<Set<Fluent>, Boolean> filterFunction) {
		return controller.getStates().stream()
				.filter(s -> filterFunction.apply(valuation.getFluentsFromState(s))).collect(Collectors.toSet());
	}
}