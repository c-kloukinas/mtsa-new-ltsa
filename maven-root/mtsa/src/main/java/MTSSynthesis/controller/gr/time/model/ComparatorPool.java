package MTSSynthesis.controller.gr.time.model;

import MTSSynthesis.controller.gr.time.comparator.GamaComparator;

import java.util.*;

public class ComparatorPool<A,S> {

	Map<Integer,GamaComparator<A,S>> comparators;
	Stack<Integer> available;
	public ComparatorPool(int cant, ActivityDefinitions<A> activityDefinitions, ActivityRelations activityRelations) {
		this.comparators = new HashMap<Integer,GamaComparator<A,S>>();

		this.available = new Stack<Integer>();
		while(cant>0){
			this.available.add(--cant);
			this.comparators.put(cant, new GamaComparator<A, S>(activityDefinitions, activityRelations));
		}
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
