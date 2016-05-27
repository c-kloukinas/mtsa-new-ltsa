package MTSSynthesis.controller.gr.time.model;

import MTSSynthesis.controller.gr.time.GamaComparator;

import java.util.*;

public class ComparatorPool<A,S> {

	Map<Integer,GamaComparator<A,S>> comparators;
	Stack<Integer> available;
	private String stopwatchName1;
	private String stopwatchName2;
	public ComparatorPool(int cant, ActivityDefinitions<A> activityDefinitions, Set<S> set, String END_TO_END_NAME1, String END_TO_END_NAME2, List<LogicExpression> activityRelations) {
		this.comparators = new HashMap<Integer,GamaComparator<A,S>>();
		this.stopwatchName1 = END_TO_END_NAME1;
		this.stopwatchName2 = END_TO_END_NAME2;
		this.available = new Stack<Integer>();
		while(cant>0){
			this.available.add(--cant);
			this.comparators.put(cant, new GamaComparator<A, S>(activityDefinitions, set, END_TO_END_NAME1,END_TO_END_NAME2, activityRelations));
		}
	}

	public ComparatorPool(int cant, ActivityDefinitions<A> activityDefinitions, Set<S> set, String END_TO_END_NAME1, String END_TO_END_NAME2){
		this(cant, activityDefinitions, set, END_TO_END_NAME1, END_TO_END_NAME2, new LinkedList<LogicExpression>());
	}
	
	public String getStopwatchName1() {
		return stopwatchName1;
	}
	
	public String getStopwatchName2() {
		return stopwatchName2;
	}
	
	public synchronized void releaseComparator(Integer id){
		this.getComparator(id).disposeContext();
		available.add(id);
	}
	
	public synchronized Integer getComparatorId(){
		if(available.size() == 0)
			return null;
		return available.pop();
	}
	
	public GamaComparator<A,S> getComparator(Integer id){
		return comparators.get(id);
	}
	
	public void dispose(){
		for (Integer integer : comparators.keySet()) {
			comparators.get(integer).disposeAll();
		}
	}
	
}
