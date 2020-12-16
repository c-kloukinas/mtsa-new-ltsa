package MTSSynthesis.controller.model.rtc;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.TransformationRecorder;
import MTSSynthesis.controller.game.bgr.BGRGame;
import MTSSynthesis.controller.game.bgr.BGRGameSolver;
import MTSSynthesis.controller.game.bgr.BGRRankSystem;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.game.util.GameStrategyToLTSBuilder;
import MTSSynthesis.controller.model.ControlProblem;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.util.bgr.BGRGameBuilder;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;
import ltsa.ui.StandardOutput;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType.REQUIRED;

public class RTCControlProblem implements ControlProblem<StrategyState<Long, Integer>, String> {
	private final BGRGame<Long> game;
	private final MTS<Long, String> env;
	private final TransformationRecorder recorder;
	private final String envYieldsAction;
	private final String contYieldsAction;
	private final ControllerGoal<String> goal;

	public RTCControlProblem(MTS<Long, String> env,
							 ControllerGoal<String> goal,
							 LTSOutput output,
							 TransformationRecorder recorder) {
		this.recorder = recorder;
		this.goal = goal.copy();

		Set<Symbol> actions = env.getTransitions(MTS.TransitionType.REQUIRED).values().stream()
				.flatMap((pair) -> pair.stream().map(Pair::getFirst))
				.map((SingleSymbol::new)).collect(Collectors.toSet());
		Fluent actionFluent = new FluentImpl("A",actions, actions, false);

		// States with only controllable actions
		Set<Long> controllableStates = env.getStates().stream()
				.filter(s -> s != -1)
				.filter(s -> env.getTransitions(s, MTS.TransitionType.REQUIRED).stream()
						.map(Pair::getFirst)
						.allMatch(action -> this.goal.getControllableActions().contains(action)))
				.collect(Collectors.toSet());

		// States with only uncontrollable actions
		Set<Long> uncontrollableStates = env.getStates().stream()
				.filter(s -> s != -1)
				.filter(s -> env.getTransitions(s, MTS.TransitionType.REQUIRED).stream()
						.map(Pair::getFirst)
						.noneMatch(action -> goal.getControllableActions().contains(action)))
				.collect(Collectors.toSet());

		// controllableStateAction and uncontrollableStateAction are marks on states to that after composing we can
		// identify states which had no controllable or uncontrollable actions
		String controllableStateAction = "controllable";
		String uncontrollableStateAction = "uncontrollable";

		env.addAction(controllableStateAction);
		env.addAction(uncontrollableStateAction);

		controllableStates.forEach(s -> env.addRequired(s, controllableStateAction, s));
		uncontrollableStates.forEach(s -> env.addRequired(s, uncontrollableStateAction, s));

		envYieldsAction = "envYields";
		contYieldsAction = "contYields";

		MTS<Long, String> synchronous = getYieldComposition(env, goal, controllableStateAction, uncontrollableStateAction, envYieldsAction, contYieldsAction);
		synchronous = ControllerUtils.embedFluents(synchronous, goal, output);

		this.env = synchronous;
		recorder.record(synchronous, "live(yield||env)");

		this.game = new BGRGameBuilder<>(synchronous, goal)
				.buildBGRGameForRTC(envYieldsAction,
						contYieldsAction,
						controllableStateAction,
						uncontrollableStateAction,
						actionFluent);
		recorder.record(this.env, "removing controllable/uncontrollable self loops");
	}

	private MTS<Long, String> getYieldComposition(MTS<Long, String> env,
												  ControllerGoal<String> goal,
												  String controllableStateAction,
												  String uncontrollableStateAction,
												  String envYieldsAction,
												  String contYieldsAction) {
		LTS<Long, String> sync = new LTSImpl<>(0L);
		sync.addActions(env.getActions());
		sync.addState(1L);
		sync.addAction(contYieldsAction);
		sync.addAction(envYieldsAction);
		sync.addTransition(0L, envYieldsAction, 1L);
		sync.addTransition(1L, contYieldsAction, 0L);

		// We only use actions that are currently being used.
		// There may be issues with actions being considered uncontrollable and added to this DLTS, "tau" for example.
		Set<String> actions = env.getTransitions(REQUIRED).values().stream()
				.flatMap(Collection::stream)
				.map(Pair::getFirst)
				.collect(Collectors.toSet());

		for (String action : actions) {
			if (goal.getControllableActions().contains(action)) {
				sync.addTransition(1L, action, 1L);
			} else {
				if (!action.equals(controllableStateAction) && !action.equals(uncontrollableStateAction)) {
					sync.addTransition(0L, action, 0L);
				}
			}
		}

		sync.addTransition(1L, controllableStateAction, 1L);
		sync.addTransition(0L, uncontrollableStateAction, 0L);

		MTSToAutomataConverter instance = MTSToAutomataConverter.getInstance();
		Vector<CompactState> machinesToCompose = new Vector<>();

		machinesToCompose.add(instance.convert(env, " "));
		machinesToCompose.add(instance.convert(new MTSAdapter<>(sync), " "));

		CompositeState c = new CompositeState(machinesToCompose);
		c.compose(new StandardOutput());

		MTS<Long, String> mtsComposition = AutomataToMTSConverter.getInstance().convert(c.composition);

		Predicate<Long> onlyYieldsBack = (s) -> mtsComposition.getTransitions(s, REQUIRED).stream()
				.allMatch((t) -> t.getFirst().equals(contYieldsAction)
						|| t.getFirst().equals(envYieldsAction)
						|| t.getFirst().equals(controllableStateAction)
						|| t.getFirst().equals(uncontrollableStateAction)
				);

		recorder.record(mtsComposition, "yield||env");
		List<Runnable> toRemove = new ArrayList<>();
		// We remove all envYields and contYields transitions that can afterwards only yield back (live(E||Y))
		mtsComposition.getTransitions(REQUIRED).forEach((from, transitions) -> {
			transitions.getImage(contYieldsAction).stream().filter(onlyYieldsBack).forEach(to ->
					toRemove.add(() ->
							mtsComposition.removeTransition(from, contYieldsAction, to, REQUIRED)));
			transitions.getImage(envYieldsAction).stream().filter(onlyYieldsBack).forEach(to ->
					toRemove.add(() ->
							mtsComposition.removeTransition(from, envYieldsAction, to, REQUIRED)));
		});
		toRemove.forEach(Runnable::run);
		mtsComposition.removeUnreachableStates();
		return mtsComposition;
	}

	public LTS<StrategyState<Long, Integer>, String> solve() {
		BGRRankSystem<Long> rankSystem = new BGRRankSystem<>(
				game.getStates(),
				game.getGoal().getGuarantees(),
				game.getGoal().getAssumptions(),
				game.getGoal().getFailures(),
				game.getGoal().getBuchi()
		);

		BGRGameSolver<Long> solver = new BGRGameSolver<>(game, rankSystem);
		Strategy<Long, Integer> strategy = solver.buildStrategy();
		LTS<StrategyState<Long, Integer>, String> result = GameStrategyToLTSBuilder.getInstance()
				.buildLTSFrom(new LTSAdapter<>(env, MTS.TransitionType.REQUIRED), strategy);

		recorder.record(new MTSAdapter<>(result), "before removing yields");

		if (game.getInitialStates().stream().allMatch(solver::isWinning)) {
			result.removeUnreachableStates();
			return removeYields(result);
		}
		return null;
	}

	private LTS<StrategyState<Long, Integer>, String> removeYields(
			LTS<StrategyState<Long, Integer>, String> result) {

		List<Runnable> newTransitions = new ArrayList<>();

		result.getStates().forEach((s1) -> {

			// states that succeed s1 with eY or cY
			Set<StrategyState<Long, Integer>> envYieldedStates = result
					.getTransitions(s1).stream().filter(t -> t.getFirst().equals(envYieldsAction))
					.map(Pair::getSecond).collect(Collectors.toSet());
			Set<StrategyState<Long, Integer>> contYieldedStates = result
					.getTransitions(s1).stream().filter(t -> t.getFirst().equals(contYieldsAction))
					.map(Pair::getSecond).collect(Collectors.toSet());

			// If (s1 -> uncontrollable -> s2) and [for every s3 (s1 -> eY -> s3) implies that (s3 -|-> cY)]
			// That is, there is no controller yielding done after an environment yielding
			// Then it is transformed to (s1 -> uncontrollable -> s2)
			Set<Pair<String, StrategyState<Long, Integer>>> uncontrollableTransitions =
					result.getTransitions(s1).stream().filter(t -> !t.getFirst().equals(envYieldsAction)
							&& !t.getFirst().equals(contYieldsAction)
							&& !this.goal.getControllableActions().contains(t.getFirst()))
					.collect(Collectors.toSet());
			if (uncontrollableTransitions.size() > 0 &&
				envYieldedStates.stream().noneMatch((s3) ->
						result.getTransitions(s3).stream().anyMatch((t) -> t.getFirst().equals(contYieldsAction))
				)) {
				uncontrollableTransitions
						.forEach((t) -> newTransitions.add(() ->
								result.addTransition(s1, t.getFirst(), t.getSecond())));
			}

			// states that succeed s1 eY successors through a Yc action and then an uncontrollable action
			// (s1 -> eY -> s2 -> cY -> s3 -> uncontrollable -> s4) is transformed to (s1 -> uncontrollable -> s4)
			envYieldedStates.forEach((s2) -> result.getTransitions(s2).stream()
					.filter(t -> t.getFirst().equals(contYieldsAction))
					.map(Pair::getSecond)
					.flatMap((t) -> result.getTransitions(t).stream())
					.filter(t -> !t.getFirst().equals(envYieldsAction)
							&& !t.getFirst().equals(contYieldsAction)
							&& !this.goal.getControllableActions().contains(t.getFirst()))
					.forEach(t -> newTransitions.add(() -> result.addTransition(s1, t.getFirst(), t.getSecond())))
			);

			// states that succeed s1 eY successors through a controllable action
			// (s1 -> ey -> s2 -> controllable -> s3) is transformed to (s1 -> controllable -> s3)
			envYieldedStates.forEach((s2) -> result.getTransitions(s2).stream()
					.filter(t -> !t.getFirst().equals(envYieldsAction)
							&& !t.getFirst().equals(contYieldsAction)
							&& this.goal.getControllableActions().contains(t.getFirst()))
					.forEach(t -> newTransitions.add(() -> result.addTransition(s1, t.getFirst(), t.getSecond()))));

			// states that succeed s1 cY successors through an uncontrollable action
			// (s1 -> cY -> s2 -> uncontrollable -> s3) is transformed to (s1 -> uncontrollable -> s3)
			contYieldedStates.forEach((s2) -> result.getTransitions(s2).stream()
					.filter(t -> !t.getFirst().equals(envYieldsAction)
							&& !t.getFirst().equals(contYieldsAction)
							&& !this.goal.getControllableActions().contains(t.getFirst()))
					.forEach(t -> newTransitions.add(() -> result.addTransition(s1, t.getFirst(), t.getSecond()))));
		});

		List<Runnable> toRemove = new ArrayList<>();
		// We remove all envYields and contYields transitions
		result.getTransitions().forEach((from, transitions) -> transitions.stream()
				.filter(t -> t.getFirst().equals(envYieldsAction) || t.getFirst().equals(contYieldsAction))
				.forEach((t) -> toRemove.add(() -> result.removeTransition(from, t.getFirst(), t.getSecond()))));

		toRemove.forEach(Runnable::run);
		result.removeAction(envYieldsAction);
		result.removeAction(contYieldsAction);
		newTransitions.forEach(Runnable::run);
		recorder.record(new MTSAdapter<>(result), "before removing unreachable");
		result.removeUnreachableStates();
		return result;
	}
}
