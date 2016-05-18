package MTSTools.ac.ic.doc.mtstools.model;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;

public interface RefinementByRelation extends Refinement {
	<S1, S2, A> BinaryRelation<S1, S2> getLargestRelation(MTS<S1, A> m, MTS<S2, A> n);
	<S1, S2, A> boolean isAValidRelation(MTS<S1, A> m, MTS<S2, A> n, BinaryRelation<S1, S2> relation);
}
