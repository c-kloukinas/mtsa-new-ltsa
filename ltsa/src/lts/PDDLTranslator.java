package lts;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.Vector;

import ac.ic.doc.commons.relations.BinaryRelation;
import ac.ic.doc.commons.relations.Pair;
import ac.ic.doc.mtstools.model.LTS;
import ac.ic.doc.mtstools.model.MTS.TransitionType;
import ac.ic.doc.mtstools.model.impl.LTSAdapter;
import ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import control.ControllerGoalDefinition;


/** This class includes the logic to export an directed control problem to a PDDL mode. */
public class PDDLTranslator {

	
	/* LTSs that conform the composed environment. */
	private Map<String, LTS<Long, String>> ltss = new HashMap<>();
	
	/* Control problem alphabet. */
	private Set<String> alphabet = new HashSet<>();
	
	/* Uncontrollable actions. */
	private Set<String> uncontrollable = new HashSet<>();
	
	/* Co-safety goal actions. */
	private Set<String> reach = new HashSet<>();
	
	/* Safety goal actions. */
	private Set<String> avoid = new HashSet<>();
	
	/* Internal StringBuilder with the pddl output. */
	private StringBuilder pddl = new StringBuilder();
	
	/* Name of the environment, used as domain name for the pddl model. */
	private String name;
	
	/* Name of the control problem, used as problem name for the pddl model. */
	private String goalName;
	
	/* Internal indentation string for pretty printing. */
	private String indent = "";
	

	/** Sends the PDDL representation of the given CompositeState to an output stream. */
	public void translate(CompositeState composite, PrintStream output) {
		name = composite.getName();
		CompositionExpression ce = LTSCompiler.getComposite(name);
		List<CompactState> machines = new ArrayList<>(ce.compiledProcesses.values());
		ControllerGoalDefinition goal = ControllerGoalDefinition.getDefinition(ce.goal);
		Vector<String> controllableActions = goal.getControllableActionSet();
		addAll(reach, goal.getReachDefinitions());
		addAll(avoid, goal.getAvoidDefinitions());
		for (CompactState machine : machines) {
			ltss.put(machine.getName(), new LTSAdapter<Long, String>(
				AutomataToMTSConverter.getInstance().convert(machine), TransitionType.REQUIRED));
			for (String label : machine.getAlphabet())
				if (validAction(label))
					alphabet.add(label);
		}
		if (controllableActions != null) { // when no controllable actions are declared assume everything controllable
			Set<String> controllable = new HashSet<>(controllableActions);
			for (String action : alphabet)
				if (!controllable.contains(action))
					uncontrollable.add(action);
		}
		goalName = goal.getNameString();
		
		genDomainDefinition();
		genProblemDefinition();
		
		output.print(pddl.toString());
	}
	
	
	/** Adds all elements from the data collection into the set (or nothing if data is null). */
	private void addAll(Set<String> set, Collection<String> data) {
		if (data != null)
			set.addAll(data);
	}
	
	
	/** Generates the PDDL domain definition. */
	private void genDomainDefinition() {
		open("(define");
		add("(domain " + name + ")");
		genRequirements();
		genTypes();
		genConstants();
		genPredicates();
		genReset();
		genSet();
		genSynch();
		if (!uncontrollable.isEmpty()) { // if there are uncontrollable action add the environment's non-deterministic choice
			genChoice();
			genDefault();
		}
		genActions();
		close(")");
	}
	
	
	/** Generates the PDDL problem definition. */
	private void genProblemDefinition() {
		newLine();
		open("(define");
		
		add("(problem " + goalName + ")");
		
		add("(:domain " + name + ")");
		
		open("(:init");
		for (Entry<String, LTS<Long, String>> lts : ltss.entrySet())
			add("(at " + state(lts.getValue().getInitialState()) + " " + machine(lts) + ")");
		close(")");
		
		open("(:goal");
		open("(and");
		add("(status complete)");
		add("(not (status error))");
		close(")");
		close(")");
		
		close(")");
	}
	
	
	/** Generates the PDDL requirements. */
	private void genRequirements() {
		newLine();
		open("(:requirements");
		add(":typing");
		add(":non-deterministic");
		add(":conditional-effects");
		close(")");
	}
	
	
	/** Generates the PDDL types required to model the control problem. */
	private void genTypes() {
		newLine();
		open("(:types");
		add("LTS");
		add("State");
		add("Label");
		add("Step");
		close(")");
	}
	
	
	/** Generates the PDDL constants required to model the control problem. */
	private void genConstants() {
		newLine();
		open("(:constants");
		genLTSs();
		genStates();
		genLabels();
		genStatus();
		close(")");
	}
	
	
	/** Generates the LTS constants. */
	private void genLTSs() {
		for (Entry<String, LTS<Long, String>> lts : ltss.entrySet()) {
			pddl.append(machine(lts));
			pddl.append(" ");
		}
		add("- LTS");
	}
	
	
	/** Generates the States constants. */
	private void genStates() {
		int maxstates = 0;
		int i = 0;
		for (LTS<Long, String> lts : ltss.values()) {
			int numstates = lts.getStates().size();
			if (lts.getStates().contains((long)-1)) {
				i = -1;
				--numstates;
			}
			maxstates = Math.max(maxstates, numstates);
		}
		for (; i < maxstates; ++i) {
			pddl.append(state(i));
			pddl.append(" ");
		}
		add("- State");
	}
	
	
	/** Generates the Labels constants. */
	private void genLabels() {
		for (String label : alphabet) {
			pddl.append(action(label));
			pddl.append(" ");
		}
		add("- Label");
	}
	
	
	/** Generates the Status constants. */
	private void genStatus() {
		add("setup idle busy event complete error - Step");
	}
	
	
	/** Generates the PDDL predicates required to model the control problem. */
	private void genPredicates() {
		newLine();
		open("(:predicates");
		add("(at ?s - State ?m - LTS)");
		add("(ready ?a - Label ?m - LTS)");
		add("(enabled ?a - Label)");
		add("(inprogress ?a - Label)");
		add("(status ?c - Step)");
		close(")");
	}
	
	
	/** Generates the reset action, which clears the ready and enabled fluents. */
	private void genReset() {
		newLine();
		open("(:action reset");
		
		open(":precondition");
		open("(and");
		add("(not (status setup))");
		add("(not (status idle))");
		add("(not (status busy))");
		// add("(not (status error))"); // avoid unnecesary deadlocks
		close(")");
		close("");
		
		open(":effect");
		open("(and");
		add("(status setup)");
		add("(not (status event))");
		for (String label : alphabet)
			add("(not (enabled " + action(label) + "))");
		for (Entry<String, LTS<Long, String>> lts : ltss.entrySet()) {
			for (String label : lts.getValue().getActions())
				if (validAction(label))
					add("(not (ready " + action(label) + " " + machine(lts) + "))");
		}
		close(")");
		close("");
		
		close(")");
	}
	
	
	/** Generates the set action, which sets the ready fluents from the at fluents. */
	private void genSet() {
		newLine();
		open("(:action set");
		
		open(":precondition");
		open("(and");
		add("(status setup)");
		add("(not (status busy))");
		close(")");
		close("");
		
		open(":effect");
		open("(and");
		add("(status busy)");
		for (Entry<String, LTS<Long, String>> lts : ltss.entrySet()) {
			for (Long s :lts.getValue().getStates()) {
				if (!lts.getValue().getTransitions(s).isEmpty()) { // for each transition s -l-> t available from the source state s set the label l as ready
					BinaryRelation<String, Long> transitions = lts.getValue().getTransitions(s);
					open("(when (at " + state(s) + " " + machine(lts) + ")");
					if (transitions.size() != 1)
						open("(and");
					for (Pair<String, Long> t : transitions)
						add("(ready " + action(t.getFirst()) + " " + machine(lts) + ")");
					if (transitions.size() != 1)
					close(")");
					close(")");
				}
			}
		}
		close(")");
		close("");
		close(")");
	}
	
	
	/** Generates the synch action, which sets the enabled fluents from the ready fluents. */
	private void genSynch() {
		newLine();
		open("(:action synch");
		
		open(":precondition");
		open("(and");
		add("(status setup)");
		add("(status busy)");
		close(")");
		close("");
		
		open(":effect");
		open("(and");
		add("(not (status setup))");
		add("(not (status busy))");
		add("(status idle)");
		for (String label : alphabet) {
			open("(when");
			open("(and");
			for (Entry<String, LTS<Long, String>> lts : ltss.entrySet())
				if (lts.getValue().getActions().contains(label)) // every machine with the label in its alphabet must be ready in order to enable the action
					add("(ready " + action(label) + " " + machine(lts) + ")");
			close(")");
			if (uncontrollable.contains(label)) { // if an uncontrollable action is enabled deal with events
				open("(and");
				add("(enabled " + action(label) + ")");
				add("(status event)");
				if (avoid.contains(label)) // enabling an uncontrollable avoid action is an error already
					add("(status error)");
				close(")");
			} else { // controllable
				add("(enabled " + action(label) + ")");
			}
			
			close(")");
		}
		close(")");
		close("");
		
		close(")");
	}
	
	
	/** Generates the choice action, which non-deterministically chooses an uncontrollable action. */
	private void genChoice() {
		newLine();
		open("(:action choose");
		
		open(":precondition");
		open("(and");
		add("(status idle)");
		add("(status event)");
		close(")");
		close("");
		
		open(":effect");
		open("(and");
		add("(not (status idle))");
		add("(status busy)");
		open("(oneof");
		for (String label : uncontrollable)
			add("(when (enabled " + action(label) + ") (inprogress " + action(label) + "))");
		close(")");
		close(")");
		close("");
		
		close(")");
	}
	
	
	/** Generates the default action, which allows the planner to choose an
	 *  enabled uncontrollable action after a non-deterministic selection step
	 *  selected an invalid action. */
	private void genDefault() {
		newLine();
		open("(:action default");
		
		open(":precondition");
		open("(and");
		add("(not (status setup))");
		add("(status busy)");
		for (String label : uncontrollable)
			add("(not (inprogress " + action(label) + "))");
		close(")");
		close("");
		
		open(":effect");
		open("(and");
		for (String label : uncontrollable)
			add("(when (enabled " + action(label) + ") (inprogress " + action(label) + "))");
		close(")");
		close("");
		
		close(")");
	}
	
	
	/** For each action in the alphabet generates a PDDL action that updates
	 *  the LTSs local states. */
	private void genActions() {
		for (String label : alphabet) {
			newLine();
			open("(:action do" + action(label));
			
			open(":precondition");
			open("(and");
			if (uncontrollable.contains(label)) {
				add("(status busy)");
				add("(inprogress " + action(label) + ")");
			} else {
				add("(status idle)");
				add("(not (status event))");
				add("(enabled " + action(label) + ")");
			}
			close(")");
			close("");
			
			open(":effect");
			open("(and");
			if (uncontrollable.contains(label)) {
				add("(not (status busy))");
				//add("(not (inprogress " + action(label) + "))"); // ?
			} else {
				add("(not (status idle))");
			}
			if (reach.contains(label))
				add("(status complete)");
			if (avoid.contains(label))
				add("(status error)");
			for (Entry<String, LTS<Long, String>> lts : ltss.entrySet()) {
				for (Long s : lts.getValue().getStates()) {
					for (Long t : lts.getValue().getTransitions(s).getImage(label)) {
						if (!s.equals(t)) {
							open("(when (at " + state(s) + " " + machine(lts) + ")");
							add("(and (not (at " + state(s) + " " + machine(lts) + ")) (at " + state(t) + " " + machine(lts) + "))");
							close(")");
						}
					}
				}
			}
			close(")");
			close("");
			
			close(")");
		}
	}
	
	
	/** Opens an indented PDDL block. */
	private void open(String block) {
		incIndent();
		pddl.append(block);
		newLine();
	}
	
	
	/** Closes an indented PDDL block. */
	private void close(String p) {
		decIndent();
		pddl.delete(pddl.length()-2, pddl.length());
		if (!p.isEmpty())
			add(p);
	}
	
	
	/** Adds a PDDL line to an indented block. */
	private void add(String line) {
		pddl.append(line);
		newLine();
	}
	
	
	/** Increases the indentation depth for the next lines. */
	private void incIndent() {
		indent += "  ";
	}
	
	
	/** Decreases the indentation depth for the next lines. */
	private void decIndent() {
		indent = indent.substring(2);
	}
	
	
	/** Flushes a new line into the PDDL. */
	private void newLine() {
		pddl.append("\n");
		pddl.append(indent);
	}
	
	
	/** Returns the PDDL textual representation of an state. */
	private String state(long i) {
		return "$" + i;
	}
	
	
	/** Returns the PDDL textual representation of an action. */
	private String action(String label) {
		return "$" + label.replaceAll("[.]", "-");
	}
	
	
	/** Returns the PDDL textual representation of an LTS. */
	private String machine(Entry<String, LTS<Long, String>> lts) {
		return "$" + lts.getKey().replaceAll("[(]", "-").replaceAll("[)]", "");
	}
	
	
	/** Indicates whether an action is valid for translation purposes. */
	private boolean validAction(String label) {
		return !label.equals("tau") && !label.endsWith("?");
	}
	
}



//private List<CompactState> collectMachines(CompositeState composite) {
//	List<CompactState> machines = new ArrayList<>();
//	CompositionExpression ce = LTSCompiler.getComposite(composite.getName());
//	List<String> nodes = new ArrayList<>();
//	List<String> leaves = new ArrayList<>();
//	Set<String> processed = new HashSet<>();
//	nodes.add(name);
//	processed.addAll(nodes);
//	while (!nodes.isEmpty()) {
//		name = nodes.remove(0);
//		ce = LTSCompiler.getComposite(name);
//		if (ce != null) {
//			for (String component : (Set<String>)ce.getComposites().keySet()) {
//				if (!processed.add(component)) {
//					nodes.add(component);
//				}
//			}
//		} else {
//			leaves.add(name);
//		}
//	}
//	for (String leaf : leaves)
//		machines.add(compiled.get(leaf));
//}