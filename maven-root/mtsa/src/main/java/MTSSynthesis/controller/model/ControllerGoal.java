package MTSSynthesis.controller.model;

import java.util.List;
import java.util.Set;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.Formula;

/**
 * DIPI: Needs check. 
 * This interface it's mixed. it allows the user to work with asumes and guarantees
 * while he's working with fluents and formulas. 
 * 
 * @author dipi
 *
 */
//DIPI: rethinks needed. This interface may be similar to game stuff. Faults and assume will not be present for every controller.  
public interface ControllerGoal<Action> {

	boolean addAssume(Formula assume);

	boolean addGuarantee(Formula guarantee);

	boolean addAllFluents(Set<Fluent> involvedFluents);
	
	boolean addAllConcurrencyFluents(Set<Fluent> concurrencyFluents);
	
	Set<Fluent> getConcurrencyFluents();
	
	boolean addAllActivityFluents(Set<Fluent> activityFluents);
	
	Set<Fluent> getActivityFluents();

	Set<Fluent> getFluents();

	Set<Fluent> getFluentsInFaults();

	List<Formula> getFaults();

	List<Formula> getAssumptions();

	List<Formula> getGuarantees();

	Set<Action> getControllableActions();

	void addAllControllableActions(Set<Action> controllableActions);

	void addFault(Formula adaptFormulaAndCreateFluents);

	void addAllFluentsInFaults(Set<Fluent> fluentsInFaults);
	
	void setMarking(Set<Action> marking);

}