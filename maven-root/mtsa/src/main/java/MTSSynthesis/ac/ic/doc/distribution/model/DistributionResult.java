package MTSSynthesis.ac.ic.doc.distribution.model;

import java.util.List;
import java.util.Set;

import MTSTools.ac.ic.doc.mtstools.model.MTS;

/**
 * @author gsibay
 *
 */
public interface DistributionResult<S,A> {

	MTS<S,A> getMonolithicModel();

	List<DistributionFeedbackItem> getFeedback();
	void addFeedbackItem(DistributionFeedbackItem item);
	
	boolean isDistributable();
	
	void setDistributable(boolean isDistributable);
	
	/**
	 * Gets the calculated component for the alphabet.
	 * The component is valid only if the monolithic model is distributable
	 *   
	 * @return
	 */
	MTS<Set<S>, A> getComponent(Set<A> alphabet);
	
	/**
	 * Sets the component for the alphabet
	 * @param alphabet
	 * @param distributedComponent
	 */
	void setComponent(Set<A> alphabet, MTS<Set<S>, A> distributedComponent);
	
	
}
