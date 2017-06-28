package MTSSynthesis.controller.gr.time;

import MTSSynthesis.controller.gr.time.model.*;
import MTSSynthesis.controller.gr.time.utils.TimeUtils;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import com.microsoft.z3.*;
import ltsa.lts.Symbol;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

public class GamaComparator<A, S> {
	private Context z3;
	private Map<String,RealExpr> consts;
	private RealExpr URG_VAR;
	private BoolExpr URG_COND;
	private DeltaGenerator deltaGenerator; 
	private DeltaGenerator tempVarGenerator;
	private ActivityDefinitions<A> activityDefinitions;
	private ActivityRelations activityRelations;
	private String stopwatchName1;
	private String stopwatchName2;
	private static final boolean PRINT_GAMA = false;
	private static final boolean PRINT_DETAIL = false;
	private static String URGENT_VAR = "cfkz1";
	private Map<String,RealExpr> tempVar;
	private BoolExpr positive;
	private BoolExpr constraints;
	private Set<S> states;
	private int uses = 0;
	private static int limit = 1000;
	private Tactic tac;
	private static String defaultErrorMsg = "Could not translate the activity relations to a z3 arithmetic expression.";
	
	public GamaComparator() {
		deltaGenerator = new DeltaGenerator();
		tempVarGenerator = new DeltaGenerator();
		tempVarGenerator.setSymbol("VW40");
		deltaGenerator.changeSymbol();
		try {
			z3 = new Context();
			tac = z3.MkTactic("qe"); // quantifier elimination
			consts = new HashMap<String,RealExpr>(); 
			tempVar = new HashMap<String,RealExpr>();
			URG_VAR = z3.MkRealConst(URGENT_VAR);
			URG_COND = z3.MkLe(URG_VAR, z3.MkReal(0));
			consts.put(URGENT_VAR,URG_VAR);
		} catch (Z3Exception e1) {
			e1.printStackTrace();
			throw new RuntimeException("Could not create Z3 Context or variable.");
		}
	}

	public GamaComparator(ActivityDefinitions<A> activityDefinitions, Set<S> states, String END_TO_END_NAME1, String END_TO_END_NAME2, ActivityRelations activityRelations) {
		this();
		this.activityDefinitions = activityDefinitions;
		this.activityRelations = activityRelations;
		this.states = states;
		boot(activityDefinitions, states, END_TO_END_NAME1, END_TO_END_NAME2,activityRelations);
	}


	private void boot(ActivityDefinitions<A> activityDefinitions,
			Set<S> states, String END_TO_END_NAME1, String END_TO_END_NAME2, ActivityRelations activityRelations) {
		BoolExpr[] and = new BoolExpr[(states.size()+activityDefinitions.getActivities().size()+2)*2];
		int i=0;
		for (Activity<A> activity : activityDefinitions.getActivities()) {
			String timer = TimeUtils.getTimer(activity.getName());
			String time = TimeUtils.getTimeFromTimer(timer);
			try {
				addConst(time);
				and[i++] = z3.MkLe(z3.MkReal(0),getConst(timer));
				and[i++] = z3.MkLe(z3.MkReal(0),getConst(time));
			} catch (Z3Exception e) {
				e.printStackTrace();
			}
		}
		for (S state : states) {
			String label = TimeUtils.getLabelFromState(state);
			String timer = TimeUtils.getTimer(label);
			String time = TimeUtils.getTimeFromTimer(timer);
			try {
				addConst(time);
				and[i++] = z3.MkLe(z3.MkReal(0),getConst(timer));
				and[i++] = z3.MkLe(z3.MkReal(0),getConst(time));
			} catch (Z3Exception e) {
				e.printStackTrace();
			}
		}
		stopwatchName1 = END_TO_END_NAME1;
		stopwatchName2 = END_TO_END_NAME2;
		try {
			String time1 = TimeUtils.getTimeLabel(stopwatchName2);
			String time2  = TimeUtils.getTimeLabel(stopwatchName2);
			String timer1 = TimeUtils.getTimerFromTime(time1);
			String timer2 = TimeUtils.getTimerFromTime(time2);
			addConst(time1);
			addConst(time2);
			and[i++] = z3.MkLe(z3.MkReal(0),getConst(timer1));
			and[i++] = z3.MkLe(z3.MkReal(0),getConst(time1));
			and[i++] = z3.MkLe(z3.MkReal(0),getConst(timer2));
			and[i++] = z3.MkLe(z3.MkReal(0),getConst(time2));
		} catch (Z3Exception e) {
			e.printStackTrace();
		}
		
		try {
			this.positive = z3.MkAnd(and);
		} catch (Z3Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		if(activityRelations.size()>0){
			try {
				BoolExpr[] boolExprs = new BoolExpr[activityRelations.size()];
				int k = 0;
				for(LogicExpression expression: activityRelations.getExpressions()){
					boolExprs[k++] = this.getActivityRelationsExpression(z3,expression, activityRelations);
				}
				this.constraints = z3.MkAnd(boolExprs);
				if(!validateConstraints()){
					throw new RuntimeException("The constraints defined are not satisfiable by itself.");
				}
			} catch (Z3Exception e) {
				e.printStackTrace();
				throw new RuntimeException("Unexpected error while translating the activity constraints to Z3.");
			}
		}else{
			try{
				constraints = z3.MkTrue();
			} catch (Z3Exception e) {
				e.printStackTrace();
				throw new RuntimeException("Error while creating True value in Z3.");
			}
		}
	}

	private boolean validateConstraints() throws Z3Exception {
		List<BoolExpr> truth = new ArrayList<BoolExpr>();
		truth.add(constraints);
		truth.add(positive);
		return check(truth, z3.MkTrue()).getFirst().equals(Status.SATISFIABLE);
	}

	private BoolExpr getActivityRelationsExpression(Context z3, LogicExpression expression, ActivityRelations activityRelations) {
		ArithExpr right = convertToZ3(z3,expression.getRight().listIterator(expression.getRight().size()), activityRelations);
		ArithExpr left = convertToZ3(z3,expression.getLeft().listIterator(expression.getLeft().size()), activityRelations);
		Symbol operator = expression.getOperand();
		try {
			if(operator.kind == Symbol.LESS_THAN){
				return z3.MkLt(right,left);
			}else if (operator.kind == Symbol.LESS_THAN_EQUAL){
				return z3.MkLe(right,left);
			}else if (operator.kind == Symbol.EQUALS){
				return z3. MkEq(right,left);
			}else if(operator.kind == Symbol.GREATER_THAN){
				return z3. MkGt(right,left);
			}else if(operator.kind == Symbol.GREATER_THAN_EQUAL){
				return z3. MkGe(right,left);
			}else if(operator.kind == Symbol.NOT_EQUAL){
				return z3.MkNot(z3.MkEq(right,left));
			}else{
				throw new RuntimeException("Operator " + operator + " translation to Z3 model not specified.");
			}
		} catch (Z3Exception e) {
			throw new RuntimeException("Operator " + operator + " translation to Z3 model not specified.");
		}
	}

	ArithExpr convertToZ3(Context z3, ListIterator<Symbol> symbols, ActivityRelations activityRelations) {
		Symbol symbol = symbols.previous();
		if (symbol.kind == Symbol.UPPERIDENT) {
			String timer = TimeUtils.getTimer(activityRelations.getAssociatedFluent(symbol.toString()));
			String time = TimeUtils.getTimeFromTimer(timer);
			return getConst(time);
		} else if (symbol.kind == Symbol.INT_VALUE || symbol.kind == Symbol.DOUBLE_VALUE) {
			try {
				return z3.MkReal(String.valueOf(symbol.doubleValue()));
			} catch (Z3Exception e) {
				throw new RuntimeException("The following symbol could not be transformed into a real value " + symbol);
			}
		} else {
			try {
				if (symbol.kind == Symbol.PLUS) {
					ArithExpr[] tmp = new ArithExpr[2];
					tmp[0] = convertToZ3(z3, symbols, activityRelations);
					tmp[1] = convertToZ3(z3, symbols, activityRelations);
					return z3.MkAdd(tmp);
				} else if (symbol.kind == Symbol.STAR) {
					ArithExpr[] tmp = new ArithExpr[2];
					tmp[0] = convertToZ3(z3, symbols, activityRelations);
					tmp[1] = convertToZ3(z3, symbols, activityRelations);
					return z3.MkMul(tmp);
				} else if (symbol.kind == Symbol.DIVIDE){
					ArithExpr right = convertToZ3(z3, symbols, activityRelations);
					ArithExpr left = convertToZ3(z3, symbols, activityRelations);
					return z3.MkDiv(right,left);
				}else{
					throw new RuntimeException("Operation or symbol" + symbol.toString() + " not supported");
				}
			} catch (Z3Exception e) {
				throw new RuntimeException(defaultErrorMsg);
			}
		}
	}

	public String getStopwatchName1() {
		return stopwatchName1;
	}
	
	public String getStopwatchName2() {
		return stopwatchName2;
	}

	public Result compareControllers(BoolExpr gama1, BoolExpr gama2, String END_TO_END_NAME_1, String END_TO_END_NAME_2){
		try {
			if(uses>limit){
				this.disposeContext();
				this.boot(activityDefinitions, states, stopwatchName1, stopwatchName2,activityRelations);
				uses = 0;
			}
			uses++;
			
			String END_TO_END_TIME_1 = "T" + END_TO_END_NAME_1;
			String END_TO_END_TIME_2  = "T" + END_TO_END_NAME_2;
//			BETTER = END_TO_END_TIME_1 +" > "+ END_TO_END_TIME_2;
//			WORSE = END_TO_END_TIME_1 +" < "+ END_TO_END_TIME_2;
			
			List<BoolExpr> truth = new ArrayList<BoolExpr>();
			BoolExpr question1 = z3.MkGt(getConst(END_TO_END_TIME_2), getConst(END_TO_END_TIME_1));
			BoolExpr question2 = z3.MkGt(getConst(END_TO_END_TIME_1), getConst(END_TO_END_TIME_2));
			
			truth.add(gama1);
			truth.add(gama2);
			truth.add(positive);
			truth.add(constraints);

			Pair<Status,Model> s1 = check(truth, question1);
			Pair<Status,Model> s2 = check(truth, question2);

			Result result;
			if(s2.getFirst().equals(Status.SATISFIABLE)){
				if(s1.getFirst().equals(Status.SATISFIABLE)){
					if(PRINT_DETAIL){
						System.out.println("Gama 1");
						System.out.println(gama1.toString());
						System.out.println("Gama 2");
						System.out.println(gama2.toString());
						System.out.println("Model B");
						System.out.println(s2.getSecond().toString());
						System.out.println("Model W");
						System.out.println(s1.getSecond().toString());
					}
					result = Result.INCOMPARABLES;
				}else{
					result = Result.BETTER;
				}
			}else if(s1.getFirst().equals(Status.UNSATISFIABLE)){
				result = Result.EQUALLYGOOD;
			}else {
				result = Result.WORSE;
			}
			if(gama1!=null){
				gama1.Dispose();
			}
			if(gama2 != null){
				gama2.Dispose();
			}
			question1.Dispose();
			question2.Dispose();
			return result;
			
		} catch (Z3Exception e) {
			e.printStackTrace();
			return Result.EXCEPTION;
		}		 
	}

	
	private Pair<Status, Model> check(List<BoolExpr> truth, BoolExpr question) throws Z3Exception {
		Solver solver = z3.MkSolver();
		for (BoolExpr boolExpr : truth) {
			try{
				solver.Assert(boolExpr);
			}catch (Exception e){
				System.out.println("Qué pasó??");
			}

		}
		solver.Assert(question);
		Status status = solver.Check();
		Model model = null;
		if(PRINT_DETAIL && status.equals(Status.SATISFIABLE)){
			model = solver.Model();
		}
		solver.Dispose();
		return new Pair<Status,Model>(status,model);
	}
	
	
	private RealExpr getConst(String ki){
		String key = ki.trim();
		if(consts.containsKey(key))
			return consts.get(key);
		throw new RuntimeException("Not found key " + key);
	}


	public BoolExpr calculateGama(LTS<S, A> scheduled, String END_TO_END_NAME, LTS<S, A> original, Set<A> controllableActions, Set<S> finalStates, Set<Activity<A>> initialActivities)
					throws Z3Exception {
		Queue<S> pendingStates  = new LinkedList<S>();
		Set<S> visited = new HashSet<S>();

		String END_TO_END_START = "s"+ END_TO_END_NAME;
		String END_TO_END_END = "e" + END_TO_END_NAME;
		String END_TO_END_TIME = TimeUtils.getTimeLabel(END_TO_END_NAME);
		String END_TO_END_STOPWATCH = TimeUtils.getTimerFromTime(END_TO_END_TIME);

		Map<S,TimedState> timedStates = new HashMap<S,TimedState>();/**This map the original states to the timed automaton states.*/
		Map<TimedState,Set<String>> activeTimersPerState = new HashMap<TimedState,Set<String>>();/**Active timers representing activities or states.*/
		Map<TimedState, String> stateTimers = new HashMap<TimedState,String>();/**Name of state timer.*/

		Set<S> winningStates = new HashSet<S>();
		for (S st : finalStates) {
			if(scheduled.getStates().contains(st))
				winningStates.add(st);
		}

		if(winningStates.size()==0){
			System.out.println("Scheduled: " + scheduled.toString());
			System.out.println("Original: "  + scheduled.toString());
			throw new RuntimeException("There is no final state in the scheduled LTS.");
		}

		Set<String> allTimers = new HashSet<String>();
		allTimers.add(END_TO_END_STOPWATCH);
		
		addConst(END_TO_END_TIME);



		TimedState freshInitial = new TimedState(z3.MkTrue());
		Set<RealExpr> resetClocks = new HashSet<RealExpr>();
		resetClocks.add(getConst(END_TO_END_STOPWATCH));

		activeTimersPerState.put(freshInitial, new HashSet<String>());

		Set<String> activeTimers = new HashSet<String>();
		activeTimers.add(END_TO_END_STOPWATCH);
		for (Activity<A> activity: initialActivities) {
			activeTimers.add(TimeUtils.getTimer(activity.getName()));
			allTimers.add(TimeUtils.getTimer(activity.getName()));
			resetClocks.add(getConst(TimeUtils.getTimer(activity.getName())));
		}

		String nextStateTimer = null;
		BoolExpr condition;
		if(TimeUtils.isFinal(original, scheduled.getInitialState()) || TimeUtils.isTransient(scheduled.getInitialState(), original, controllableActions)){
			condition = URG_COND;
			resetClocks.add(getConst(URGENT_VAR));
		}
		else{
			Set<String> conditionTimers = new HashSet<String>();
			conditionTimers.addAll(activeTimers);
			if(activeTimers.size() == 1){
				String label = TimeUtils.getLabelFromState(scheduled.getInitialState());
				nextStateTimer = TimeUtils.getTimer(label);
				allTimers.add(nextStateTimer);
				String time = TimeUtils.getTimeFromTimer(nextStateTimer);
				addConst(time);
				conditionTimers.add(nextStateTimer);
				resetClocks.add(getConst(nextStateTimer));
			}
			condition = respectZ3Timers(conditionTimers);
		}

		//TODO: The condition of the initial state is not always urgent..
		TimedState originalInitial = new TimedState(condition);
		if(nextStateTimer!=null){
			stateTimers.put(originalInitial,nextStateTimer);
		}

		freshInitial.addSuccessor(z3.MkTrue(), resetClocks, END_TO_END_START, originalInitial);

		activeTimersPerState.put(originalInitial, activeTimers);
		timedStates.put(scheduled.getInitialState(),originalInitial);

		/**Adding the initial state to the queue.*/
		pendingStates.add(scheduled.getInitialState());

		/**Processing states while translating outgoing transitions*/
		while(!pendingStates.isEmpty()){
			S pending = pendingStates.poll();
			visited.add(pending);
			visited.add(pending);
			if(!finalStates.contains(pending)){
				for (Pair<A, S> pair : scheduled.getTransitions(pending)) {
					S successor = pair.getSecond();
					if(!visited.contains(successor)){
						pendingStates.add(successor);
					}
					translateTransitionToPTA(timedStates, activeTimersPerState, timedStates.get(pending), pair, original, controllableActions, allTimers, stateTimers);
				}
			}
		}
		
		TimedState ending = new TimedState(z3.MkTrue());
		Set<RealExpr> winningResetClocks = new HashSet<RealExpr>();
		winningResetClocks.add(getConst(URGENT_VAR));
		for (S winning : winningStates) {
			if(timedStates.containsKey(winning)){
				BoolExpr entranceCondition = z3.MkEq(getConst(END_TO_END_STOPWATCH), getConst(END_TO_END_TIME));
				timedStates.get(winning).addSuccessor(entranceCondition, winningResetClocks, END_TO_END_END ,ending);
			}else{
				System.out.println("?");
			}
		}

		TimedAutomata a = new TimedAutomata(freshInitial);
		a.addWinning(ending);
		
		return calculateGama(a, allTimers);
	}
	
	
	private BoolExpr calculateGama(TimedAutomata a, Set<String> allTimers) {
		Queue<TimedState> pendings = new LinkedList<TimedState>();		
		Map<TimedState,BoolExpr> calculated = new HashMap<TimedState,BoolExpr>();
		HashSet<TimedState> pendingsH  = new HashSet<TimedState>(); 
		for (TimedState s : a.getWinningStates()) {
			pendings.addAll(s.getPredecessors());
			pendingsH.addAll(s.getPredecessors());
			calculated.put(s, s.getCondition());
		}
		while(!pendings.isEmpty()){
			try {
				TimedState next = pendings.poll();
				pendingsH.remove(next);
				
				if(!calculated.containsKey(next)){
					boolean allCalculated = true;
					for(TimedState s :next.getSuccessors()){
						allCalculated = allCalculated && calculated.containsKey(s);
					}
					if(allCalculated){
						BoolExpr[] or = new BoolExpr[next.getSuccessors().size()];
						int i = 0;
						for(TimedState s :next.getSuccessors()){
							BoolExpr expr = pre(next, next.getTransition(s), s, calculated.get(s), allTimers);
							or[i] = expr;
							i++;
						}
						if(or.length>1){
							calculated.put(next, z3.MkOr(or));							
						}else{
							calculated.put(next, or[0]);
						}
						pendings.addAll(next.getPredecessors());
						pendingsH.addAll(next.getPredecessors());
					}else{
						pendings.add(next);
						pendingsH.add(next);
					}
				}
				
			} catch (Z3Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		BoolExpr gama = calculated.get(a.getInicial());
		if(gama==null){
			System.out.println("Qué pasó papu?");
		}
		if(PRINT_GAMA){
			Long timestamp = (Calendar.getInstance().getTimeInMillis());
			try {
				printToFile(gama.SExpr().toString(), timestamp+"_GAMA");
			} catch (Z3Exception e) {
				e.printStackTrace();
			}
		}
		return gama;
	}
	
	
	
	private BoolExpr pre(TimedState s1, TimedTrace e, TimedState s2, BoolExpr phi, Set<String> allTimers) {
		return left(s1, cosito(e, leftRight(s2,phi, allTimers)), allTimers);
	}
	
	
	private BoolExpr cosito(TimedTrace e, BoolExpr phi) {
		BoolExpr res = e.getCondition();
		
		try {
			if(!phi.IsTrue() ){
				Set<RealExpr> actualValuations = e.getResetedClocks();
				
				Expr[] from = new Expr[actualValuations.size()];
				Expr[] to = new Expr[actualValuations.size()];
				
				int i = 0;
				
				for (RealExpr symbol : actualValuations) {
					from[i] = symbol;
					to[i] = z3.MkReal(0);
					i++;
				}
				phi = (BoolExpr) phi.Substitute(from, to);
				BoolExpr[] and = new BoolExpr[2];
				and[0] = phi;
				and[1] = res;
				res = z3.MkAnd(and);
			}
		} catch (Z3Exception e1) {
			e1.printStackTrace();
		}
		return res;
	}
	
	
	private BoolExpr leftRight(TimedState s2, BoolExpr phi, Set<String> allTimers) {
		return left(s2,phi, allTimers);
	}
	
	private BoolExpr left(TimedState s2, BoolExpr phi, Set<String> allTimers){
		BoolExpr res = null;
		try {
			if(s2.getCondition().equals(URG_COND)){
				BoolExpr[] expr = new BoolExpr[2];
				expr[0] = s2.getCondition();
				expr[1] = phi;
				res = z3.MkAnd(expr);
			}else{
				res = right(s2, phi, allTimers); 
			}	
		} catch (Z3Exception e1) {
			e1.printStackTrace();
		}
		return res;
	}
	
	private BoolExpr right(TimedState s2, BoolExpr phi, Set<String> allTimers){
		BoolExpr res = null;
		try {
			BoolExpr[] and = new BoolExpr[2];
			and[0] = phi;
			and[1] = s2.getCondition();
			
			res 	= z3Exist(z3.MkAnd(and), allTimers);
		} catch (Z3Exception e1) {
			e1.printStackTrace();
		}
		return res;
	}
	
	
	private void translateTransitionToPTA(
			Map<S,TimedState> timedStates,
			Map<TimedState, Set<String>> actTimers,
			TimedState previous, Pair<A, S> transState,
			LTS<S, A> original, Set<A> controllableActions, Set<String> allTimers, Map<TimedState, String> stateTimers)
					throws Z3Exception {
		
		TimedState next = null;
		A action = transState.getFirst();

		Set<String> actualTimers;
		S state = transState.getSecond();
		if(timedStates.keySet().contains(state)){
			next = timedStates.get(state);
			actualTimers = actTimers.get(next);
		}else{
			actualTimers = new HashSet<String>(actTimers.get(previous));
		}

		Set<RealExpr> actualValuations = new HashSet<RealExpr>();
		BoolExpr entranceCondition = getEntranceConditionAndUpdateActualTimersAndValuations(allTimers, actualValuations, actualTimers, action, stateTimers,previous);

		next = getTimedState(timedStates, actTimers, original, controllableActions, allTimers, stateTimers, next, actualValuations, actualTimers, state);
		
		previous.addSuccessor(entranceCondition, actualValuations, action.toString(), next);
	}

	private TimedState getTimedState(Map<S, TimedState> timedStates, Map<TimedState, Set<String>> actTimers, LTS<S, A> original, Set<A> controllableActions, Set<String> allTimers, Map<TimedState, String> stateTimers, TimedState next, Set<RealExpr> actualValuations, Set<String> actualTimers, S state) throws Z3Exception {
		BoolExpr condition;
		String nextStateTimer = null;
		if(TimeUtils.isFinal(original, state) || TimeUtils.isTransient(state, original, controllableActions)){
			condition = URG_COND;
		}
		else{
			Set<String> conditionTimers = new HashSet<String>();
			conditionTimers.addAll(actualTimers);
			if(actualTimers.size() == 1){
				String label = TimeUtils.getLabelFromState(state);
				nextStateTimer = TimeUtils.getTimer(label);
				allTimers.add(nextStateTimer);
				String time = TimeUtils.getTimeFromTimer(nextStateTimer);
				addConst(time);
				conditionTimers.add(nextStateTimer);
			}
			condition = respectZ3Timers(conditionTimers);
		}
		if(next == null){
			next =  new TimedState(condition);
			timedStates.put(state, next);
		}else{
			if(!condition.equals(next.getCondition())){
				throw new RuntimeException("The condition of the time state is different depending of the path.");
			}
		}
		actTimers.put(next,actualTimers);
		if(nextStateTimer != null){
			RealExpr realTimer = getConst(nextStateTimer);
			actualValuations.add(realTimer);
			stateTimers.put(next, nextStateTimer);
		}else if(condition.equals(URG_COND)){
			actualValuations.add(getConst(URGENT_VAR));
		}
		return next;
	}

	private BoolExpr getEntranceConditionAndUpdateActualTimersAndValuations(Set<String> allTimers, Set<RealExpr> actualValuations, Set<String> actualTimers, A action, Map<TimedState,String> stateTimers, TimedState previous) throws Z3Exception {
		BoolExpr entranceCondition;
		if(stateTimers.containsKey(previous)){
			String stateTimer = stateTimers.get(previous);
			entranceCondition =  z3.MkEq(getConst(stateTimer), getConst(TimeUtils.getTimeFromTimer(stateTimer)));
		}else if(activityDefinitions.isIntitiatingAction(action) || activityDefinitions.isTerminatingAction(action)){
			String timer = TimeUtils.getTimer(activityDefinitions.getAssociatedActivity(action).getName());
			if(activityDefinitions.isIntitiatingAction(action)){
				RealExpr realTimer = getConst(timer);
				actualValuations.add(realTimer);
				actualTimers.add(timer);
				allTimers.add(timer);
				String time = TimeUtils.getTimeFromTimer(timer);
				addConst(time);
				entranceCondition = z3.MkTrue();
			}else{
				entranceCondition = z3.MkEq(getConst(timer), getConst(TimeUtils.getTimeFromTimer(timer)));
				actualTimers.remove(timer);
			}
		}else{
			entranceCondition = z3.MkTrue();
		}
		return entranceCondition;
	}

	private void addConst(String E2EndClock) throws Z3Exception {
		if(!consts.keySet().contains(TimeUtils.getTimerFromTime(E2EndClock)))
			consts.put(TimeUtils.getTimerFromTime(E2EndClock), z3.MkRealConst(TimeUtils.getTimerFromTime(E2EndClock)));
		if(!consts.keySet().contains(E2EndClock))
			consts.put(E2EndClock, z3.MkRealConst(E2EndClock));
	}

	private BoolExpr respectZ3Timers(Set<String> actualTimers) {
		try {
			if(actualTimers.size() == 0) {
				return z3.MkTrue();
			}else if(actualTimers.size() == 1) {
				for (String timer : actualTimers) {
					return z3.MkLe(getConst(timer), getConst(TimeUtils.getTimeFromTimer(timer)));
				}
			}else {
				BoolExpr[] and = new BoolExpr[actualTimers.size()];
				int i = 0;
				for (String timer : actualTimers) {
					and[i++] = z3.MkLe(getConst(timer), getConst(TimeUtils.getTimeFromTimer(timer)));
				}
				return z3.MkAnd(and);
			}
		} catch (Z3Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return null;
	}

	private BoolExpr z3Exist(BoolExpr formula, Set<String> allTimers) {
		try {
			String delta = deltaGenerator.getNextDelta();
			RealExpr x = z3.MkRealConst(delta);
			
			//TODO: @ezecastellano: The list of allTimers contains all the possible realTime variables
			//we are using in all the timed automaton. It might improve the performance if we 
			//only try to replace the ones that are in the expression.
			Expr[] from = new Expr[allTimers.size()]; 
			Expr[] to = new Expr[allTimers.size()]; 
			Expr[] tempTo = new Expr[allTimers.size()]; 
			
			int i = 0;
			for (String timer : allTimers) {
				RealExpr t = getConst(timer);
				RealExpr[] add = new RealExpr[2];
				add[0] = t;
				add[1] = x;
				from[i] = t;
				to[i] = z3.MkAdd(add);
				tempTo[i] = getTempConst();
				i++;
			}
			
			BoolExpr[] and = new BoolExpr[2];
			BoolExpr tmp = (BoolExpr) formula.Substitute(from,tempTo);
			and[0] = (BoolExpr) tmp.Substitute(tempTo,to);
			and[1] = z3.MkLe(z3.MkReal(0), x);
			Expr p = z3.MkAnd(and);
			
			Expr ex = z3.MkExists(new Expr[] {x}, p, 1, null, null, null, null);
			
			Goal g = z3.MkGoal(true, true, false);
			g.Assert((BoolExpr)ex);
			
			ApplyResult a = tac.Apply(g); // look at a.Subgoals
			
			BoolExpr[] result = new BoolExpr[a.Subgoals()[0].Formulas().length];
			i=0;
			for (BoolExpr boolExpr : a.Subgoals()[0].Formulas()) {
				result[i++] = boolExpr;
			}
			
			BoolExpr res = z3.MkAnd(result);
			a.Dispose();
			g.Dispose();
			p.Dispose();
			ex.Dispose();
			tmp.Dispose();
			i = 0;
			while(i<allTimers.size()) {
				to[i++].Dispose();
			}
			tempVarGenerator.reset();
			
			return res;
		} catch (Z3Exception e) {
			e.printStackTrace();
		}
		return null;
	}
	
	
	private Expr getTempConst() throws Z3Exception {
		String name = tempVarGenerator.getNextDelta();
		if(!tempVar.containsKey(name)){
			tempVar.put(name, z3.MkRealConst(name));
		}
		return tempVar.get(name);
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

	public void disposeContext(){
		z3.Dispose();
	}

	public void disposeAll() {
		//Free all variables
		try {
			positive.Dispose();
			for(String key : tempVar.keySet()){
				tempVar.get(key).Dispose();
			}
			for(String key : consts.keySet()){
				consts.get(key).Dispose();
			}
			tac.Dispose();
		} catch (Z3Exception e) {
			e.printStackTrace();
		}
		this.disposeContext();
	}
}