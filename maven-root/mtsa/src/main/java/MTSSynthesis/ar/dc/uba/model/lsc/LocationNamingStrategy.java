package MTSSynthesis.ar.dc.uba.model.lsc;


/**
 * Strategy for calculating a name for 
 * a location.
 * 
 * @author gsibay
 *
 */
public interface LocationNamingStrategy {

	String calculateName(Interaction interaction);
	String calculateName(ConditionLocation conditionLocation);
}
