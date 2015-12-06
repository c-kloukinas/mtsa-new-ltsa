package controller.gr.time;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

import org.apache.commons.lang.math.RandomUtils;

import ac.ic.doc.commons.relations.Pair;
import ac.ic.doc.mtstools.model.MTS;
import ac.ic.doc.mtstools.model.MTS.TransitionType;

import com.microsoft.z3.Context;
import com.microsoft.z3.RealExpr;
import com.microsoft.z3.Z3Exception;

import controller.game.gr.StrategyState;
import controller.model.gr.GRGame;

public abstract class TimeCalculator<A,S> {
	
	private static boolean USE_SECUTRACE_IMPLE = false;
	private static String NO_RELATION = "";
	private static String controllerLabel;
	private static Set<String> allTimers = new HashSet<String>();

	private static Context z3;
	private static Map<String,RealExpr> consts;

	 public static <A,S> void calculateControllerExpression(GRGame<S> game, MTS<StrategyState<S, Integer>, A> result ){
		 getZ3Py(game, result, "C");
	 }

	
	 public static <A,S> void compareControllers(GRGame<S> game, ArrayList<MTS<StrategyState<S, Integer>, A>> results ){
		 try {
			 
			 MTS<StrategyState<S, Integer>, A> result1 = results.get(0);
			 MTS<StrategyState<S, Integer>, A> result2 = results.get(1);

			 
			 String E2EndClock1 = "Tf1";
			 String E2EndClock2  = "Tf2";
			 

			 //Start Z3 Definitions
			 consts = new HashMap<String,RealExpr>(); 
			 z3 = new Context();
			 allTimers = new HashSet<String>();
			 allTimers.add(E2EndClock1);
			 allTimers.add(E2EndClock2);

			 String gama1 = getZ3Py(game, result1, E2EndClock1);
			 String gama2 = getZ3Py(game, result2, E2EndClock2);
			 
			 
			 StringBuffer q1 = new StringBuffer();
			 StringBuffer q2 = new StringBuffer();
			 
			 
			 addPre(gama1, gama2, q1);
			 addPre(gama1, gama2, q2);
			 q1.append("s.add(" + E2EndClock1+" > "+E2EndClock2 + ")");
			 q2.append("s.add(" + E2EndClock1+" < "+E2EndClock2 + ")");
			 
			 addPost(q1);
			 addPost(q2);
			 SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd_hhmm");
			 String dir = System.getProperty("user.dir");
			 String timestamp = format.format(Calendar.getInstance().getTime());
			 
			 printToFile(q1.toString(), dir+timestamp+"_A.py");
			 printToFile(q2.toString(), dir+timestamp+"_B.py");
		 } catch (Z3Exception e) {
			 e.printStackTrace();
			 return;
		 }
		 
	 }




	private static void addPost(StringBuffer q1) {
		q1.append("\n");
		q1.append("print s.check()");
		q1.append("\n");
	}


	private static void addPre(String gama1, String gama2, StringBuffer q1) {
		q1.append("from z3 import *");					 
		q1.append("\n");
		
		q1.append("s = Solver()");
		q1.append("\n");
		
		q1.append(getZ3Timers());
		q1.append("\n");
		
		q1.append(gama1);
		q1.append("\n");
		
		q1.append(gama2);
		q1.append("\n");

	}
	
	 public static <A,S> String getZ3Py(GRGame<S> game, MTS<StrategyState<S, Integer>, A> result, String controller){
		 Stack<Pair<A, StrategyState<S, Integer>>> s  = new Stack<Pair<A, StrategyState<S, Integer>>>();
		 Stack<Pair<A, StrategyState<S, Integer>>> trace  = new Stack<Pair<A, StrategyState<S, Integer>>>();
		 

		 setControllerLabel(controller);
		 
		 StringBuffer sb = new StringBuffer();
		 Set<String> z3Ands = new HashSet<String>();
		 Set<String> allTimes = new HashSet<String>();
		 Set<String> latex = new HashSet<String>();
		 Set<Pair<Set<String>, Set<String>>> repes = new HashSet<Pair<Set<String>, Set<String>>>(); 
		 //Add successors of initial state
		 for (Pair<A, StrategyState<S, Integer>> pair : result.getTransitions(result.getInitialState(), TransitionType.REQUIRED)) {
			 s.push(pair);
		 }
		 while(!s.isEmpty()){
			 Pair<A, StrategyState<S, Integer>> v = s.pop();
			 if(game.getGoal().getGuarantee(1).contains(v.getSecond().getState())){
				 
				 List<Set<Pair<A, StrategyState<S, Integer>>>> nTTrace = getNTTrace(trace,result);
				 String timeExp = getTimeExpression(nTTrace);
				 List<String> expression = getTimeExpressionList(nTTrace);
				 addIfNot(timeExp,allTimes);
				 List<String> conditions = getTimeConditions(nTTrace, trace);
				 System.out.println("Trace:" + trace);
				 System.out.println("Conditions:" + conditions);
				 System.out.println("-----------------------------");
				 Pair<Set<String>, Set<String>> p = new Pair<Set<String>, Set<String>>(new HashSet(conditions), new HashSet(expression));
				 if(!repes.contains(p)){
					 z3Ands.add(z3TransformList(conditions,expression));
					 latex.add(getConditionLatex(conditions) + " $\\implies$ " + getExpressionsLatex(expression) ); 
					 repes.add(p);
				 }
				 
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
		 
//		 System.out.println(sb.toString());
//		 System.out.println("Model time:" + allTimes.toString());
//		 System.out.println("Latex Time: " + allTimes.toString().replace("0 + ", "").replace(",","\\\\ &").replace("|", "$\\equiv$ "));
//		 System.out.println("Latex:");
//		 System.out.println(latex.toString().replace(",","\\\\ &").replace("[","").replace("]",""));
		 
		 return getZ3PyStrExp(z3Ands);
	 }
	
	
	
	
	
	
 
	private static String getExpressionsLatex(List<String> expression) {
		return expression.toString().replace("[","").replace("]","").replace(getControllerLabel(),"Tf").replace(",", "$\\equiv$ ").replace("==","$=$");
	}

	private static String getConditionLatex(List<String> conditions) {
		if(conditions.isEmpty()){
			return "True";
		}else{			
			return conditions.toString().replace("[","").replace("]","").replace(",", " $\\wedge$ ").
					replace(">=","$\\geq$").replace("<=","$\\leq$")
					.replace(">","$>$").replace("<","$<$").replace("==","$=$");
		}
	}

	private static String getZ3Timers() {
		return getZ3Variables(allTimers);
	}


	private static String getZ3Variables(Collection<String> variables) {
		String timers = variables.toString().replace("[", "").replace("]","").replace("t", "T");
		return (timers + " = Reals('" + timers.replace(",","") + "')");
		
	}

	private static String getZ3PyStrExp(Collection<String> z3Ands) {
		String formula = "Or("+Z3toList(z3Ands)+")";
		 return "s.add("+formula+")";
	}
	

	private static String z3TransformList(List<String> conditions, List<String> expresions) {
		if(conditions.isEmpty())
			if(expresions.size() == 1)
				return Z3toList(expresions);
			else 
				return "And(" + Z3toList(expresions) + ")";
		else 
			return "And("+Z3toList(conditions) + "," + Z3toList(expresions) + ")";
	}



	private static String Z3toList(Collection<String> expresions) {
		return expresions.toString().replace("[", "").replace("]", "");
	}
	
	
	private static <A,S> List<ArrayList<String>> getSecuNTtrace(Stack<Pair<A, StrategyState<S, Integer>>> trace, 
			List<Set<Pair<A, StrategyState<S, Integer>>>> nTTrace, Set<String> notInstantTimeLabels){
		
		List<ArrayList<String>> result = new ArrayList<ArrayList<String>>();
		ArrayList<String> actual = new ArrayList<String>();
		
		int i = 0;
		
		for (Pair<A, StrategyState<S, Integer>> element : trace) {
			if(!nTTrace.get(i).contains(element)){
				i++;
				result.add(actual);
				actual = new ArrayList<String>();
			}
			String action = (String) element.getFirst();
			if(notInstantTimeLabels.contains(getTimeLabel(action)))
				actual.add(action);
		}
		
		if(!actual.isEmpty())
			result.add(actual);
		
		return result;
	}

	private static <A,S> List<String> getTimeConditions(List<Set<Pair<A, StrategyState<S, Integer>>>> nTTrace, Stack<Pair<A, StrategyState<S, Integer>>> trace){
		 List<String> relations = new ArrayList<String>();
		 List<String> timeRelations = new ArrayList<String>();
		 HashMap<String, Pair<Integer,Integer>> positions = new HashMap<String, Pair<Integer,Integer>>();
		 ArrayList<Set<String>> ends = new ArrayList<Set<String>>(nTTrace.size());
		 for (int i=0; i<nTTrace.size(); i++) {
			 ends.add(i, new HashSet<String>());
		 }
		 
		 for (int i = nTTrace.size()-1; i >=0 ; i--) {
			 Set<Pair<A, StrategyState<S, Integer>>> ntState = nTTrace.get(i);
			 
			 //First addTimeZeroExpresions
			 Set<Pair<A, StrategyState<S, Integer>>> instantEndings = getInstantEndings(ntState);
			 for (Pair<A, StrategyState<S, Integer>> pair : instantEndings) {
				 String timeLabel = getTimeLabel((String) pair.getFirst());
				 allTimers.add(timeLabel);
				 timeRelations.add(timeLabel + "==0");
			 }
			 
			 //Generates positions table of not instant
			 Set<Pair<A, StrategyState<S, Integer>>> endings = getEndings(ntState);
			 for (Pair<A, StrategyState<S, Integer>> pair : endings) {
				 String timeLabel = getTimeLabel((String) pair.getFirst());
				 allTimers.add(timeLabel);
				 Integer start = h((String) pair.getFirst(),nTTrace,i);
				 positions.put(timeLabel, new Pair<Integer,Integer>(start,i));
				 ends.get(i).add(timeLabel);
			 }
		 }
		 
		 
		 List<ArrayList<String>> sNTtrace = getSecuNTtrace(trace, nTTrace, positions.keySet());
		 
//		 System.out.println("SECUTRACE:" + sNTtrace.toString());
		 
		 //Note: This grows... exponentially... we need to re-think or put just positions and accept the conditions...
		 
		 List<String> secuTraceConditions = new ArrayList<String>(getSecuTraceConditions(sNTtrace, positions, nTTrace));
		 
		 
		 addTimeRelations(trace, timeRelations, positions);
		 HashMap<String, Pair<Integer,Integer>> morePositions =  getMorePositions(positions, ends);
		 addRelations(nTTrace, relations, morePositions);
		 relations.addAll(timeRelations);
		 
		 if(USE_SECUTRACE_IMPLE){
			return secuTraceConditions; 
		 }else{
			 return relations;
		 }
		 
	 }

	private static <A,S> Set<String>  getSecuTraceConditions(List<ArrayList<String>> sNTtrace, HashMap<String, Pair<Integer, Integer>> positions, List<Set<Pair<A, StrategyState<S, Integer>>>> nTTrace) {
		//TODO: Remove nTTrace or secuTrace...
		
		ArrayList<ArrayList<String>> kk = new ArrayList<ArrayList<String>>();
		for (int i = 0; i< sNTtrace.size(); i++) {
			kk.add(new ArrayList<String>());
		}
		
//		String[] k = new String[sNTtrace.size()]; 
		
		Set<String> conditions = new HashSet<String>();
		Set<String> lastStarts = new HashSet<String>();
		Set<String> aliveTasks = new HashSet<String>();
		
		for(int i = 0; i < sNTtrace.size(); i++){
			List<String> actions = sNTtrace.get(i);
			Set<String> actualStarts = getStarts(actions);
			Set<String> endings = getEndings(actions);
			boolean existsStarts = actualStarts.size() > 0;
			if(existsStarts){
				for (String lastStart : lastStarts) {
					if(!endings.contains(getEndTransition(lastStart))){
						conditions.add(getTimeLabel(lastStart)+">0");
					}
				}
			}
			
			lastStarts = actualStarts;
//			System.out.println("Alive Tasks:" + aliveTasks);
//			System.out.println("Actual Endings:" + endings);
			
			for (String string : endings) {
				String Ti = getTimeLabel(string);
				aliveTasks.remove(getTimeLabel(string));
				int startPos = positions.get(Ti).getFirst();
				int endPos = positions.get(Ti).getSecond();
				kk.set(i, (ArrayList<String>) g2(nTTrace, i));
//				k[i] =  h(string, nTTrace, positions.get(string).getFirst()) + Ti;
				//Comparo con las que empezaron igual.
				String symbol = ">";
				if(!existsStarts)
					symbol = ">=";
				
				for(String alive : aliveTasks){
					int aliveStartPos = positions.get(alive).getFirst();
					int aliveEndPos = positions.get(alive).getSecond();
					
					if(startPos == aliveStartPos && endPos == aliveEndPos){
						conditions.add(alive + "==" + Ti);
					}
					else if(aliveStartPos >= startPos || (aliveStartPos < startPos && endPos < aliveEndPos)  ){
						
						List<String> timeOfStart = g2(nTTrace,positions.get(alive).getFirst());
						List<String> thisTime = kk.get(positions.get(alive).getFirst());
						
						if(!timeOfStart.isEmpty() && !thisTime.isEmpty()){
							for(String si : timeOfStart ){
								for (String string2 : thisTime) {
									conditions.add(si + "+" + alive + symbol + string2 + "+" + Ti);
								}
							} 
						}else if(!timeOfStart.isEmpty()){
							for(String si : timeOfStart ){
								conditions.add(si + "+" + alive + symbol + Ti);
							} 
						}else if(!thisTime.isEmpty()){
							for (String string2 : thisTime) {
								conditions.add(alive + symbol + string2 + "+" + Ti);
							}
						}else{
							conditions.add(alive + symbol + Ti);
						}
					}
				}
			}
			
			for (String string : actualStarts) {
				aliveTasks.add(getTimeLabel(string));
			}
		}
		
		return conditions;
	}


	private static Set<String> getEndings(List<String> actions) {
		Set<String> result = new HashSet<String>();
		for (String action : actions) {
			if(isEnding(action))
				result.add(action);
		}
		return result;
	}


	private static Set<String> getStarts(List<String> actions) {
		Set<String> result = new HashSet<String>();
		for (String action : actions) {
			if(isStarting(action))
				result.add(action);
		}
		return result;
	}


	private static <A,S> void addRelations(List<Set<Pair<A, StrategyState<S, Integer>>>> nTTrace,List<String> relations, HashMap<String, Pair<Integer, Integer>> positions) {
		for (String labelA : positions.keySet()) {
			for (String labelB : positions.keySet()) {
				if(labelA.compareTo(labelB) < 0 && isNotRedundantComparison(labelA,labelB)){
					String rel = getRelation(nTTrace, labelA, labelB, positions.get(labelA), positions.get(labelB));
					if(!rel.equals(NO_RELATION))
						relations.add(rel);
				}
			}
		 }
	}

	private static boolean isNotRedundantComparison(String labelA, String labelB) {
		String[] timeExpressionsA = (labelA.trim()).split("\\+");
		String[] timeExpressionsB = (labelB.trim()).split("\\+");
		return isNotOneOfTheOthers(timeExpressionsA,timeExpressionsB);
	}

	private static boolean isNotOneOfTheOthers(String[] timeExpressionsA,String[] timeExpressionsB) {
		boolean result = true;
		int i = 0;
		int j = 0;
		while(result && i < timeExpressionsA.length){
			while(result && j < timeExpressionsB.length){
				//I don't know why... but sometimes are spaces after the first trim
				result = !timeExpressionsA[i].trim().equals(timeExpressionsB[j].trim());
				j++;
			}
			i++;
		}
		return result;
	}


	private static <A,S> void addTimeRelations(Stack<Pair<A, StrategyState<S, Integer>>> trace,List<String> timeRelations, HashMap<String, Pair<Integer, Integer>> positions) {
		for (String labelA : positions.keySet()) {
			 if(positions.get(labelA).getSecond() - positions.get(labelA).getFirst() > 1 
					 || (positions.get(labelA).getSecond() - positions.get(labelA).getFirst() == 1 && startAnActionBefore(labelA,trace))){
				 timeRelations.add(labelA+">0");
			 }else{
				 timeRelations.add(labelA+">=0");
			 }
		 }
	}
	 
	 private static HashMap<String, Pair<Integer, Integer>> getMorePositions(HashMap<String, Pair<Integer, Integer>> positions, ArrayList<Set<String>> ends) {
		 HashMap<String, Pair<Integer, Integer>> result = new HashMap<String, Pair<Integer,Integer>>();
		 boolean[] visited = new boolean[ends.size()];
		 ArrayList<HashMap<String, Pair<Integer, Integer>>>  expresions = new ArrayList<HashMap<String, Pair<Integer,Integer>>>(ends.size());
		 for (int i = 0; i < ends.size(); i++) {
			expresions.add(i,new HashMap<String, Pair<Integer,Integer>>());
		 }
		 
		 for (int i = ends.size()-1; i >=0; i--) {
			 result.putAll(calculatePositionExp(i, visited, positions, ends, expresions));
		 }
		 
		 result.putAll(positions);
		 
		 return result;
	}


	private static synchronized HashMap<String, Pair<Integer, Integer>>  calculatePositionExp(int i, boolean[] visited, HashMap<String, Pair<Integer, Integer>> positions, ArrayList<Set<String>> ends, ArrayList<HashMap<String, Pair<Integer, Integer>>> expresions) {
		HashMap<String, Pair<Integer, Integer>> result = new HashMap<String, Pair<Integer,Integer>>();
		if(visited[i]){
			return expresions.get(i);
		}
		else if(i!=0){
			for (String label : ends.get(i)) {
				int start = positions.get(label).getFirst();
				HashMap<String, Pair<Integer,Integer>>  subRes = calculatePositionExp(start, visited, positions, ends, expresions);
				if(!subRes.isEmpty()){
					for (String string : subRes.keySet()) {
						result.put(string + " + " + label, new Pair<Integer,Integer>(subRes.get(string).getFirst(), positions.get(label).getSecond()));
					}
				}else{
					result.put(label, positions.get(label));
				}
				
			}
			expresions.add(i, result);
			visited[i] = true;
		}
		return result;
	}


	private static <A,S> boolean startAnActionBefore(String timeLabel ,Stack<Pair<A, StrategyState<S, Integer>>> trace){
		 boolean isAnStartBefore = false;
		 for (Pair<A, StrategyState<S, Integer>> pair : trace) {
			String action = (String) pair.getFirst();
			String timeLabelAction = getTimeLabel(action);
			if(isEnding(action) &&  timeLabelAction.equals(timeLabel))
				return isAnStartBefore;
			isAnStartBefore = isStarting(action) && !timeLabelAction.equals(timeLabel);
		}
		 return false;
	 }
	 
	 
	 private static <A,S> String getRelation(List<Set<Pair<A, StrategyState<S, Integer>>>> nTTrace, String labelA, String labelB, Pair<Integer,Integer> positionsA, Pair<Integer,Integer> positionsB){
		 Integer startA = positionsA.getFirst();
		 Integer startB = positionsB.getFirst();
		 Integer endA = positionsA.getSecond();
		 Integer endB = positionsB.getSecond();
		 String res = compareOneDirection(nTTrace, startA, startB, endA, endB, labelA, labelB);
		 if(!res.equals(NO_RELATION)){
			 return labelB + res + labelA;
				 
		 }else{
			 res = compareOneDirection(nTTrace, startB, startA, endB, endA, labelB, labelA);
			 if(!res.equals(NO_RELATION))
				 return labelA + res + labelB;
			 else
				 return NO_RELATION;
		 }
	 }

	 private static <A,S> Set<String>getSetActionsFrom(Set<Pair<A, StrategyState<S, Integer>>> nTTraceState){
		 Set<String> res = new HashSet<String>();
		 for (Pair<A, StrategyState<S, Integer>> set : nTTraceState) {
			 String label = (String) set.getFirst();
			 if(isEnding(label)){
				 res.add(getEndFromTimeLabel(getTimeLabel(label)));
			 }else if(isStarting(label)){
				 res.add(getStartFromTimeLabel(getTimeLabel(label)));
			 }
		 }
		 return res;
	 }

	private static <A,S>String compareOneDirection(List<Set<Pair<A, StrategyState<S, Integer>>>> nTTrace,
			Integer startA, Integer startB, Integer endA, Integer endB,String labelA, String labelB) {

		Integer originalEndA = endA;
		Integer originalEndB = endB;
		Integer originalStartA = startA;
		Integer originalStartB = startB;
		if(labelA.contains("+") || labelB.contains("+")){
			Set<String> removableLabels = new HashSet<String>();
			Set<String> borders = new HashSet<String>();
			borders.addAll(getBordersFrom(labelA));
			borders.addAll(getBordersFrom(labelB));
			removableLabels.addAll(allTransitionsFrom(labelA, borders));
			removableLabels.addAll(allTransitionsFrom(labelB, borders));
			
			
			for(int i = 0; i< nTTrace.size(); i++){
				Set<String> ntActions = getSetActionsFrom(nTTrace.get(i));
				if(removableLabels.containsAll(ntActions)){
					if(i < originalEndA){
						endA--;
					}
					if(i < originalEndB){
						endB--;
					}
					if(i < originalStartA){
						startA--;
					}
					if(i < originalStartB){
						startB--;
					}
				} 
			}
		}
		
		if(startA.equals(startB) && endA.equals(endB)){
			 return "==";
			 //R2,R6?
		 }else if((startA.equals(startB) && endInNextAlone(endA, endB,originalEndB,nTTrace, labelA, labelB))
				 || (endA.equals(endB) && startA < startB && hasRealEnds(nTTrace,originalStartB))){
			 return "<=";
		 }else if((startA.equals(startB) && endA-endB >= 1) || (startA< startB && endB < endA) || (endA.equals(endB) && startA < startB)){
			 return "<";
		 }else{
			 return NO_RELATION;
		 }
	}

	private static Set<String> getBordersFrom(String labelA) {
		Set<String> res = new HashSet<String>();
		String[] timeExpressions= labelA.trim().split("\\+");
		res.add(getStartFromTimeLabel(timeExpressions[0]));
		res.add(getStartFromTimeLabel(timeExpressions[timeExpressions.length-1]));
		return res;
	}

	private static Set<String> allTransitionsFrom(String labelA, Set<String> borders) {
		Set<String> result = new HashSet<String>();
		String[] timeExpressions= labelA.trim().split("\\+");
		for(int i=0; i < timeExpressions.length; i++){
			String start = getStartFromTimeLabel(timeExpressions[i]);
			String end = getEndFromTimeLabel(timeExpressions[i]);
			if(!borders.contains(end))
				result.add(end);
			if(!borders.contains(start))
				result.add(start);
		}
		return result;
	}


	private static <A,S>boolean hasRealEnds(List<Set<Pair<A, StrategyState<S, Integer>>>> nTTrace, Integer startB) {
		return getEndings(nTTrace.get(startB)).size() > 0;
	}

	private static <A,S> boolean endInNextAlone(Integer endA, Integer endB,Integer realEndB, List<Set<Pair<A, StrategyState<S, Integer>>>> nTTrace, String labelA, String labelB) {
		return endB.equals(endA-1) && nTTrace.get(realEndB).size() == 1;
	}

	private static void addIfNot(String string, Set<String> allTimes) {
		boolean exists = false;
		for (String string2 : allTimes) {
			if(isTheSame(string,string2)){
				exists = true;
				break;
			}
		}
		if(!exists)
			allTimes.add(string);
	}

	private static boolean isTheSame(String string, String string2) { 
		Map<String,Integer> timeExp1 = getMultiSet(string2);
		Map<String,Integer> timeExp2 = getMultiSet(string);
		
		return timeExp1.equals(timeExp2);
	}

	private static Map<String, Integer> getMultiSet(String string2) {
		String[] timeExpressions2 = string2.trim().split("\\+");
		Map<String,Integer> timeExpM = new HashMap<String,Integer>();
		for (String string3 : timeExpressions2) {
			if(timeExpM.containsKey(string3))
				timeExpM.put(string3, timeExpM.get(string3)+1);
			else
				timeExpM.put(string3,+1);
		}
		return timeExpM;
	}

	private static <A,S> String getTimeExpression(List<Set<Pair<A, StrategyState<S, Integer>>>> ntTrace) {
		return 	 g(ntTrace,ntTrace.size()-1);
	}
	
	private static <A,S> List<String> getTimeExpressionList(List<Set<Pair<A, StrategyState<S, Integer>>>> ntTrace) {
		List<String> result = new ArrayList<String>();
		for (String string : g2(ntTrace,ntTrace.size()-1)) {
			result.add(getControllerLabel() + " == " + string);
		}
		return 	result;
	}
	
	private static <A,S> List<String> g2(List<Set<Pair<A, StrategyState<S, Integer>>>> ntTrace, int i) {
		Set<Pair<A, StrategyState<S, Integer>>> endings = getEndings(ntTrace.get(i));
		List<String> result = new ArrayList<String>();
		if(ntTrace.indexOf(ntTrace.get(i)) == 0){
			return new ArrayList<String>();
		}else if(endings.size()>=1){
			for (Pair<A, StrategyState<S, Integer>> pair : endings) {
				String action = (String) pair.getFirst();
				List<String> rest = g2(ntTrace,h(action,ntTrace,i));
				if(!rest.isEmpty()){
					for (String string : rest) {
						result.add(string + " + " + getTimeLabel(action));
					}
				}else{
					result.add(getTimeLabel(action));
				}
			}
			return result;
		}else{
			return g2(ntTrace,i-1);
		}
	}
	
	private static <A,S> String g(List<Set<Pair<A, StrategyState<S, Integer>>>> ntTrace, int i) {
		Set<Pair<A, StrategyState<S, Integer>>> endings = getEndings(ntTrace.get(i));
		if(ntTrace.indexOf(ntTrace.get(i)) == 0){
			return "0 ";
		}else if(endings.size()==1){
			for (Pair<A, StrategyState<S, Integer>> pair : endings) {
				String action = (String)pair.getFirst();
				return g(ntTrace,h(action,ntTrace,i)) +" + "+ getTimeLabel(action) + " ";
			}
		}else if(endings.size()>=1){
			StringBuffer sb = new StringBuffer();
			sb.append("( ");
			for (Pair<A, StrategyState<S, Integer>> pair : endings) {
				String action = (String) pair.getFirst();
				sb.append(g(ntTrace,h(action,ntTrace,i)) +" + "+ getTimeLabel(action)+ " ");
				sb.append("|");
			}
			sb.replace(sb.length()-1, sb.length(), ")");
			return sb.toString();
		}else{
			return g(ntTrace,i-1);
		}
		return "";
	}
	

	private static <A,S> Integer h(String action,List<Set<Pair<A, StrategyState<S, Integer>>>> ntTrace,int i2) {
		String start = getStartTransition(action);
		for (int i = i2-1; i >=0 ; i--) {
			if(isTransition(start, ntTrace.get(i))){
				return i;
			}
		}
		return null;
	}


	private static <A,S> Set<Pair<A, StrategyState<S, Integer>>> getEndings(Set<Pair<A, StrategyState<S, Integer>>> actual) {
		Set<Pair<A, StrategyState<S, Integer>>> result = new HashSet<Pair<A, StrategyState<S, Integer>>>();
		for (Pair<A, StrategyState<S, Integer>> pair : actual) {
			String action = (String) pair.getFirst();
			if((isEnding(action) && !isTransition(getStartTransition(action), actual))){
				result.add(pair);
			}
		}
		return result;
	}
	
	
	private static <A,S> Set<Pair<A, StrategyState<S, Integer>>> getInstantEndings(Set<Pair<A, StrategyState<S, Integer>>> actual) {
		Set<Pair<A, StrategyState<S, Integer>>> result = new HashSet<Pair<A, StrategyState<S, Integer>>>();
		for (Pair<A, StrategyState<S, Integer>> pair : actual) {
			String action = (String) pair.getFirst();
			if((isEnding(action) && isTransition(getStartTransition(action), actual))){
				result.add(pair);
			}
		}
		return result;
	}

	private static boolean isEnding(String action) {
		String actionNoId = removeInicialIds(action);
		return actionNoId.startsWith("e");
	}
	
	private static boolean isStarting(String action) {
		String actionNoId = removeInicialIds(action);
		return actionNoId.startsWith("s");
	}

	private static String getStartTransition(String action) {
		return action.replaceFirst("e", "s");
	}
	
	private static String getEndTransition(String action) {
		return action.replaceFirst("s", "e");
	}
	
	private static String getStartFromTimeLabel(String action) {
		return action.replaceFirst("T", "s");
	}
	
	private static String getEndFromTimeLabel(String action) {
		return action.replaceFirst("T", "e");
	}

	private static String getTimeLabel(String action){
		if(isEnding(action))
			return "T" + action.replaceFirst("e", "").replace(".", "");
		else 
			return "T" + action.replaceFirst("s", "").replace(".", "");
	}

	private static <A,S> boolean isTransition(String action,Set<Pair<A, StrategyState<S, Integer>>> actual) {
		for (Pair<A, StrategyState<S, Integer>> pair : actual) {
			if(pair.getFirst().equals(action))
				return true;
		}
		return false;
	}


	private static <A,S> List<Set<Pair<A, StrategyState<S, Integer>>>> getNTTrace(Stack<Pair<A, StrategyState<S, Integer>>> trace, MTS<StrategyState<S, Integer>, A> result){
		 List<Set<Pair<A, StrategyState<S, Integer>>>> tms  = new LinkedList<Set<Pair<A, StrategyState<S, Integer>>>>();
		 Set<Pair<A, StrategyState<S, Integer>>> seq = new HashSet<Pair<A, StrategyState<S, Integer>>>();
		 for (Pair<A, StrategyState<S, Integer>> a : trace) {
			 seq.add(a);
			 if(isNotTransient(a,result)){
				 tms.add(seq);
				 seq = new HashSet<Pair<A, StrategyState<S, Integer>>>();
			 }
		 }
		 if(!seq.isEmpty())
			 tms.add(seq);
		 return tms;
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
		TimeCalculator.controllerLabel = controllerLabel;
	}
	
	
	
	//////    START GAMA    \\\\\\	
 static String getTimeFromTimer(String timer){
		return timer.replaceFirst("t","T");
	}

	
	private static void printToFile(String content, String name) {
		try {
 
			File file = new File(name);
 
			// if file doesnt exists, then create it
			if (!file.exists()) {
				file.createNewFile();
			}
 
			FileWriter fw = new FileWriter(file.getAbsoluteFile());
			BufferedWriter bw = new BufferedWriter(fw);
			bw.write(content);
			bw.close();
 
//			System.out.println("Done");
 
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	
}