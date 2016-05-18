package MTSTools.ac.ic.doc.commons.relations;

import java.util.Set;

public interface BinaryRelation<E1, E2> extends Set<Pair<E1,E2>>{

	boolean addPair(Pair<E1, E2> pair);

	boolean addPair(E1 first, E2 second);
	
	boolean removePair(Pair<E1, E2> pair);
	
	boolean removePair(E1 first, E2 second);

	Set<E2> getImage(E1 first);
	
}

