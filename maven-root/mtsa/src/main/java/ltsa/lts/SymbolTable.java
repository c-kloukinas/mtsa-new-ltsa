package ltsa.lts;

import MTSSynthesis.controller.game.model.SynthesisType;
import MTSSynthesis.controller.gr.time.Heuristic;

import java.util.Hashtable;

public class SymbolTable {

	private static Hashtable<String, Integer> keyword;

	//public static void init() {
	static { //static initialiser since the language doesn't change at runtime!
		keyword = new Hashtable<String, Integer>();
		keyword.put("const", Symbol.CONSTANT);
		keyword.put("property", Symbol.PROPERTY);
		keyword.put("range", Symbol.RANGE);
		keyword.put("if", Symbol.IF);
		keyword.put("then", Symbol.THEN);
		keyword.put("else", Symbol.ELSE);
		keyword.put("forall", Symbol.FORALL);
		keyword.put("when", Symbol.WHEN);
		keyword.put("set", Symbol.SET);
		keyword.put("progress", Symbol.PROGRESS);
		keyword.put("menu", Symbol.MENU);
		keyword.put("animation", Symbol.ANIMATION);
		keyword.put("actions", Symbol.ACTIONS);
		keyword.put("controls", Symbol.CONTROLS);
		keyword.put("deterministic", Symbol.DETERMINISTIC);
		keyword.put("minimal", Symbol.MINIMAL);
		keyword.put("compose", Symbol.COMPOSE);
		keyword.put("target", Symbol.TARGET);
		keyword.put("import", Symbol.IMPORT);
		keyword.put("assert", Symbol.ASSERT);
		keyword.put("fluent", Symbol.PREDICATE);
		keyword.put("exists", Symbol.EXISTS);
		keyword.put("rigid", Symbol.RIGID);
		keyword.put("fluent", Symbol.PREDICATE);
		keyword.put("constraint", Symbol.CONSTRAINT);
		keyword.put("ltl_property", Symbol.LTLPROPERTY);
		keyword.put("initially", Symbol.INIT);
		keyword.put("optimistic", Symbol.OPTIMISTIC);
		keyword.put("pessimistic", Symbol.PESSIMISTIC);
		keyword.put("clousure", Symbol.CLOUSURE);
		keyword.put("abstract", Symbol.ABSTRACT);
		keyword.put("restricts", Symbol.RESTRICTS);
		keyword.put("instances", Symbol.INSTANCES);
		keyword.put("prechart", Symbol.PRECHART);
		keyword.put("mainchart", Symbol.MAINCHART);
		keyword.put("eTS", Symbol.E_TRIGGERED_SCENARIO);
		keyword.put("uTS", Symbol.U_TRIGGERED_SCENARIO);

		keyword.put("distribution", Symbol.DISTRIBUTION);
		keyword.put("systemModel", Symbol.SYSTEM_MODEL);
		keyword.put("outputFileName", Symbol.OUTPUT_FILE_NAME);
		keyword.put("distributedAlphabets", Symbol.DISTRIBUTED_ALPHABETS);
		keyword.put("def", Symbol.DEF);
		keyword.put("foreach", Symbol.FOREACH);

		keyword.put ("exploration", Symbol.EXPLORATION);
		keyword.put ("environment", Symbol.EXPLORATION_ENVIRONMENT);
		keyword.put ("model", Symbol.EXPLORATION_MODEL);
		keyword.put ("goal", Symbol.EXPLORATION_GOAL);
		keyword.put ("environment_actions", Symbol.EXPLORATION_ENVIRONMENT_ACTIONS);

		keyword.put("component", Symbol.COMPONENT);
		keyword.put("condition", Symbol.CONDITION);
		keyword.put("controller", Symbol.CONTROLLER);
		keyword.put("gr", Symbol.CONTROLLER);
		keyword.put("syncGR", Symbol.SYNC_CONTROLLER);
		keyword.put("starenv", Symbol.STARENV);
		keyword.put("plant", Symbol.PLANT);
		keyword.put("controllerSpec", Symbol.GOAL);
		keyword.put("safety", Symbol.SAFETY);
		keyword.put("assumption", Symbol.ASSUME);
		keyword.put("failure", Symbol.FAULT);
		keyword.put("liveness", Symbol.GUARANTEE);
		keyword.put("controllable", Symbol.CONTROLLABLE);
		keyword.put("checkCompatibility", Symbol.CHECK_COMPATIBILITY);
		keyword.put("permissive", Symbol.PERMISSIVE);
		keyword.put("controlled_det", Symbol.CONTROLLED_DET);
		keyword.put("nonblocking", Symbol.CONTROLLER_NB);
		keyword.put("laziness", Symbol.CONTROLLER_LAZINESS);
		keyword.put ("reachability", Symbol.REACHABILITY);
		keyword.put("activityDefinitions", Symbol.ACTIVITY_DEFINITIONS);
		keyword.put ("test_latency", Symbol.TEST_LATENCY);
		keyword.put("exceptionHandling", Symbol.EXCEPTION_HANDLING);
		keyword.put("heuristic", Symbol.HEURISTIC_TYPE);
		keyword.put(Heuristic.MIN_NT.toString(), Symbol.MIN_NON_TRANSIENT);
		keyword.put(Heuristic.MAX_ACT.toString(), Symbol.MAX_CONCURRENCY);
		keyword.put(Heuristic.BEST.toString(), Symbol.BEST_LATENCY);
		keyword.put("synthesis", Symbol.SYNTHESIS_TYPE);
		keyword.put(SynthesisType.UNIVERSAL_REACHABILITY.toString(), Symbol.UNIVERSAL_REACHABILITY);
		keyword.put(SynthesisType.GR1.toString(), Symbol.GR1);
		keyword.put("activityRelations",Symbol.ACTIVITY_RELATIONS);
		keyword.put("controlstack", Symbol.CONTROL_STACK);
		keyword.put("tier", Symbol.CONTROL_TIER);
		keyword.put("mdp", Symbol.MDP);
		keyword.put("probabilistic", Symbol.PROBABILISTIC);


		//Updating controller problem
		keyword.put("updatingController", Symbol.UPDATING_CONTROLLER);
		keyword.put("oldController", Symbol.OLD_CONTROLLER);
		keyword.put("oldEnvironment", Symbol.OLD_ENVIRONMENT);
		//keyword.put("hatEnvironment", Symbol.HAT_ENVIRONMENT);
		keyword.put("newEnvironment", Symbol.NEW_ENVIRONMENT);
		keyword.put("oldGoal", Symbol.OLD_GOAL);
		keyword.put("newGoal", Symbol.NEW_GOAL);
		keyword.put("transition", Symbol.TRANSITION);
		//keyword.put("updateFluents", Symbol.UPDATE_FLUENTS);
		keyword.put("oldPropositions", Symbol.OLD_PROPOSITIONS);
		keyword.put("newPropositions", Symbol.NEW_PROPOSITIONS);
		keyword.put("debug", Symbol.UPDATE_DEBUG);
		keyword.put("checkTrace", Symbol.UPDATE_CHECK_TRACE);
		keyword.put("graphUpdate", Symbol.GRAPH_UPDATE);
		keyword.put("initialState", Symbol.GRAPH_INITIAL_STATE);
		keyword.put("transitions", Symbol.GRAPH_TRANSITIONS);
	}

	public static Integer get(String s) {
		return keyword.get(s);
	}
}