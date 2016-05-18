package MTSTools.ac.ic.doc.mtstools.model;

public interface MTSTransition<Event, State> {

	/**
	 * @return the event
	 */
	Event getEvent();

	/**
	 * @param event the event to set
	 */
	void setEvent(Event event);

	/**
	 * @return the stateTo
	 */
	State getStateTo();

	/**
	 * @param stateTo the stateTo to set
	 */
	void setStateTo(State stateTo);

	/**
	 * @return the stateFrom
	 */
	State getStateFrom();

	/**
	 * @param stateFrom the stateFrom to set
	 */
	void setStateFrom(State stateFrom);

}