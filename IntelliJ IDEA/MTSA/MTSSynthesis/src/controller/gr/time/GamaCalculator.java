package controller.gr.time;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

import org.apache.commons.lang.math.RandomUtils;

import ac.ic.doc.commons.relations.Pair;
import ac.ic.doc.mtstools.model.MTS;
import ac.ic.doc.mtstools.model.MTS.TransitionType;

import com.microsoft.z3.ApplyResult;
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

public abstract class GamaCalculator<A,S> {
	
	private static boolean DEBUG_GAMA = true;
	private static String controllerLabel;
	private static  Integer CID;
	private static DeltaGenerator deltaGenerator = new DeltaGenerator();
	private static DeltaGenerator tempVarGenerator = new DeltaGenerator();
	
	private static Context z3;
	private static Map<String,RealExpr> consts;
	private static RealExpr URG_VAR;
	private static BoolExpr URG_COND;

	
	 public static <A,S> void compareControllers(GRGame<S> game, ArrayList<MTS<StrategyState<S, Integer>, A>> results ){
		 try {
			 
			 MTS<StrategyState<S, Integer>, A> result1 = results.get(0);
			 MTS<StrategyState<S, Integer>, A> result2 = results.get(1);

			 String E2EndClock1 = "Tf1";
			 String E2EndClock2  = "Tf2";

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

			 BoolExpr gama1 = calculateGama(game, result1, E2EndClock1);
			 BoolExpr gama2 = calculateGama(game, result2, E2EndClock2);
			 
			 BoolExpr question1 = z3.MkGt(consts.get(E2EndClock2), consts.get(E2EndClock1));
			 
			 List<BoolExpr> truth = new ArrayList<BoolExpr>();
			 truth.add(gama1);
			 truth.add(gama2);
			 Status s1 = check(truth, question1);

			 BoolExpr question2 = z3.MkGt(consts.get(E2EndClock1), consts.get(E2EndClock2));
			 Status s2 = check(truth, question2);
			 
			 System.out.println(E2EndClock1 +" < "+ E2EndClock2 + ":" + s1);
			 System.out.println(E2EndClock1 +" > "+ E2EndClock2 + ":" + s2);

		 } catch (Z3Exception e) {
			 e.printStackTrace();
			 return;
		 }
		 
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
	
	
//	
//	 public static <A,S> void compareControllers(GRGame<S> game, ArrayList<MTS<StrategyState<S, Integer>, A>> results ){
//		 try {
//			 
//			 MTS<StrategyState<S, Integer>, A> result1 = results.get(0);
//			 MTS<StrategyState<S, Integer>, A> result2 = results.get(1);
//
//			 String E2EndClock1 = "Tf1";
//			 String E2EndClock2  = "Tf2";
//
//			 //Start Z3 Definitions
//			 consts = new HashMap<String,RealExpr>(); 
//			 z3 = new Context();
//			 URG_VAR = z3.MkRealConst(URGENT_VAR);
//			 URG_COND = z3.MkLe(URG_VAR, z3.MkReal(0));
//			 consts.put(URGENT_VAR,URG_VAR);
//			 tempVarGenerator.setSymbol("VW40");
//			 deltaGenerator.changeSymbol();
//			 allDeltas = new HashSet<String>();
//			 allTimers = new HashSet<String>();
//
//			 BoolExpr gama1 = calculateGama(game, result1, E2EndClock1);
//			 BoolExpr gama2 = calculateGama(game, result2, E2EndClock2);
//			 
//			 Solver solver = z3.MkSolver("Q1");
//			 solver.Assert(gama1);
//			 solver.Assert(gama2);
//			 BoolExpr question1 = z3.MkGt(consts.get(E2EndClock2), consts.get(E2EndClock1));
//			 solver.Assert(question1);
//			 Status s = solver.Check();
//			 System.out.println(s);
//			 
//			 Solver solver2 = z3.MkSolver("Q2");
//			 solver2.Assert(gama1);
//			 solver2.Assert(gama2);
//			 BoolExpr question2 = z3.MkGt(consts.get(E2EndClock1), consts.get(E2EndClock2));
//			 solver2.Assert(question2);
//			 s = solver2.Check();
//			 System.out.println(s);
//
//			 
//			 
//
//		 } catch (Z3Exception e) {
//			 e.printStackTrace();
//			 return;
//		 }
//		 
//	 }


	private static <S, A> BoolExpr calculateGama(GRGame<S> game,
			MTS<StrategyState<S, Integer>, A> result, String E2EndClock)
			throws Z3Exception {
		 Stack<Pair<A, StrategyState<S, Integer>>> s  = new Stack<Pair<A, StrategyState<S, Integer>>>();
		 Stack<Pair<A, StrategyState<S, Integer>>> trace  = new Stack<Pair<A, StrategyState<S, Integer>>>();
		 
		 CID = RandomUtils.nextInt()%100;
		 
		 setControllerLabel("C"+CID);
		 List<BoolExpr> z3Gamas = new ArrayList<BoolExpr>();
		 
		 //Add successors of initial state
		 for (Pair<A, StrategyState<S, Integer>> pair : result.getTransitions(result.getInitialState(), TransitionType.REQUIRED)) {
			 s.push(pair);
		 }
		 while(!s.isEmpty()){
			 Pair<A, StrategyState<S, Integer>> v = s.pop();
			 if(game.getGoal().getGuarantee(1).contains(v.getSecond().getState())){
				 BoolExpr gama = getGamaTrace(trace,result,game,E2EndClock);
				 z3Gamas.add(gama);
				 if(!s.isEmpty()){
					 Pair<A, StrategyState<S, Integer>> next = s.lastElement();
					 while(!trace.isEmpty() && !isSuccessor(trace.lastElement(), next,result)){
						 trace.pop();
					 }
				 }
			 }else{
				 trace.add(v);
				 for (Pair<A, StrategyState<S, Integer>> pair : result.getTransitions(v.getSecond(), TransitionType.REQUIRED)) {
					 s.push(pair);
				 }
			 }
		 }
		 
		 
		 BoolExpr[] or = new BoolExpr[z3Gamas.size()];
		 
		 int i = 0;
		 for (BoolExpr boolExpr : z3Gamas) {
			or[i++] = boolExpr;
		 }
		 
		 return z3.MkOr(or);
	}
	

	private static String Z3toList(List<String> expresions) {
		return expresions.toString().replace("[", "").replace("]", "");
	}


	private static boolean isEnding(String action) {
		String actionNoId = removeInicialIds(action);
		return actionNoId.startsWith("e");
	}
	
	private static boolean isStarting(String action) {
		String actionNoId = removeInicialIds(action);
		return actionNoId.startsWith("s");
	}


	private static String getTimeLabel(String action){
		if(isEnding(action))
			return "T" + action.replaceFirst("e", "").replace(".", "");
		else 
			return "T" + action.replaceFirst("s", "").replace(".", "");
	}

	 private static <A,S> boolean isNotTransient(Pair<A, StrategyState<S, Integer>> a, MTS<StrategyState<S, Integer>, A> result){
		 	 for (Pair<A, StrategyState<S, Integer>> pair : result.getTransitions(a.getSecond(), TransitionType.REQUIRED)) {
		 		String action = ((String) pair.getFirst());
				 if(!isEnding(action))
					 return false;
			 }
		 return true;
	 }

	private static String removeInicialIds(String string) {
		return string.replaceFirst("\\d+.", "");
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


	public static String getControllerLabel() {
		return controllerLabel;
	}


	public static void setControllerLabel(String controllerLabel) {
		GamaCalculator.controllerLabel = controllerLabel;
	}
	
	
	//////    START GAMA    \\\\\\
	// Trying to reproduce Gama calculation from Parametric Temporized Automata
	
	private static String getTimer(String action){
		return getTimeLabel(action).replaceFirst("T", "t");
	}
	
	private static String getTimeFromTimer(String timer){
		return timer.replaceFirst("t","T");
	}
	
	private static String getTimerFromTime(String timer){
		return timer.replaceFirst("T","t");
	}
	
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
		 allTimers.add(getTimerFromTime(E2EndClock));
		 
		 addConst(E2EndClock);
		 
		 actualTimers.add(getTimerFromTime(E2EndClock));
		 
		 stateConditions.add(TRUE);
		 z3StateCond.add(z3.MkTrue());
		 
		 actualValuations.put(getTimerFromTime(E2EndClock),"0");
		 actualValuations.put(URGENT_VAR,"0");
		 valuations.add(actualValuations);
		 entranceConditions.add(TRUE);
		 z3EntranceCond.add(z3.MkTrue());
		 
		 stateConditions.add(URGENT);
		 z3StateCond.add(URG_COND);
		 
		 
		 for(Pair<A, StrategyState<S, Integer>> transState: trace){
			 actualValuations = new HashMap<String, String>();
			 String transition = (String) transState.getFirst();
			 String timer = getTimer(transition);
			 
			 if(isStarting(transition)){
				 actualValuations.put(timer,"0");
				 actualTimers.add(timer);
				 allTimers.add(timer);
				 consts.put(timer, z3.MkRealConst(timer));
				 String time = getTimeFromTimer(timer);
				 consts.put(time, z3.MkRealConst(time));
				 entranceConditions.add(TRUE);
				 z3EntranceCond.add(z3.MkTrue());
			 }else if(isEnding(transition)){
				 entranceConditions.add(timer+"==" + getTimeFromTimer(timer));
				 z3EntranceCond.add(z3.MkEq(consts.get(timer), consts.get(getTimeFromTimer(timer))));
				 actualTimers.remove(timer);
			 }
			 
			 aliveTimers.add(new HashSet<String>(actualTimers));
			 
			 if(!isNotTransient(transState, result)){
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
		 
		 entranceConditions.add(getTimerFromTime(E2EndClock) + "==" + E2EndClock);
		 z3EntranceCond.add(z3.MkEq(consts.get(getTimerFromTime(E2EndClock)), consts.get(getTimeFromTimer(E2EndClock))));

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
		if(!consts.keySet().contains(getTimerFromTime(E2EndClock)))
			consts.put(getTimerFromTime(E2EndClock), z3.MkRealConst(getTimerFromTime(E2EndClock)));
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
					for (String timer : conditions) {
						return z3.MkLe(consts.get(timer), consts.get(getTimeFromTimer(timer)));
					}
				}else {
					BoolExpr[] and = new BoolExpr[conditions.size()];
					int i = 0;
					for (String timer : conditions) {
						and[i++] = z3.MkLe(consts.get(timer), consts.get(getTimeFromTimer(timer)));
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
			conditions.add(timer +"<=" + getTimeFromTimer(timer));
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