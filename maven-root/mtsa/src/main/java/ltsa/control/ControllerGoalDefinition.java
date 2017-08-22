package ltsa.control;

import MTSSynthesis.controller.game.model.SynthesisType;
import MTSSynthesis.controller.gr.time.model.Heuristic;
import MTSSynthesis.controller.gr.time.model.LogicExpression;
import ltsa.lts.Diagnostics;
import ltsa.lts.Symbol;
import org.apache.commons.lang.Validate;

import java.util.ArrayList;
import java.util.Hashtable;
import java.util.LinkedList;
import java.util.List;

public class ControllerGoalDefinition {
	private Symbol name;
	private Symbol controllableActionSet;
	private List<Symbol> safetyDefinitions;
	private List<Symbol> assumeDefinitions;
	private List<Symbol> guaranteeDefinitions;
	private List<Symbol> faultsDefinitions;
	private List<LogicExpression> activityRelations;
	private boolean exceptionHandling;
	private boolean isPermissive;
	private boolean isNonBlocking;
	private Integer lazyness;
	private Heuristic heuristicType;
	private boolean testLatency;
	private Integer maxControllers;
	private Integer maxSchedulers;
	private boolean reachability;
	private List<Symbol> activityDefinitions;
	private SynthesisType synthesisType;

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
		this.activityDefinitions = new ArrayList<Symbol>();
		this.activityRelations = new LinkedList<LogicExpression>();
		this.heuristicType = Heuristic.NONE;
		this.synthesisType = SynthesisType.GR1;
		this.lazyness = 0;
		this.testLatency = false;
		this.maxControllers = 0;
		this.maxSchedulers = 0;
		this.reachability = false;
	}


	public void setActivityRelations(List<LogicExpression> activityRelations) {
		this.activityRelations = activityRelations;
	}

	public List<LogicExpression> getActivityRelations() {
		return activityRelations;
	}

	public Heuristic getHeuristicType() {
		return heuristicType;
	}

	public void setHeuristicType(Heuristic heuristicType) {
		this.heuristicType = heuristicType;
	}

	public void setSynthesisType(SynthesisType synthesisType) {this.synthesisType = synthesisType;}

	public SynthesisType getSynthesisType() {
		return synthesisType;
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

	public List<Symbol> getActivityDefinitions() {
		return activityDefinitions;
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
	
	public boolean addActivityDefinition(Symbol activityDefinition) {
		if (!this.activityDefinitions.add(activityDefinition)) {
			Diagnostics.fatal(
					"Duplicate Activity Fluent : " + activityDefinition.getName(),
					activityDefinition.getName());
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
	
	public void setActivityDefinitions(List<Symbol> activityDefinitions) {
		this.activityDefinitions = activityDefinitions;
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
	
	public static void addDefinition(String name, ControllerGoalDefinition controllerGoalDef) {
		definitions.put(name, controllerGoalDef);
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
	
	public boolean isReachability() {
		return reachability;
	}
	
	public boolean isTestLatency() {
		return testLatency;
	}
	
	public void setTestLatency(boolean testLatency) {
		this.testLatency = testLatency;
	}
	
	public void setMaxControllers(Integer maxControllers) {
		Validate.isTrue(maxControllers > 0,"The number of controllers value must be greater than zero.");
		this.maxControllers = maxControllers;
	}
	
	public void setMaxSchedulers(Integer maxSchedulers) {
		Validate.isTrue(maxSchedulers > 0,"The number of schedulers value must be greater than zero.");
		this.maxSchedulers = maxSchedulers;
	}
	
	public Integer getMaxControllers() {
		return maxControllers;
	}
	
	public Integer getMaxSchedulers() {
		return maxSchedulers;
	}
	
	public void setReachability(boolean reachability) {
		this.reachability = reachability;
	}
}
