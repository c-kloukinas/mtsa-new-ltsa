package MTSTools.ac.ic.doc.mtstools.model.impl;

import java.util.Collection;
import java.util.Iterator;
import java.util.Set;

public interface EquivalenceClass<State> extends Iterable<State> {

	boolean addState(State state);

	boolean hasState(State state);

	Iterator<State> iterator();

	void addAllStates(Collection<State> classToAdd);

	boolean hasAll(EquivalenceClass<State> equivalenceClassB);
	
	Set<State> getStates();

}