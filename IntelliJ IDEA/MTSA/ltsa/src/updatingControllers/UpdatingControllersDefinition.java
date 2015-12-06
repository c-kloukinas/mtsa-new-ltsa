package updatingControllers;

import java.util.ArrayList;
import java.util.Hashtable;

import lts.CompositionExpression;
import lts.Diagnostics;
import lts.Symbol;
import ac.ic.doc.commons.relations.Pair;

public class UpdatingControllersDefinition extends CompositionExpression{
	
	private Symbol name;
	Symbol oldController;
	Symbol oldEnvironment;
	Symbol newEnvironment;
	Symbol newGoal;
	ArrayList<Pair<Symbol, Symbol>> updFluents;
	Boolean debugMode;
	ArrayList<Symbol> checkTrace;
	

	private static Hashtable<String, UpdatingControllersDefinition> definitions = new Hashtable<String, UpdatingControllersDefinition>();

	public final static void init() {
		definitions = new Hashtable<String, UpdatingControllersDefinition>();
	}

	public UpdatingControllersDefinition(Symbol current) {
		this.name = current;
		oldController = new Symbol();
		oldEnvironment = new Symbol();
		newEnvironment = new Symbol();
		newGoal = new Symbol();
		updFluents = new ArrayList<Pair<Symbol, Symbol>>();
		debugMode = false;
		checkTrace = new ArrayList<Symbol>();
		
	}

	public UpdatingControllersDefinition(String name) {
		this(new Symbol(Symbol.UPPERIDENT, name));
	}

	public static void put(UpdatingControllersDefinition ucDefinition) {
		if (definitions.put(ucDefinition.getNameString(), ucDefinition) != null) {
			Diagnostics.fatal("duplicate Updating definition: " + ucDefinition.getName(),
					ucDefinition.getName());
		}
	}

	private Object getName() {
		return name;
	}

	public String getNameString() {
		return name.getName();
	}

	public static UpdatingControllersDefinition getDefinition(Symbol definitionName) {
		if (definitionName == null) {
			throw new IllegalArgumentException("Missing controller goal.");
		}
		UpdatingControllersDefinition definition = definitions.get(definitionName
				.getName());
		if (definition == null) {
			throw new IllegalArgumentException(
					"Controller goal definition not found: " + definitionName);
		}
		return definition;
	}

	
	public void setOldController(ArrayList<Symbol> oldController) {
		this.oldController = oldController.get(0);
	}

	public void setOldEnvironment(ArrayList<Symbol> oldEnvironment) {
		this.oldEnvironment = oldEnvironment.get(0);
	}

	public void setNewEnvironment(ArrayList<Symbol> newEnvironment) {
		this.newEnvironment = newEnvironment.get(0);
	}

	public void setNewGoal(ArrayList<Symbol> newGoal) {
		this.newGoal = newGoal.get(0);
	}

	public void setUpdFluents(ArrayList<Pair<Symbol,Symbol>> updFluents) {
		this.updFluents = updFluents;
	}
	
	public void setDebugMode(){
		debugMode = true;
	}
	
	public void setCheckTrace(ArrayList<Symbol> traceToCheck) {
		checkTrace = traceToCheck;
	}
	
	public Symbol getOldController() {
		return oldController;
	}

	public Symbol getOldEnvironment() {
		return oldEnvironment;
	}

	public Symbol getNewEnvironment() {
		return newEnvironment;
	}

	public Symbol getNewGoal() {
		return newGoal;
	}

	public ArrayList<Pair<Symbol,Symbol>> getUpdFluents() {
		return updFluents;
	}
	
	public Boolean debugModelOn(){
		return debugMode;
	}
	
	public ArrayList<Symbol> getCheckTrace() {
		return checkTrace;
	}
	

}
