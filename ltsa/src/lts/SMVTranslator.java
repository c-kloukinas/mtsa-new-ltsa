package lts;

import java.util.HashSet;
import java.util.Map.Entry;
import java.util.Set;

import ac.ic.doc.commons.relations.Pair;
import ac.ic.doc.mtstools.model.LTS;

/** This class includes the logic to export a directed control problem to an
 * SMV model as supported by MBP.
 */
public class SMVTranslator extends AbstractTranslator {
	
	/* Name of the status fluent. */
	private final String STATUS          = "\"(status)\"";
	
	/* Status value of an error stage. */
	private final int STATUS_ERROR       = -1;
	
	/* Status value of the idle stage. */
	private final int STATUS_IDLE        = 0;
	
	/* Status value of the busy stage. */
	private final int STATUS_BUSY        = 1;
	
	/* Status value of the goal completed stage. */
	private final int STATUS_COMPLETE    = 2;
	
	/* Name of the non-deterministic choice action that captures
	 * uncontrollable events. */
	private final String ACTION_CHOOSE   = "choose";
	
	/* Name of the default action to avoid letting the environment
	 * to not choose an uncontrollable action. */
	private final String ACTION_DEFAULT  = "default";
	
	/* Name of the macro that signals when at least one uncontrollable
	 * action is enabled. */
	private final String DEF_EVENT       = "\"(@def event)\"";
	
	/* Name of the macro that signals when there is no uncontrollable
	 * action chosen. */
	private final String DEF_NO_INPROGRESS = "\"(@def no inprogress)\"";
	
	/* Name of the macro that keeps the values of all the 'at' fluents
	 * from a stage to the next. */
	private final String DEF_KEEP_AT     = "\"(@def keep at)\"";
	
	/* Name of the macro that resets to 0 all the inprogress fluents. */
	private final String DEF_RESET_INPROGRESS = "\"(@def reset inprogress)\"";
	
	/* Set of atoms (i.e. fluents) in the model. */
	private Set<String> atoms = new HashSet<>();
	
	/* Set of atoms with a set value for the next stage. */
	private Set<String> nexts = new HashSet<>();
	
	/* Set of 'at' atoms in the model. These fluents indicate in which state
	 * it is an LTS at a given point in time. They are mutually exclusive since
	 * an LTS can only be at a state at a time so we can take advantage of this
	 * to create a model more amenable to BDDs. */
	private Set<String> atAtoms = new HashSet<>();
	
	/* Set of 'inprogress" atoms in the model. These fluents indicate which
	 * uncontrollable action was chosen by the environment in a non-deterministic
	 * choice step. */
	private Set<String> inprogressAtoms = new HashSet<>();
	
	
	/** Performs the SMV translation storing the representation in an
	 * internal buffer. This completes the template method
	 * <code>translate</code> of the <code>AbstractTranslator</code>,
	 * which flushes the internal buffer into an output stream. */
	@Override
	protected void doTranslate() {
		atoms.clear();
		atAtoms.clear();
		inprogressAtoms.clear();
		
		add("MODULE main");
		add("DOMAINNAME " + name);
		add("PROBLEMNAME " + goal);
		genIVar();
		genVar();
		genInit();
		genDefs();
		genTrans();
		genGoal();
	}
	
	
	/** Generates the SMV IVAR definitions, containing the actions in the problem. */
	protected void genIVar() {
		open("IVAR");
		open("action: {");
		add(action(ACTION_CHOOSE) + ",");
		add(action(ACTION_DEFAULT) + ",");
		for (String label : alphabet)
			add(action(label) + ",");
		removeLast(",");
		close("};");
		close("");
	}
	
	
	/** Generates the SMV VAR definition, containing the problem fluents. */
	protected void genVar() {
		open("VAR");
		genAtVars();
		genInprogressVars();
		genStatusVars();
		close("");
	}
	
	
	/** Generates the 'At' fluents definition. */
	protected void genAtVars() {
		for (Entry<String, LTS<Long,String>> lts : ltss.entrySet()) {
			add(at(lts) + ":-1.." + (lts.getValue().getStates().size()-1) + ";");
			atoms.add(at(lts));
		}
	}
	
	
	/** Generates the 'inprogress' fluents definition. */
	protected void genInprogressVars() {
		for (String label : uncontrollable) {
			add(inprogress(label) + ":0..1;");
			atoms.add(inprogress(label));
		}
	}
	
	
	/** Generates the 'status' fluent definition. */
	protected void genStatusVars() {
		add(STATUS + ":" + STATUS_ERROR + ".." + STATUS_COMPLETE + ";");
		atoms.add(STATUS);
	}

	
	/** Generates the SMV INIT definition, containing the initialization of fluents. */
	protected void genInit() {
		open("INIT (");
		for (String atom : atoms)
			add(set(atom,0) + " &");
		removeLast("&");
		close(")");
	}
	
	
	/** Generates SMV macros that simplify the problem description. */
	protected void genDefs() {
		open("DEFINE");
		genReadyDefs();
		genEnabledDefs();
		genEventDef();
		genKeepAtDef();
		genNoInprogressDef();
		genResetInprogressDef();
		close("");
	}
	
	
	/** Generates the SMV macros that signal when an action is ready from a
	 *  given LTS. Note that instead of using auxiliary fluents as for PDDL
	 *  (since planners usually do not support disjunctive preconditions)
	 *  for the BDDs is better to use the disjunctive formula instead of
	 *  the auxiliary fluents. */
	protected void genReadyDefs() {
		for (String label : alphabet) {
			for (Entry<String, LTS<Long, String>> lts : ltss.entrySet()) {
				String ready = "";
				for (Long state : lts.getValue().getStates()) {
					for (Pair<String, Long> transition : lts.getValue().getTransitions(state)) {
						if (transition.getFirst().equals(label))
							ready += at(lts, state) + " | ";
					}
				}
				ready = ready.isEmpty() ? "FALSE" : ready.substring(0, ready.length()-3);
				add(ready(label,lts) + ":=(" + ready + ");");
			}
		}
	}
	
	
	/** Generates the SMV macros that signal when an action is globally enabled
	 *  as per synchornization. Note that instead of using auxiliary fluents as
	 *  with PDDL (since planners usually do not support disjunctive
	 *  preconditions) for the BDDs is better to use the conjunctive formula
	 *  instead of the auxiliary fluents. */
	protected void genEnabledDefs() {
		for (String label : alphabet) {
			String enabled = "";
			for (Entry<String, LTS<Long, String>> lts : ltss.entrySet()) {
				if (lts.getValue().getActions().contains(label))
					enabled += ready(label, lts) + " & ";
			}
			if (!enabled.isEmpty()) {
				enabled = enabled.substring(0, enabled.length()-3);
				add(enabled(label) + ":=(" + enabled + ");");
			}
		}
	}
	
	
	/** Generates the SMV macro that signals when an uncontrollable action is
	 *  enabled. Note that instead of using an auxiliary fluent as with PDDL
	 *  (since planners usually do not support disjunctive preconditions)
	 *  for the BDDs is better to use the disjunctive formula. */
	protected void genEventDef() {
		String event = "";
		for (String label : uncontrollable)
			event += enabled(label) + " | ";
		event = event.substring(0, event.length()-3);
		add(DEF_EVENT + ":=(" + event + ");");
	}

	
	/** Generates the SMV macro that keeps the values of the 'at' fluents from a stage to the next. */
	protected void genKeepAtDef() {
		String keepAt = "";
		for (Entry<String, LTS<Long, String>> lts : ltss.entrySet()) {
			keepAt += keep(at(lts)) + " & ";
			atAtoms.add(at(lts));
		}
		keepAt = keepAt.substring(0, keepAt.length()-3);
		add(DEF_KEEP_AT + ":=(" + keepAt + ");");
	}
	
	
	/** Generates the SMV macro that indicates if there is no 'inprogess' fluent set to 1. */
	protected void genNoInprogressDef() {
		String noInprogress = "";
		for (String label : uncontrollable)
			noInprogress += not(inprogress(label)) + " & ";
		noInprogress = noInprogress.isEmpty() ? "TRUE" : noInprogress.substring(0, noInprogress.length()-3);
		add(DEF_NO_INPROGRESS + ":=(" + noInprogress + ");");
	}
	
	
	/** Generates the SMV macro that resets to 0 the values of the 'inprogress' fluents. */
	protected void genResetInprogressDef() {
		String resetInprogress = "";
		for (String label : uncontrollable) {
			resetInprogress += next(inprogress(label),0) + " & ";
			inprogressAtoms.add(inprogress(label));
		}
		resetInprogress = resetInprogress.substring(0, resetInprogress.length()-3);
		add(DEF_RESET_INPROGRESS + ":=(" + resetInprogress + ");");
	}
	
	
	/** Generates the SMV TRANS definition, containing the transition system emerging from the translation. */
	protected void genTrans() {
		open("TRANS (");
		if (!uncontrollable.isEmpty()) {
			genChoice(); add("&");
			genDefault(); add("&");
		}
		int i = alphabet.size();
		for (String label : alphabet) {
			genAction(label);
			if (--i > 0) add("&");
		}
		close(")");
	}
	
	
	/** Generates the SMV "action" that enables the environment to choose a valid uncontrollable action. */
	protected void genChoice() {
		open("(");
		String pre = "(" + status(STATUS_IDLE) + " & " + DEF_EVENT + ")";
		
		add("(action=" + action(ACTION_CHOOSE) + " & " + not(pre) + " -> FALSE) &");
		
		open("((action=" + action(ACTION_CHOOSE) + " & " + pre + ")");
		open("-> (");
		for (String label : uncontrollable)
			add("(" + not(enabled(label)) + " -> " + next(inprogress(label),0) + ") & ");
		add(next(STATUS, STATUS_BUSY) + " &");
		keepAt();
		keepRemaining();
		close(")");
		close(")");
		
		close(")");
	}
	
	
	/** Generates the SMV "action" that captures the case when the environment does not choose an uncontrollable action. */
	protected void genDefault() {
		open("(");
		
		String pre = "(" + status(STATUS_BUSY) + " & " + DEF_NO_INPROGRESS + ")";
		
		add("(action=" + action(ACTION_DEFAULT) + " & " + not(pre) + " -> FALSE) &");
		
		open("((action=" + action(ACTION_DEFAULT) + " & " + pre + ")");
		open("-> (");
		for (String label : uncontrollable)
			add(next(inprogress(label), 1) + " &");
		keepAt();
		keepRemaining();
		close(")");
		close(")");
		
		close(")");
	}
	
	
	/** Generates the SMV "action" related to an actual action label in the original model. */
	protected void genAction(String label) {
		String pre = uncontrollable.contains(label) ?
			enabled(label) + " & " + inprogress(label) :
			enabled(label) + " & " + not(DEF_EVENT);
		pre = "(" + pre + ")";
		
		open("(");
		
		add("(action=" + action(label) + " & " + not(pre) + " -> FALSE) &");
		
		open("((action=" + action(label) + " & " + pre + ")");
		open("-> (");
		if (reach.contains(label))
			add(next(STATUS, STATUS_COMPLETE) + " &");
		else if (avoid.contains(label))
			add(next(STATUS, STATUS_ERROR) + " &");
		else
			add(next(STATUS, STATUS_IDLE) + " &");
		for (Entry<String, LTS<Long, String>> lts : ltss.entrySet()) {
			for (Long s : lts.getValue().getStates()) {
				for (Long t : lts.getValue().getTransitions(s).getImage(label)) {
					add("(" + at(lts,s) + " -> " + next(at(lts),t) + ") &");
				}
			}
		}
		resetInprogress();
		keepRemaining();
		close(")");
		close(")");
		
		close(")");
	}
	
	
	/** Generates the SMV goal definition. */
	protected void genGoal() {
		add("FULL_OBS_STRONG_GOAL (" + status(STATUS_COMPLETE) + ")");
	}
	
	
	/////////////////////////////////////////////////////////////////////////	

	
	/** Returns the SMV formula for the 'at' fluent for a given LTS. */
	protected String at(Entry<String, LTS<Long, String>> lts) {
		return "\"(at " + machine(lts) + ")\"";
	}
	
	
	/** Returns the SMV formula that checks if an LTS is at a given state. */
	protected String at(Entry<String, LTS<Long, String>> lts, Long s) {
		return set(at(lts), s);
	}
	
	
	/** Returns the SMV formula that indicates if an action is enabled. */
	protected String enabled(String label) {
		return "\"(@def enabled " + sanitize(label) + ")\"";
	}
	
	
	/** Returns the SMV formula that indicates if an action is in progress. */
	protected String inprogress(String label) {
		return "\"(inprogress " + sanitize(label) + ")\"";
	}
	
	
	/** Returns the SMV formula that indicates if an action is ready at a given LTS. */
	protected String ready(String label, Entry<String, LTS<Long, String>> lts) {
		return "\"(@def ready " + sanitize(label) + " " + machine(lts) + ")\"";
	}
	
	
	/** Returns the SMV formula that indicates the current status of problem. */
	protected String status(int s) {
		return set(STATUS, s);
	}
	
	
	/** Returns the SMV formula that checks if an atom has a given value. */
	protected String set(String atom, long value) {
		return atom + "=" + value;
	}
	
	
	/** Returns the SMV formula that sets the value of a fluent for the next stage. */
	protected String next(String atom, String value) {
		nexts.add(atom);
		return "next(" + atom + ")=" + value;
	}
	
	
	/** Returns the SMV formula that sets the value of a fluent for the next stage. */
	protected String next(String atom, long value) {
		return next(atom, String.valueOf(value));
	}
	
	
	/** Returns the SMV formula that keeps the current value of a fluent into the next stage. */
	protected String keep(String atom) {
		return "next(" + atom + ")=" + atom;
	}
	
	
	/** Returns the SMV formula that keeps the values of all the fluents that have not been set. */
	protected void keepRemaining() {
		for (String atom : atoms)
			if (!nexts.contains(atom))
				add(keep(atom) + " &");
		removeLast("&");
		nexts.clear();
	}
	
	
	/** Returns the SMV formula that keeps the values of all the at fluents into the next stage. */
	protected void keepAt() {
		add(DEF_KEEP_AT + " &");
		nexts.addAll(atAtoms);
	}
	
	
	/** Returns the SMV formula that resets all the inprogress fluents. */
	protected void resetInprogress() {
		add(DEF_RESET_INPROGRESS + " &");
		nexts.addAll(inprogressAtoms);
	}
	
	
	/** Returns the SMV formula that is the negation of another expression. */
	protected String not(String exp) {
		return "!" + exp;
	}
	
	
	/** Auxiliary function that returns the name of a machine in SMV. */
	protected String machine(Entry<String, LTS<Long, String>> lts) {
		return lts.getKey().replaceAll("[(]", "_").replaceAll("[)]", "");
	}
	
	
	/** Auxiliary function that returns the name of an action in SMV. */	
	protected String action(String label) {
		return "\"(" + sanitize(label) + ")\"";
	}
	
	
	/** Auxiliary function that sanitizes tokens replacing characters unsupported by MBP. */
	protected String sanitize(String s) {
		return s.replaceAll("[.]", "_");
	}
	
	
	/** Auxiliary function that removes the last occurrence of a given
	 *  string in the internal buffer. */
	protected void removeLast(String c) {
		int i = buffer.lastIndexOf(c);
		buffer.delete(i, i+c.length());
	}

	
	/** Auxiliary function that returns a string in quotes. */
	protected String quote(String s) {
		return "\"" + sanitize(s) + "\"";
	}
	
	
}
