package MTSSynthesis.controller.gr.time.comparator;

import MTSSynthesis.controller.gr.time.model.*;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import com.microsoft.z3.*;
import ltsa.lts.Symbol;
import org.apache.commons.lang.Validate;


import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

public class GamaComparator<A, S> {
	private MySMT smt;
	private Map<Activity<A>,RealExpr> activity_clocks;
	private Map<Activity<A>,RealExpr> activity_parameters;
	private Map<S,RealExpr> state_clocks;
	private Map<S,RealExpr> state_parameters;
	private RealExpr URG_VAR;
	private BoolExpr URG_COND;
	private ActivityDefinitions<A> activityDefinitions;
	private ActivityRelations activityRelations;
	private static final boolean PRINT_GAMA = false;
	private static final boolean PRINT_DETAIL = true;
	private static String URGENT_VAR_NAME = "Urgent";
	private BoolExpr positive;
	private BoolExpr constraints;
	private int uses = 0;
	private static int limit = 1000;
	private Long gammaId;

	public GamaComparator() {
		smt = new MySMT();
		activity_clocks = new HashMap<>();
		activity_parameters = new HashMap<>();
		state_clocks = new HashMap<>();
		state_parameters = new HashMap<>();
		URG_VAR = smt.initializeClockByName(URGENT_VAR_NAME);
		URG_COND = smt.lessEqualZero(URG_VAR);
		gammaId = 0L;
	}

	public GamaComparator(ActivityDefinitions<A> activityDefinitions, ActivityRelations activityRelations) {
		this();
		this.activityDefinitions = activityDefinitions;
		this.activityRelations = activityRelations;
		boot(activityDefinitions, activityRelations);
	}


	private void boot(ActivityDefinitions<A> activityDefinitions, ActivityRelations activityRelations) {
		BoolExpr[] and = new BoolExpr[(activityDefinitions.getActivities().size())*2 + 1];
		int i=0;
		and[i++] = smt.nonNegative(URG_VAR);
		for (Activity<A> activity : activityDefinitions.getActivities()) {
			initializeActivityVariables(activity);
			and[i++] = smt.nonNegative(getClock(activity));
			and[i++] = smt.nonNegative(getParameter(activity));
		}

		this.positive = smt.and(and);

		if(activityRelations.size()>0){
			BoolExpr[] boolExprs = new BoolExpr[activityRelations.size()];
			int k = 0;
			for(LogicExpression expression: activityRelations.getExpressions()){
				boolExprs[k++] = this.getActivityRelationsExpression(smt,expression, activityRelations);
			}
			this.constraints = smt.and(boolExprs);

			List<BoolExpr> truth = new ArrayList<BoolExpr>();
			truth.add(constraints);
			truth.add(positive);
			if(!smt.isSatisfiable(truth)){
				throw new RuntimeException("The constraints defined are not satisfiable by itself.");
			}

		}else{
			constraints = smt.True();
		}
	}

	private Pair<RealExpr, RealExpr> initializeMainClocksAndParameters() {
		//TODO: add a restriction that does not allow to add this keyword as an activity.
		RealExpr parameter = smt.initializeParameterByName("M41n"+gammaId);
		RealExpr clock = smt.initializeClockByName("M41n"+gammaId);
		gammaId++;
		return new Pair<>(clock,parameter);
	}

	private BoolExpr getActivityRelationsExpression(MySMT z3, LogicExpression expression, ActivityRelations activityRelations) {
		ArithExpr right = convertToZ3(z3,expression.getRight().listIterator(expression.getRight().size()), activityRelations);
		ArithExpr left = convertToZ3(z3,expression.getLeft().listIterator(expression.getLeft().size()), activityRelations);
		Symbol operator = expression.getOperand();
		if(operator.kind == Symbol.LESS_THAN){
			return z3.lessThan(right,left);
		}else if (operator.kind == Symbol.LESS_THAN_EQUAL){
			return z3.lessEqualThan(right,left);
		}else if (operator.kind == Symbol.EQUALS){
			return z3.equal(right,left);
		}else if(operator.kind == Symbol.GREATER_THAN){
			return z3.greaterThan(right,left);
		}else if(operator.kind == Symbol.GREATER_THAN_EQUAL){
			return z3.greaterEqualThan(right,left);
		}else if(operator.kind == Symbol.NOT_EQUAL){
			return z3.notEqual(right,left);
		}else{
			throw new RuntimeException("Operator " + operator + " translation to Z3 model not specified.");
		}
	}

	private ArithExpr convertToZ3(MySMT z3, ListIterator<Symbol> symbols, ActivityRelations activityRelations) {
		Symbol symbol = symbols.previous();
		if (symbol.kind == Symbol.UPPERIDENT) {
			//TODO: Check if it is finding the correct activity when having fluents derivated from assertions.
			Activity<A> activity = activityDefinitions.getActivityByName(activityRelations.getAssociatedFluentName(symbol.toString()));
			return getParameter(activity);
		} else if (symbol.kind == Symbol.INT_VALUE || symbol.kind == Symbol.DOUBLE_VALUE) {
			return z3.getReal(symbol.doubleValue());
		} else {
			if (symbol.kind == Symbol.PLUS) {
				ArithExpr left = convertToZ3(z3, symbols, activityRelations);
				ArithExpr right = convertToZ3(z3, symbols, activityRelations);
				return smt.add(left,right);
			} else if (symbol.kind == Symbol.STAR) {
				ArithExpr left  = convertToZ3(z3, symbols, activityRelations);
				ArithExpr right  = convertToZ3(z3, symbols, activityRelations);
				return smt.multiply(left,right);
			} else if (symbol.kind == Symbol.DIVIDE){
				ArithExpr right = convertToZ3(z3, symbols, activityRelations);
				ArithExpr left = convertToZ3(z3, symbols, activityRelations);
				return smt.divide(right,left);
			}else{
				throw new RuntimeException("Operation or symbol" + symbol.toString() + " not supported");
			}
		}
	}

	public Result compareControllers(Gamma gamma1, Gamma gamma2){
		try {
			if(uses>limit){
				smt.disposeContext();
				this.boot(activityDefinitions, activityRelations);
				uses = 0;
			}
			uses++;

			List<BoolExpr> truth = new ArrayList<BoolExpr>();
			BoolExpr T2_GT_T1 = smt.greaterThan(gamma2.getParameter(), gamma1.getParameter());
			BoolExpr T1_GT_T2 = smt.greaterThan(gamma1.getParameter(), gamma2.getParameter());


			truth.add(smt.nonNegative(gamma1.getParameter()));
			truth.add(smt.nonNegative(gamma1.getClock()));
			truth.add(smt.nonNegative(gamma2.getParameter()));
			truth.add(smt.nonNegative(gamma2.getClock()));
			truth.add(gamma1.getExpression());
			truth.add(gamma2.getExpression());
			truth.add(positive);
			truth.add(constraints);

			//isT2_GT_T1 is meant to be: Exist a valuation that let T2 be greater than T1.
			Pair<Status,Model> isT2_GT_T1 = smt.check(truth, T2_GT_T1);
			Pair<Status,Model> isT1_GT_T2 = smt.check(truth, T1_GT_T2);

			Result result;
			if(isT1_GT_T2.getFirst().equals(Status.SATISFIABLE)){
				//Since the result will be given from T1 perspective this means that
				//if T1 > T2 is satisfiable the result can only be WORSE or INCOMPARABLE.
				if(isT2_GT_T1.getFirst().equals(Status.SATISFIABLE)){
					//Exist a case in which T2>T1
					if(PRINT_DETAIL){
						System.out.println("Gama 1");
						System.out.println(gamma1.toString());
						System.out.println("Gama 2");
						System.out.println(gamma2.toString());
						System.out.println("Model B");
						System.out.println(isT1_GT_T2.getSecond().toString());
						System.out.println("Model W");
						System.out.println(isT2_GT_T1.getSecond().toString());
					}
					result = Result.INCOMPARABLES;
				}else{
					result = Result.WORSE;
				}
			}else{
				//Since the result will be given from T1 perspective this means that
				//if T1 > T2 is unsatisfiable the result can only be BETTER or EQUALLY_GOOD.
				 if(isT2_GT_T1.getFirst().equals(Status.UNSATISFIABLE)){
					//T2>T1 is unsatisfiable
					result = Result.EQUALLYGOOD;
				}else {
					result = Result.BETTER;
				}
			}

			T2_GT_T1.Dispose();
			T1_GT_T2.Dispose();

			return result;
			
		} catch (Z3Exception e) {
			e.printStackTrace();
			return Result.EXCEPTION;
		}		 
	}



	public Gamma calculateGamma(LTS<Pair<S,S>, A> scheduled, TimedAutomata<Pair<S,S>,A> a){
		Validate.notNull(scheduled);
		Validate.notNull(a);
		Pair<RealExpr,RealExpr> clockAndParameter = initializeMainClocksAndParameters();
		Queue<TimedState<Pair<S,S>,A>> pendings = new LinkedList<>();
		Map<TimedState<Pair<S,S>,A>,BoolExpr> calculated = new HashMap<>();
		Set<TimedState<Pair<S,S>,A>> pendingsH  = new HashSet<>();

		Map<TimedState<Pair<S,S>,A>, BoolExpr> stateConditions = new HashMap<>();
		Map<TimedTransition<Pair<S,S>,A>, BoolExpr> transitionConditions = new HashMap<>();
		Map<TimedTransition<Pair<S,S>,A>, Set<RealExpr>> resetClocks = new HashMap<>();

		RealExpr parameter = clockAndParameter.getSecond();
		RealExpr clock = clockAndParameter.getFirst();
		for(TimedState<Pair<S,S>,A> timedState: a.getStates()) {
			BoolExpr stateCondition = getCondition(timedState, clock, parameter);
			stateConditions.put(timedState, stateCondition);
			for(TimedState<Pair<S,S>,A> timedSuccessor : a.getSuccessors(timedState)){
				for(TimedTransition<Pair<S,S>,A> timedTransition: a.getTransitions(timedState,timedSuccessor)){
					BoolExpr transitionCondition = getCondition(timedTransition, clock, parameter);
					transitionConditions.put(timedTransition,transitionCondition);
					Set<RealExpr> transitionResetClocks = getResetClocks(timedTransition);
					resetClocks.put(timedTransition, transitionResetClocks);
				}
			}
		}

		initializePending(scheduled, a, pendings, calculated, pendingsH, parameter, clock);

		while(!pendings.isEmpty()){
			TimedState<Pair<S,S>,A> next = pendings.poll();
			pendingsH.remove(next);
			if(!calculated.containsKey(next)){
				boolean allCalculated = areAllSuccessorsCalculated(scheduled, a, calculated, next);
				if(allCalculated){
					BoolExpr[] or = new BoolExpr[scheduled.getTransitions(next.getId()).size()];
					int i = 0;
					for(Pair<A,Pair<S,S>> transition: scheduled.getTransitions(next.getId())){
						TimedState<Pair<S,S>,A> successor = a.getStatesById(transition.getSecond());
						for(TimedTransition<Pair<S,S>,A> timedTransition : a.getTransitions(next,successor)) {
							if(timedTransition.getLabel().equals(transition.getFirst())){
								BoolExpr expr = pre(stateConditions.get(timedTransition.getSource()), transitionConditions.get(timedTransition), stateConditions.get(timedTransition.getSink()), resetClocks.get(timedTransition), calculated.get(successor));
								or[i] = expr;
								i++;
							}
						}
					}
					if(or.length>1){
						calculated.put(next, smt.or(or));
					}else{
						calculated.put(next, or[0]);
					}
					Set<TimedState<Pair<S, S>, A>> enabledPredecessors = enabledPredecessors(a,next,scheduled);
					pendings.addAll(enabledPredecessors);
					pendingsH.addAll(enabledPredecessors);
				}else{
					pendings.add(next);
					pendingsH.add(next);
				}
			}
		}


		Set<RealExpr> initialReset = getInitialReset(a.getInitial(), clock);

		BoolExpr gamma = pre(smt.True(), smt.True(), stateConditions.get(a.getInitial()),initialReset, calculated.get(a.getInitial()));

		if(gamma==null){
			throw new RuntimeException("The gamma calculation was null.");
		}

		gamma = smt.simplify(gamma);

		if(PRINT_GAMA){
			Long timestamp = (Calendar.getInstance().getTimeInMillis());
			try {
				printToFile(gamma.SExpr(), timestamp+"_GAMA");
			} catch (Z3Exception e) {
				e.printStackTrace();
			}
		}

		return new Gamma(gamma, clock, parameter);
	}

	private void initializePending(LTS<Pair<S, S>, A> scheduled, TimedAutomata<Pair<S, S>, A> a, Queue<TimedState<Pair<S, S>, A>> pendings, Map<TimedState<Pair<S, S>, A>, BoolExpr> calculated, Set<TimedState<Pair<S, S>, A>> pendingsH, RealExpr parameter, RealExpr clock) {
		for (TimedState<Pair<S,S>,A> s : a.getFinalStates()) {
			if(scheduled.getStates().contains(s.getId())){
				Set<TimedState<Pair<S, S>, A>> enabledPredecessors = enabledPredecessors(a,s,scheduled);
				pendings.addAll(enabledPredecessors);
				pendingsH.addAll(enabledPredecessors);
				calculated.put(s, getCondition(s, clock, parameter));
			}
		}
	}

	private boolean areAllSuccessorsCalculated(LTS<Pair<S, S>, A> scheduled, TimedAutomata<Pair<S, S>, A> a, Map<TimedState<Pair<S, S>, A>, BoolExpr> calculated, TimedState<Pair<S, S>, A> next) {
		boolean allCalculated = true;
		for(Pair<A,Pair<S,S>> s : scheduled.getTransitions(next.getId())){
            if(!calculated.containsKey(a.getStatesById(s.getSecond()))){
                allCalculated = false;
                break;
            }
        }
		return allCalculated;
	}

	private Set<TimedState<Pair<S,S>,A>> enabledPredecessors(TimedAutomata<Pair<S, S>, A> a, TimedState<Pair<S, S>, A> next, LTS<Pair<S, S>, A> scheduled) {
		Set<TimedState<Pair<S,S>,A>> result = new HashSet<>();
		for(TimedState<Pair<S,S>,A> timedState : a.getPredecessors(next)){
			if(scheduled.getStates().contains(timedState.getId())) {
				for (Pair<A, Pair<S, S>> transition : scheduled.getTransitions(timedState.getId())) {
					if (transition.getSecond().equals(next.getId())) {
						result.add(timedState);
						break;
					}
				}
			}
		}
		return result;
	}


	private BoolExpr pre(BoolExpr sourceCondition, BoolExpr exitCondition, BoolExpr sinkCondition, Set<RealExpr> resetClocks, BoolExpr phi){
		return left(sourceCondition, transitionOperator(exitCondition, resetClocks, leftRight(sinkCondition,phi)));
	}

	private BoolExpr transitionOperator(BoolExpr exitCondition, Set<RealExpr> resetClocks, BoolExpr phi) {
		boolean isTrue;
		try {
			isTrue = phi.IsTrue();
		} catch (Z3Exception e) {
			throw new RuntimeException("Couldn't check if the boolean expression " + phi + " is true.");
		}
		BoolExpr res;
		if(!isTrue){
			phi = smt.replaceByZero(phi, resetClocks);
			if(exitCondition.equals(smt.True())){
				res = phi;
			}else{
				res = smt.and(phi,exitCondition);
			}
		}else{
			res = exitCondition;
		}
		return res;
	}

	private BoolExpr leftRight(BoolExpr stateCondition, BoolExpr phi) {
		return left(stateCondition, phi);
	}
	
	private BoolExpr left(BoolExpr stateCondition, BoolExpr phi){
		if(stateCondition.equals(URG_COND)){
			return smt.and(URG_COND,phi);
		}else{
			return right(stateCondition, phi);
		}
	}
	
	private BoolExpr right(BoolExpr stateCondition, BoolExpr phi){
		BoolExpr and = smt.and(phi, stateCondition);
		return smt.exist(and);
	}

	private BoolExpr getCondition(TimedTransition<Pair<S,S>,A> transition, RealExpr clock, RealExpr parameter) {
		BoolExpr endingActivities = getEndingCondition(transition, clock, parameter);
		if(transition.getSource().isUrgent()){
			if(endingActivities.equals(smt.True())){
				return smt.equalZero(URG_VAR);
			}else{
				return smt.and(smt.equalZero(URG_VAR), endingActivities);
			}
		}else if(!transition.getSource().hasRunningActivities()){
			return getFinishCondition(transition.getSource().getId());
		}else{
			return endingActivities;
		}
	}

	private BoolExpr getEndingCondition(TimedTransition<Pair<S,S>, A> transition, RealExpr clock, RealExpr parameter) {
		if(transition.isFinishing()) {
			if(transition.getSink().isFinal()){
				BoolExpr mainFinish = smt.equal(clock, parameter);
				return smt.and(mainFinish , getFinishCondition(transition.getAssociatedActivity()));
			}else{
				return getFinishCondition(transition.getAssociatedActivity());
			}
		}else if(transition.getSink().isFinal()){
            return smt.equal(clock,parameter);
        }else{
			return smt.True();
		}
	}

	private BoolExpr getFinishCondition(Activity<A> activity) {
		return smt.equal(getClock(activity), getParameter(activity));
	}

	private BoolExpr getFinishCondition(Pair<S,S> state) {
		return smt.equal(getClock(state), getParameter(state));
	}

	private BoolExpr respectTime(Pair<S,S> state){
		return smt.lessEqualThan(getClock(state), getParameter(state));
	}
	private BoolExpr respectTime(Activity<A> activity){
		return smt.lessEqualThan(getClock(activity), getParameter(activity));
	}

	private BoolExpr getCondition(TimedState<Pair<S,S>,A> state, RealExpr clock, RealExpr parameter){
		if(state.isUrgent()){
			return URG_COND;
		}else{
			BoolExpr respectMainClock =  smt.lessEqualThan(clock,parameter);
			if(state.hasRunningActivities()){
				return smt.and(respectMainClock, respectZ3Timers(state.getRunningActivities()));
			}else{
				return smt.and(respectMainClock, respectTime(state.getId()));
			}
		}
	}

	private Set<RealExpr> getInitialReset(TimedState<Pair<S,S>,A> initial, RealExpr clock){
		Set<RealExpr> resetClocks = new HashSet<>();
		addStateRelatedReset(initial,resetClocks);
		resetClocks.add(clock);
		for(Activity<A> activity : initial.getRunningActivities()){
			resetClocks.add(getClock(activity));
		}
		return  resetClocks;
	}

	private Set<RealExpr> getResetClocks(TimedTransition<Pair<S,S>,A> e){
		Set<RealExpr> resetClocks = new HashSet<>();
		addTransitionRelatedReset(e, resetClocks);
		addStateRelatedReset(e.getSink(), resetClocks);
		return resetClocks;
	}

	private void addTransitionRelatedReset(TimedTransition<Pair<S, S>, A> e, Set<RealExpr> resetClocks) {
		if (e.isStarting()){
			resetClocks.add(getClock(e.getAssociatedActivity()));
		}
	}

	private void addStateRelatedReset(TimedState<Pair<S,S>,A> state, Set<RealExpr> resetClocks) {
		if(state.isUrgent()){
			resetClocks.add(URG_VAR);
		}else if(!state.hasRunningActivities()){
			resetClocks.add(getClock(state.getId()));
		}
	}

	private BoolExpr respectZ3Timers(Set<Activity<A>> runningActivities) {
		if(runningActivities.size() == 0) {
			return smt.True();
		}else if(runningActivities.size() == 1) {
			return respectTime(runningActivities.iterator().next());
		}else {
			BoolExpr[] expressions = new BoolExpr[runningActivities.size()];
			int i = 0;
			for (Activity<A> activity : runningActivities) {
				expressions[i++] = respectTime(activity);
			}
			return smt.and(expressions);
		}
	}

	private void printToFile(String content, String name) {
		try {
			String dir = System.getProperty("user.dir");
			
			File file = new File(dir+name+".txt");
			
			// if file doesnt exists, then create it
			if (!file.exists()) {
				file.createNewFile();
			}
			
			FileWriter fw = new FileWriter(file.getAbsoluteFile());
			BufferedWriter bw = new BufferedWriter(fw);
			bw.write(content);
			bw.close();
			
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	private void initializeActivityVariables(Activity<A> activity){
		if(!activity_clocks.containsKey(activity)){
			RealExpr clock = smt.initializeClockByName(activity.getName());
			activity_clocks.put(activity,clock);
		}
		if(!activity_parameters.containsKey(activity)){
			RealExpr parameter = smt.initializeParameterByName(activity.getName());
			activity_parameters.put(activity,parameter);
		}
	}


	private String getLabelFromState(S state){
		return "ST_"+state;
	}

	private void initializeStateVariables(S state){
		if(!state_clocks.containsKey(state)){
			RealExpr clock = smt.initializeClockByName(getLabelFromState(state));
			positive = smt.and(positive,smt.nonNegative(clock));
			state_clocks.put(state,clock);
		}
		if(!state_parameters.containsKey(state)){
			RealExpr parameter = smt.initializeParameterByName(getLabelFromState(state));
			positive = smt.and(positive,smt.nonNegative(parameter));
			state_parameters.put(state,parameter);
		}
	}

	private RealExpr getClock(Activity<A> activity){
		return activity_clocks.get(activity);
	}

	private RealExpr getParameter(Activity<A> activity){
		return  activity_parameters.get(activity);
	}

	private RealExpr getParameter(Pair<S,S> state){
		S environmentState = state.getFirst();
		if(!state_parameters.containsKey(environmentState)){
			initializeStateVariables(environmentState);
		}
		return  state_parameters.get(environmentState);
	}

	private RealExpr getClock(Pair<S,S> state){
		S environmentState = state.getFirst();
		if(!state_clocks.containsKey(environmentState)){
			initializeStateVariables(environmentState);
		}
		return state_clocks.get(environmentState);
	}

	public void disposeAll() {
		smt.disposeAll();
	}

	public void disposeContext(){
		smt.disposeContext();
	}
}