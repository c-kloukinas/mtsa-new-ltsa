package lts;

import java.util.Map.Entry;

import ac.ic.doc.mtstools.model.LTS;

public class NPDDLTranslator extends PDDLTranslator {
	
	
	/** Returns the goal keyword. */
	@Override
	protected String goal() {
		return "strongcyclicgoal";
	}
	
	/** Returns the planner action prefix. */
	@Override
	protected String getActionPrefix() {
		return "do_";
	}
	
	/** Generates the PDDL requirements. */
	@Override
	protected void genRequirements() {}
	
	/** Returns the textual representation of an state. */
	@Override
	protected String state(long i) {
		if (i == -1)
			return "s_e";
		return "s_" + i;
	}
	
	
	/** Returns the textual representation of an action. */
	@Override
	protected String action(String label) {
		return "s_" + label.replaceAll("[.]", "_");
	}
	
	
	/** Returns the textual representation of an LTS. */
	@Override
	protected String machine(Entry<String, LTS<Long, String>> lts) {
		return "s_" + lts.getKey().replaceAll("[(]", "_").replaceAll("[)]", "");
	}

}
