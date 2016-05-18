package MTSTools.ac.ic.doc.mtstools.model;


public interface Refinement {
	<S1, S2, A> boolean isARefinement(MTS<S1, A> m, MTS<S2, A> n);
}
 