package control;

import lts.Diagnostics;
import lts.Symbol;
import org.apache.commons.lang.Validate;

import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;

public class ControllerGoalDefinition {
	private Symbol name;
	private Symbol controllableActionSet;
	private List<Symbol> safetyDefinitions;
	private List<Symbol> assumeDefinitions;
	private List<Symbol> guaranteeDefinitions;
	private List<Symbol> faultsDefinitions;
	private boolean exceptionHandling;
	private boolean isPermissive;
	private boolean isNonBlocking;
	private Integer lazyness;
	private boolean nonTransient;
	private List<Symbol> concurrencyDefinitions;

	public boolean isNonBlocking() {
		return isNonBlocking;
	}

	public void setNonBlocking(boolean isNonBlocking) {
		this.isNonBlocking = isNonBlocking;
	}

	private static Hashtable<String, ControllerGoalDefinition> definitions = new Hashtable<String, ControllerGoalDefinition>();

	public final static void init() {
		definitions = new Hashtable<String, ControllerGoalDefinition>();
	}

	public ControllerGoalDefinition(Symbol current) {
		this.name = current;
		this.safetyDefinitions = new ArrayList<Symbol>();
		this.assumeDefinitions = new ArrayList<Symbol>();
		this.guaranteeDefinitions = new ArrayList<Symbol>();
		this.faultsDefinitions = new ArrayList<Symbol>();
		this.isPermissive = false;
		this.concurrencyDefinitions = new ArrayList<Symbol>();
		this.lazyness = 0;
		this.nonTransient = false;
	}

	public ControllerGoalDefinition(String name) {
		this(new Symbol(Symbol.UPPERIDENT, name));
	}

	public static void put(ControllerGoalDefinition goal) {
		if (definitions.put(goal.getNameString(), goal) != null) {
			Diagnostics.fatal("duplicate Goal definition: " + goal.getName(),
					goal.getName());
		}
	}

	public static ControllerGoalDefinition getDefinition(Symbol definitionName) {
		if (definitionName == null) {
			throw new IllegalArgumentException("Missing controller goal.");
		}
		ControllerGoalDefinition definition = definitions.get(definitionName
				.getName());
		if (definition == null) {
			throw new IllegalArgumentException(
					"Controller goal definition not found: " + definitionName);
		}
		return definition;
	}

	public List<Symbol> getGuaranteeDefinitions() {
		return guaranteeDefinitions;
	}
	
	public List<Symbol> getConcurrencyDefinitions() {
		return concurrencyDefinitions;
	}

	public List<Symbol> getFaultsDefinitions() {
		return faultsDefinitions;
	}

	public List<Symbol> getSafetyDefinitions() {
		return safetyDefinitions;
	}

	public boolean addGuaranteeDefinition(Symbol guaranteeDefinition) {
		if (!this.guaranteeDefinitions.add(guaranteeDefinition)) {
			Diagnostics.fatal(
					"Duplicate Guarantee : " + guaranteeDefinition.getName(),
					guaranteeDefinition.getName());
			return false;
		} else {
			return true;
		}
	}
	
	public boolean addConcurrencyDefinition(Symbol concurrencyDefinition) {
		if (!this.concurrencyDefinitions.add(concurrencyDefinition)) {
			Diagnostics.fatal(
					"Duplicate Concurrency Fluent : " + concurrencyDefinition.getName(),
					concurrencyDefinition.getName());
			return false;
		} else {
			return true;
		}
	}


	public boolean addFaultDefinition(Symbol faultDefinition) {
		if (!this.faultsDefinitions.add(faultDefinition)) {
			Diagnostics.fatal("Duplicate Fault : " + faultDefinition.getName(),
					faultDefinition.getName());
			return false;
		} else {
			return true;
		}
	}

	public boolean addAssumeDefinition(Symbol assumeDefinition) {
		if (!this.assumeDefinitions.add(assumeDefinition)) {
			Diagnostics.fatal(
					"Duplicate Assumption : " + assumeDefinition.getName(),
					assumeDefinition.getName());
			return false;
		} else {
			return true;
		}
	}

	public boolean addSafetyDefinition(Symbol safetyDefinition) {
		if (!this.safetyDefinitions.add(safetyDefinition)) {
			Diagnostics.fatal("duplicate Safety requirement: "
					+ safetyDefinition.getName(), safetyDefinition.getName());
			return false;
		} else {
			return true;
		}
	}

	public List<Symbol> getAssumeDefinitions() {
		return assumeDefinitions;
	}

	public Symbol getName() {
		return this.name;
	}

	public String getNameString() {
		return name.getName();
	}

	public void setSafetyDefinitions(List<Symbol> safetyDefinitions) {
		this.safetyDefinitions = safetyDefinitions;
	}

	public void setAssumeDefinitions(List<Symbol> assumeDefinitions) {
		this.assumeDefinitions = assumeDefinitions;
	}

	public void setGuaranteeDefinitions(List<Symbol> guaranteeDefinitions) {
		this.guaranteeDefinitions = guaranteeDefinitions;
	}
	
	public void setConcurrencyDefinitions(List<Symbol> concurrencyDefinitions) {
		this.concurrencyDefinitions = concurrencyDefinitions;
	}

	public Symbol getControllableActionSet() {
		return controllableActionSet;
	}

	public void setControllableActionSet(Symbol controllable) {
		this.controllableActionSet = controllable;
	}

	public void setFaultsDefinitions(List<Symbol> faultsDefinitions) {
		this.faultsDefinitions = faultsDefinitions;
	}

	public void setPermissive() {
		this.isPermissive = true;
	}

	public boolean isPermissive() {
		return isPermissive;
	}

	public boolean isExceptionHandling() {
		return exceptionHandling;
	}

	public void setExceptionHandling(boolean exceptionHandling) {
		this.exceptionHandling = exceptionHandling;
	}
	
	public static Hashtable<String, ControllerGoalDefinition> getDefinitions() {
		return definitions;
	}
	
	public static void setDefinitions(
			Hashtable<String, ControllerGoalDefinition> definitions) {
		ControllerGoalDefinition.definitions = definitions;
	}
	
	public void setLazyness(Integer lazyness) {
		Validate.isTrue(lazyness >= 0,"Lazyness value must be greater than zero. Where zero means no lazyness.");
		this.lazyness = lazyness;
	}
	
	public Integer getLazyness() {
		return lazyness;
	}
	
	public boolean isNonTransient() {
		return nonTransient;
	}
	
	public void setNonTransient(boolean nonTransient) {
		this.nonTransient = nonTransient;
	}
}
