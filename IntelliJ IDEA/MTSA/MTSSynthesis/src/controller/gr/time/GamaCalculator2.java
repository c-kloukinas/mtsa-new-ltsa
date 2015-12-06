package controller.gr.time;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.Stack;

import ac.ic.doc.commons.relations.Pair;
import ac.ic.doc.mtstools.model.MTS;
import ac.ic.doc.mtstools.model.MTS.TransitionType;

import com.microsoft.z3.ApplyResult;
import com.microsoft.z3.ArithExpr;
import com.microsoft.z3.BoolExpr;
import com.microsoft.z3.Context;
import com.microsoft.z3.Expr;
import com.microsoft.z3.Goal;
import com.microsoft.z3.RealExpr;
import com.microsoft.z3.Solver;
import com.microsoft.z3.Status;
import com.microsoft.z3.Tactic;
import com.microsoft.z3.Z3Exception;

import controller.game.gr.StrategyState;
import controller.model.gr.GRGame;

public abstract class GamaCalculator2<A,S> {
	
	private static boolean DEBUG_GAMA = false;
	private static DeltaGenerator deltaGenerator = new DeltaGenerator();
	private static DeltaGenerator tempVarGenerator = new DeltaGenerator();
	
	private static Context z3;
	private static Map<String,RealExpr> consts;
	private static RealExpr URG_VAR;
	private static BoolExpr URG_COND;

	
	 public static <A,S> String compareControllers(GRGame<S> game, MTS<StrategyState<S, Integer>, A> result1, MTS<StrategyState<S, Integer>, A> result2){
		 try {
			 String END_TO_END_NAME_1 = "f1";
			 String END_TO_END_NAME_2 = "f2";
			 
			 String END_TO_END_TIME_1 = "T" + END_TO_END_NAME_1;
			 String END_TO_END_TIME_2  = "T" + END_TO_END_NAME_2;

			 //Start Z3 Definitions
			 consts = new HashMap<String,RealExpr>(); 
			 z3 = new Context();
			 URG_VAR = z3.MkRealConst(URGENT_VAR);
			 URG_COND = z3.MkLe(URG_VAR, z3.MkReal(0));
			 consts.put(URGENT_VAR,URG_VAR);
			 tempVarGenerator.setSymbol("VW40");
			 deltaGenerator.changeSymbol();
			 allDeltas = new HashSet<String>();
			 allTimers = new HashSet<String>();

			 BoolExpr gama1 = calculateGama(game, result1, END_TO_END_NAME_1);
			 BoolExpr gama2 = calculateGama(game, result2, END_TO_END_NAME_2);
			 
			 BoolExpr question1 = z3.MkGt(consts.get(END_TO_END_TIME_2), consts.get(END_TO_END_TIME_1));
			 
			 List<BoolExpr> truth = new ArrayList<BoolExpr>();
			 truth.add(gama1);
			 truth.add(gama2);
			 Status s1 = check(truth, question1);

			 BoolExpr question2 = z3.MkGt(consts.get(END_TO_END_TIME_1), consts.get(END_TO_END_TIME_2));
			 Status s2 = check(truth, question2);
			 
//			 System.out.println(E2EndClock1 +" < "+ E2EndClock2 + ":" + s1);
//			 System.out.println(E2EndClock1 +" > "+ E2EndClock2 + ":" + s2);
			 if(s2.equals(Status.SATISFIABLE)){
				 if(s1.equals(Status.SATISFIABLE)){
					 return "UNCOMPARABLES";
				 }else{
					 return END_TO_END_TIME_1 +" > "+ END_TO_END_TIME_2 ;
				 }
			 }else if(s1.equals(Status.UNSATISFIABLE)){
				 return "EQUALLYGOOD";
			 }else {
				 return END_TO_END_TIME_1 +" < "+ END_TO_END_TIME_2;
			 }

		 } catch (Z3Exception e) {
			 e.printStackTrace();
			 return "EXCEPTION";
		 }		 
	 }
	
	
	 public static <A,S> void compareControllers(GRGame<S> game, ArrayList<MTS<StrategyState<S, Integer>, A>> results ){
		 MTS<StrategyState<S, Integer>, A> result1 = results.get(0);
		 MTS<StrategyState<S, Integer>, A> result2 = results.get(1);
		 compareControllers(game, result1, result2);
	 }
	  
	 
	 private static Status check(List<BoolExpr> truth, BoolExpr question) throws Z3Exception {
		 Solver solver = z3.MkSolver("");
		 for (BoolExpr boolExpr : truth) {
			solver.Assert(boolExpr);
		 }
		 solver.Assert(question);
		 Status status = solver.Check();
		 if(status.equals(Status.SATISFIABLE)){
			 System.out.println(solver.Model());
		 }
		 return status;
	}
	

	 private static RealExpr getConst(String ki){
			String key = ki.trim();
			if(consts.containsKey(key))
				return consts.get(key);
			try {
				String[] parts = (key.trim()).split("\\+");;
				if(parts.length == 1){
					System.out.println(key);
					RealExpr r = z3.MkRealConst(key);
					consts.put(key,r);
					return r;
				}else{
					ArithExpr[] res = new ArithExpr[parts.length];
					int i = 0;
					for (String part : parts) {
						res[i] = getConst(part);
						i++;
					}
					return (RealExpr) z3.MkAdd(res);
				}
				
			} catch (Z3Exception e) {
				e.printStackTrace();
				return null;
			}
		}
		
	 
	 
	private static <S, A> BoolExpr calculateGama(GRGame<S> game,
			MTS<StrategyState<S, Integer>, A> mts, String END_TO_END_NAME)
			throws Z3Exception {
		 Stack<Pair<A, StrategyState<S, Integer>>> s  = new Stack<Pair<A, StrategyState<S, Integer>>>();
		 Stack<Pair<A, StrategyState<S, Integer>>> trace  = new Stack<Pair<A, StrategyState<S, Integer>>>();
		 
		 String END_TO_END_START = "s"+ END_TO_END_NAME;
		 String END_TO_END_END = "e" + END_TO_END_NAME;
		 String END_TO_END_TIME = TimeUtils.getTimeLabel(END_TO_END_START);
		 String END_TO_END_STOPWATCH = TimeUtils.getTimerFromTime(END_TO_END_TIME);
		 
//		 List<BoolExpr> z3Gamas = new ArrayList<BoolExpr>();
		 
		 
		 Map<StrategyState<S, Integer>,TimedState> timedStates = new HashMap<StrategyState<S, Integer>,TimedState>();
		 Map<TimedState,Set<String>> actTimers = new HashMap<TimedState,Set<String>>();
		 
		 
		 //End Z3 Definitions
		 allTimers.add(END_TO_END_STOPWATCH);
		 
		 addConst(END_TO_END_TIME);
		 
		 Set<String> actualTimers =new HashSet<String>(); 
		 
		 actualTimers.add(END_TO_END_STOPWATCH);
		 
		 
		 TimedState ending = new TimedState(z3.MkTrue());
		 TimedState initial = new TimedState(z3.MkTrue());
		 TimedAutomata a = new TimedAutomata(initial);
		 a.addWinning(ending);
		 Set<RealExpr> actualValuations = new HashSet<RealExpr>();
			
	
		 actualValuations.add(getConst(END_TO_END_STOPWATCH));
		 actualValuations.add(getConst(URGENT_VAR));
		 TimedState second = new TimedState(URG_COND);

		 initial.addSuccessor(z3.MkTrue(), actualValuations, END_TO_END_START, second);
		 
		 actTimers.put(initial, new HashSet<String>());
		 actTimers.put(second, actualTimers);
		 
		 
		 //Add successors of initial state
		 for (Pair<A, StrategyState<S, Integer>> transState : mts.getTransitions(mts.getInitialState(), TransitionType.REQUIRED)) {
			 s.push(transState);
			 translateTransitionToPTA(mts, timedStates, actTimers, second, transState);
		 }
		 
		 
		 //DFS to add all the transitions up to the first goal 
		 while(!s.isEmpty()){
			 Pair<A, StrategyState<S, Integer>> v = s.pop();
			 
			 if(game.getGoal().getGuarantee(1).contains(v.getSecond().getState())){
				 BoolExpr entranceCondition = z3.MkEq(consts.get(END_TO_END_STOPWATCH), consts.get(END_TO_END_TIME));
				 Set<RealExpr> resetedClocks = new HashSet<RealExpr>();
				 resetedClocks.add(getConst(URGENT_VAR));
				 timedStates.get(v.getSecond()).addSuccessor(entranceCondition, resetedClocks, END_TO_END_END ,ending);
				 
//				 BoolExpr gama = getGamaTrace(trace,result1,game, END_TO_END_TIME);
//				 z3Gamas.add(gama);
				 
				 if(!s.isEmpty()){
					 Pair<A, StrategyState<S, Integer>> next = s.lastElement();
					 while(!trace.isEmpty() && !isSuccessor(trace.lastElement(), next,mts)){
						 trace.pop();
					 }
				 }
			 }else{
				 trace.add(v);
				 for (Pair<A, StrategyState<S, Integer>> pair : mts.getTransitions(v.getSecond(), TransitionType.REQUIRED)) {
					 s.push(pair);
					 translateTransitionToPTA(mts, timedStates, actTimers, timedStates.get(v.getSecond()), pair);
				 }
			 }
		 }
		 
//		 BoolExpr[] or = new BoolExpr[z3Gamas.size()];
//		 int i = 0;
//		 for (BoolExpr boolExpr : z3Gamas) {
//			or[i++] = boolExpr;
//		 }
		 
		 return calculateGama(a);
		 
//		 return z3.MkOr(or);
	}


	private static BoolExpr calculateGama(TimedAutomata a) {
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
							BoolExpr expr = pre(next, next.getTransition(s), s, calculated.get(s));
							or[i] = expr;
							i++;
						}
						calculated.put(next, z3.MkOr(or));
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
		return calculated.get(a.getInicial());
	}



	private static BoolExpr pre(TimedState s1, TimedTrace e, TimedState s2, BoolExpr phi) {
		return left(s1, cosito(e, leftRight(s2,phi)));
	}


	private static BoolExpr cosito(TimedTrace e, BoolExpr phi) {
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


	private static BoolExpr leftRight(TimedState s2, BoolExpr phi) {
		return left(s2,phi);
	}
	
	 private static BoolExpr left(TimedState s2, BoolExpr phi){
		 BoolExpr res = null;
		 try {
			 if(s2.getCondition().equals(URG_COND)){
				 BoolExpr[] expr = new BoolExpr[2];
				 expr[0] = s2.getCondition();
				 expr[1] = phi;
				 res = z3.MkAnd(expr);
			 }else{
				 res = right(s2, phi); 
			 }	
		 } catch (Z3Exception e1) {
			 e1.printStackTrace();
		 }
		 return res;
	 }
	
	 private static BoolExpr right(TimedState s2, BoolExpr phi){
		 BoolExpr res = null;
		 try {
			 BoolExpr[] or = new BoolExpr[2];
			 BoolExpr[] and = new BoolExpr[2];
			 and[0] = phi;
			 and[1] = s2.getCondition();
			 or[0] 	= z3.MkAnd(and);
			 or[1] 	= z3Existencial(phi, allTimers);
			 res = z3.MkOr(or);
		 } catch (Z3Exception e1) {
			 e1.printStackTrace();
		 }
		 return res;
	 }


	private static <A,S> void translateTransitionToPTA(
			MTS<StrategyState<S, Integer>, A> result,
			Map<StrategyState<S, Integer>,TimedState> timedStates,
			Map<TimedState, Set<String>> actTimers,
			TimedState previous, Pair<A, StrategyState<S, Integer>> transState)
			throws Z3Exception {
		
		TimedState next;
		Set<RealExpr> actualValuations = new HashSet<RealExpr>();
		BoolExpr entranceCondition = null;
		
		Set<String> actualTimers = actTimers.get(previous);
		
		String transition = (String) transState.getFirst();
		String timer = TimeUtils.getTimer(transition);
		RealExpr realTimer = getConst(timer);
		
		if(TimeUtils.isStarting(transition)){
			actualValuations.add(realTimer);
			actualTimers.add(timer);
			allTimers.add(timer);
			String time = TimeUtils.getTimeFromTimer(timer);
			consts.put(time, z3.MkRealConst(time));
			entranceCondition = z3.MkTrue();
		}else if(TimeUtils.isEnding(transition)){
			entranceCondition = z3.MkEq(consts.get(timer), consts.get(TimeUtils.getTimeFromTimer(timer)));
			actualTimers.remove(timer);
		}else{
			entranceCondition = z3.MkTrue();
		}
		
		BoolExpr condition;
		if(!TimeUtils.isNotTransient(transState, result)){
			condition = URG_COND;
			actualValuations.add(getConst(URGENT_VAR));
		}
		else{
			condition = respectZ3Timers(actualTimers);
		}
		
		if(!timedStates.keySet().contains(transState.getSecond())){
			next =  new TimedState(condition);
			timedStates.put(transState.getSecond(), next);
		 }else{
			 next = timedStates.get(transState.getSecond());
		 }
		
		actTimers.put(next,actualTimers);
		
		previous.addSuccessor(entranceCondition, actualValuations, transition, next);
	}
	

	private static String Z3toList(List<String> expresions) {
		return expresions.toString().replace("[", "").replace("]", "");
	}


	private static <A,S> boolean isSuccessor(Pair<A, StrategyState<S, Integer>> lastElement,
			Pair<A, StrategyState<S, Integer>> next,
			MTS<StrategyState<S, Integer>, A> result) {
		 for (Pair<A, StrategyState<S, Integer>> pair : result.getTransitions(lastElement.getSecond(), TransitionType.REQUIRED)) {
			 if(pair.equals(next))
				 return true;
		 }
		return false;
	}


	
	//////    START GAMA    \\\\\\
	// Trying to reproduce Gama calculation from Parametric Temporized Automata
	
	
	private static String URGENT_VAR = "cfkz1";
	private static String URGENT = URGENT_VAR +"<=0";
	private static String TRUE = "TRUE";
	private static String AND  = "And";
	private static String OR   = "Or";
	private static Set<String> allTimers = new HashSet<String>();

	private static ArrayList<Set<String>> aliveTimers;
	
	public static <A,S> BoolExpr getGamaTrace(Stack<Pair<A, StrategyState<S, Integer>>> trace, MTS<StrategyState<S, Integer>, A> result, GRGame<S> game, String E2EndClock){		 
		 try {
		 ArrayList<String> entranceConditions = new ArrayList<String>(trace.size()+2);
		 ArrayList<HashMap<String,String>> valuations = new ArrayList<HashMap<String,String>>();
		 ArrayList<String> stateConditions = new ArrayList<String>(trace.size()+3);
		 aliveTimers = new ArrayList<Set<String>>(trace.size()+2);
		 
		 Set<String> actualTimers = new HashSet<String>();
		 
		 HashMap<String,String> actualValuations = new HashMap<String, String>();
		 
		 //Z3 Definitions
		 ArrayList<BoolExpr> z3EntranceCond = new ArrayList<BoolExpr>(trace.size()+2);
//		 ArrayList<BoolExpr> z3Valuations = new ArrayList<BoolExpr>();
		 ArrayList<BoolExpr> z3StateCond = new ArrayList<BoolExpr>(trace.size()+3);

		 
		 //End Z3 Definitions
		 allTimers.add(TimeUtils.getTimerFromTime(E2EndClock));
		 
		 addConst(E2EndClock);
		 
		 actualTimers.add(TimeUtils.getTimerFromTime(E2EndClock));
		 
		 stateConditions.add(TRUE);
		 z3StateCond.add(z3.MkTrue());
		 
		 actualValuations.put(TimeUtils.getTimerFromTime(E2EndClock),"0");
		 actualValuations.put(URGENT_VAR,"0");
		 valuations.add(actualValuations);
		 entranceConditions.add(TRUE);
		 z3EntranceCond.add(z3.MkTrue());
		 
		 stateConditions.add(URGENT);
		 z3StateCond.add(URG_COND);
		 
		 
		 for(Pair<A, StrategyState<S, Integer>> transState: trace){
			 actualValuations = new HashMap<String, String>();
			 String transition = (String) transState.getFirst();
			 String timer = TimeUtils.getTimer(transition);
			 
			 if(TimeUtils.isStarting(transition)){
				 actualValuations.put(timer,"0");
				 actualTimers.add(timer);
				 allTimers.add(timer);
				 consts.put(timer, z3.MkRealConst(timer));
				 String time = TimeUtils.getTimeFromTimer(timer);
				 consts.put(time, z3.MkRealConst(time));
				 entranceConditions.add(TRUE);
				 z3EntranceCond.add(z3.MkTrue());
			 }else if(TimeUtils.isEnding(transition)){
				 entranceConditions.add(timer+"==" + TimeUtils.getTimeFromTimer(timer));
				 z3EntranceCond.add(z3.MkEq(consts.get(timer), consts.get(TimeUtils.getTimeFromTimer(timer))));
				 actualTimers.remove(timer);
			 }
			 
			 aliveTimers.add(new HashSet<String>(actualTimers));
			 
			 if(!TimeUtils.isNotTransient(transState, result)){
				 stateConditions.add(URGENT);
				 z3StateCond.add(URG_COND);
				 actualValuations.put(URGENT_VAR,"0");
			 }
			 else{
				 stateConditions.add(respectTimers(actualTimers));
			     z3StateCond.add(respectZ3Timers(actualTimers));
			 }
			 
			 valuations.add(actualValuations);
		 }
		 
		 entranceConditions.add(TimeUtils.getTimerFromTime(E2EndClock) + "==" + E2EndClock);
		 z3EntranceCond.add(z3.MkEq(consts.get(TimeUtils.getTimerFromTime(E2EndClock)), consts.get(TimeUtils.getTimeFromTimer(E2EndClock))));

		 actualValuations = new HashMap<String, String>();
		 actualValuations.put(URGENT_VAR,"0");
		 valuations.add(actualValuations);

		 stateConditions.add(TRUE);
		 z3StateCond.add(z3.MkTrue());
		 
		 if(DEBUG_GAMA){
			 System.out.println("START GAMA");
			 System.out.println("Timers:"+ aliveTimers);
			 System.out.println("Entrance:"+ entranceConditions);
			 System.out.println("StateCond:"+ stateConditions);
			 System.out.println("Valuations:"+ valuations);
		 }
		 
		 int e = stateConditions.size()-2;
		 
		 String phi = TRUE;
		 
		 BoolExpr z3Phi = z3.MkTrue();
		 
		 while(e >= 0){
			 
//			 phi = arrowL(e, cosito(e, arrowLR(e,phi,entranceConditions, valuations, stateConditions, allTimers), 
//					 entranceConditions,valuations, stateConditions ),
//					 entranceConditions,valuations, stateConditions , allTimers);
//			 
			 z3Phi = (BoolExpr) z3ArrowL(e, z3Cosito(e, z3ArrowLR(e+1,z3Phi, z3StateCond, allTimers), 
					 z3EntranceCond,valuations),
					 z3StateCond , allTimers);
			 
//			 if(DEBUG_GAMA){
//				 System.out.println("Z3Phi" + z3Phi.toString());;
//				 System.out.println("SPhi" + phi.toString());
//			 }
			 
			 e--;
		 }
		 
//		 phi = phi.replace("TRUE", URGENT).replace("0<=0",URGENT).replace("And("+URGENT+" , "+URGENT+")",URGENT).replace("Tf", "Tf"+CID);
		 
//		 System.out.println("SPhi: " + phi);
//		 System.out.println("--------------");
//		 
//		 System.out.println("Z3Phi: " + z3Phi.toString());;
//		 System.out.println("FIN GAMA");
		 
		 return z3Phi;
		 } catch (Z3Exception e1) {
			 // TODO Auto-generated catch block
			 e1.printStackTrace();
		 }
		 return null;
	 }


	private static void addConst(String E2EndClock) throws Z3Exception {
		if(!consts.keySet().contains(TimeUtils.getTimerFromTime(E2EndClock)))
			consts.put(TimeUtils.getTimerFromTime(E2EndClock), z3.MkRealConst(TimeUtils.getTimerFromTime(E2EndClock)));
		if(!consts.keySet().contains(E2EndClock))
			consts.put(E2EndClock, z3.MkRealConst(E2EndClock));
	}
	 
	 
	 private static BoolExpr z3ArrowL(int e, BoolExpr formula, ArrayList<BoolExpr> z3StateCond, Set<String> allTimers2) {
		return z3ArrowLR(e, formula, z3StateCond, allTimers2);
	}


	private static BoolExpr respectZ3Timers(Set<String> actualTimers) {
			List<String> conditions = new ArrayList<String>();
			try {
				if(actualTimers.size() == 0) {
					return z3.MkTrue();
				}else if(actualTimers.size() == 1) {
					for (String timer : actualTimers) {
						return z3.MkLe(consts.get(timer), consts.get(TimeUtils.getTimeFromTimer(timer)));
					}
				}else {
					BoolExpr[] and = new BoolExpr[conditions.size()];
					int i = 0;
					for (String timer : conditions) {
						and[i++] = z3.MkLe(consts.get(timer), consts.get(TimeUtils.getTimeFromTimer(timer)));
					}
					return z3.MkAnd(and);
				}
			} catch (Z3Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			return null;
	}




	private static String arrowL(int e, String phi, ArrayList<String> entranceConditions,
			 ArrayList<HashMap<String,String>> valuations,ArrayList<String> stateConditions, Set<String> allTimers){
		 	return arrowLR(e, phi, entranceConditions,valuations,stateConditions, allTimers); 
//		 return phi;
	 }
	 
	 private static String arrowR(int e, String phi, ArrayList<String> entranceConditions,
			 ArrayList<HashMap<String,String>> valuations,ArrayList<String> stateConditions, Set<String> allTimers){
		 String res = "";
		 
		 
		 res = getFormula(OR, getFormula(AND, phi, stateConditions.get(e)), addExistencials(phi + " , " + stateConditions.get(e), allTimers));
		 
//		 res = "Or(And(" +  phi + " , " + stateConditions.get(e) + " ) , And("
//				 + addExistencials(phi + " , " + stateConditions.get(e), allTimers) + "))";
		 
		 return res;
	 }
	 
	 
	 private static BoolExpr z3ArrowR(int e, BoolExpr phi, ArrayList<BoolExpr> stateConditions, Set<String> allTimers){
		 BoolExpr res = null;
		 
		 try {
//		 res = getFormula(OR, getFormula(AND, phi, stateConditions.get(e)), addExistencials(phi + " , " + stateConditions.get(e), allTimers));
			 BoolExpr[] or = new BoolExpr[2];
			 BoolExpr[] and = new BoolExpr[2];
			 and[0] = phi;
			 and[1] = stateConditions.get(e);
			 or[0] 	= z3.MkAnd(and);
			 or[1] 	= z3Existencial(phi, allTimers);
			 res = z3.MkOr(or);
		} catch (Z3Exception e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		 return res;
	 }
	 
	 private static Set<String> allDeltas = new HashSet<String>();
	 
	 private static String addExistencials(String formula, Set<String> allTimers) {
		 String delta = deltaGenerator.getNextDelta();
		 allDeltas.add(delta);
		 boolean hasTimers = false;
		 for (String timer : allTimers) {
			String newFormula = formula.replace(timer, timer + "+" + delta);
			hasTimers = hasTimers || !formula.equals(newFormula);
			formula = newFormula;
		 }
//		 return formula;
		 if(hasTimers)
			 return "Exists("+ delta +","+ getFormula(AND, delta+">0", formula) +")";
		 else 
			 return formula;
	}
	 
	 private static Map<BoolExpr,BoolExpr> exp = new HashMap<BoolExpr, BoolExpr>();
	 
	 private static BoolExpr z3Existencial(BoolExpr formula, Set<String> allTimers) {
		 try {
			 String delta = deltaGenerator.getNextDelta();
			 allDeltas.add(delta);
//			 
//			 if(exp.keySet().contains(formula)){
//				 System.out.println(":)");
//				 return exp.get(formula);
//			 }
			 
			 RealExpr x = z3.MkRealConst(delta);
			 
			 Expr[] from = new Expr[allTimers.size()]; 
			 Expr[] to = new Expr[allTimers.size()]; 
			 Expr[] tempTo = new Expr[allTimers.size()]; 

			 int i = 0;
			 for (String timer : allTimers) {
				 RealExpr t = consts.get(timer);
				 RealExpr[] add = new RealExpr[2];
				 add[0] = consts.get(timer);
				 add[1] = x;
				 from[i] = t;
				 to[i] = z3.MkAdd(add);
				 tempTo[i] = z3.MkRealConst(i+tempVarGenerator.getNextDelta());
				 i++;
			 }
			 
			 BoolExpr[] and = new BoolExpr[2];
			 BoolExpr tmp = (BoolExpr) formula.Substitute(from,tempTo);
			 and[0] = (BoolExpr) tmp.Substitute(tempTo,to);
			 and[1] = z3.MkLe(z3.MkReal(0), x);
			 Expr p = z3.MkAnd(and);
			 
			 Expr ex = z3.MkExists(new Expr[] {x}, p, 1, null, null, null, null);
			 
//			 return (BoolExpr) ex;
			 
			 
			 
			 Long timestamp = (Calendar.getInstance().getTimeInMillis());
			 StringBuffer sb =  new StringBuffer();
//			 sb.append(z3.SMTLIBDecls().toString());
//			 sb.append(z3.SMTLIBFormulas().toString());
//			 sb.append(z3.SMTLIBDecls().toString());
			 sb.append(ex.SExpr().toString());
			 printToFile(sb.toString(), timestamp+"_PRE");
			 
			 Goal g = z3.MkGoal(true, true, false);
			 g.Assert((BoolExpr)ex);
			 Tactic tac = z3.MkTactic("qe"); // quantifier elimination
			 ApplyResult a = tac.Apply(g); // look at a.Subgoals
			 
			 BoolExpr[] result = new BoolExpr[ a.Subgoals()[0].Formulas().length];
			 i=0;
			 for (BoolExpr boolExpr : a.Subgoals()[0].Formulas()) {
				result[i++] = boolExpr;
			 }
			 
			 BoolExpr res = (BoolExpr) z3.MkAnd(result).Simplify();
			 
			 exp.put(formula,res);
			 
			 printToFile(res.SExpr().toString(), timestamp+"_POST");

			 return res;
		 } catch (Z3Exception e) {
			 e.printStackTrace();
		 }
		 return null;
	 }
		 
	 
		private static BoolExpr z3ArrowLR(int e, BoolExpr phi,ArrayList<BoolExpr> stateConditions, Set<String> allTimers){
			 BoolExpr res = null; 
			 try {
				 if(stateConditions.get(e).equals(URG_COND)){
					 BoolExpr[] expr = new BoolExpr[2];
					 expr[0] = stateConditions.get(e);
					 expr[1] = phi;
					 res = z3.MkAnd(expr);
				 }else{
					 res = z3ArrowR(e,phi, stateConditions, allTimers);
				 }
			 } catch (Z3Exception e1) {
				 // TODO Auto-generated catch block
				 e1.printStackTrace();
			 }
			 return res;
		 }
	 
	private static String arrowLR(int e, String phi, ArrayList<String> entranceConditions,
			 ArrayList<HashMap<String,String>> valuations,ArrayList<String> stateConditions, Set<String> allTimers){
		 String res = "";
		 
		 if(stateConditions.get(e).equals(URGENT)){
			 res = getFormula(AND, URGENT, phi);
		 }else{
			 res = arrowR(e,phi,entranceConditions, valuations, stateConditions, allTimers);
		 }
		 
		 return res;
	 }
	 
	
	 private static BoolExpr z3Cosito(int e, BoolExpr boolExpr, ArrayList<BoolExpr> entranceConditions,
			 ArrayList<HashMap<String,String>> valuations){
		 BoolExpr res = entranceConditions.get(e);
		 
		 try {
			if(!boolExpr.IsTrue() ){
				 HashMap<String,String> actualValuations = valuations.get(e);
				 
				 Expr[] from = new Expr[actualValuations.size()];
				 Expr[] to = new Expr[actualValuations.size()];

				 int i = 0;
				 
				 for (String symbol : actualValuations.keySet()) {
					 String value = actualValuations.get(symbol);
					 from[i] = consts.get(symbol);
					 to[i] = z3.MkReal(value);
					 i++;
				 }
				 boolExpr = (BoolExpr) boolExpr.Substitute(from, to);
				 BoolExpr[] and = new BoolExpr[2];
				 and[0] = boolExpr;
				 and[1] = res;
				 res = z3.MkAnd(and);
			 }
		} catch (Z3Exception e1) {
			e1.printStackTrace();
		}
		 
		 return res;
	 }
	
	
	
	 private static String cosito(int e, String phi, ArrayList<String> entranceConditions,
			 ArrayList<HashMap<String,String>> valuations,ArrayList<String> stateConditions){
		 String res = entranceConditions.get(e);
		 
		 if(phi!=TRUE && phi!=""){
			 HashMap<String,String> actualValuations = valuations.get(e);
			 
			 for (String symbol : actualValuations.keySet()) {
				 String value = actualValuations.get(symbol);
				 phi = phi.replace(symbol, value);
			 }
			 res = getFormula(AND, res, phi);
		 }
		 
		 return res;
	 }
	 
	 private static String getFormula(String z3Symbol, String left, String right){
		 if(isTrivial(left) && isTrivial(right))
			 return TRUE;
		 else if(isTrivial(left))
			 return right;
		 else if(isTrivial(right))
			 return left;
		 return z3Symbol+"("+left + " , " + right + ")";
		 
	 }
	 
	 private static boolean isTrivial(String formula){
		 return formula.equals("0<=0") || formula.equals(TRUE);
	 }


	private static String respectTimers(Set<String> actualTimers) {
		List<String> conditions = new ArrayList<String>();
		for (String timer : actualTimers) {
			conditions.add(timer +"<=" + TimeUtils.getTimeFromTimer(timer));
		}
		if(conditions.isEmpty())
			return TRUE;
		else if(conditions.size() == 1)
			return conditions.get(0);
		else 
			return "And("+Z3toList(conditions)+")";
			
//			return conditions.toString().replace(",", " && ");
	}
	
	private static void printToFile(String content, String name) {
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
	
}