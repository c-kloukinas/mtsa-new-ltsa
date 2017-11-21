package ltsa.lts;

import java.util.Set;
import java.util.Vector;
import java.util.logging.Logger;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import ltsa.control.ControllerGoalDefinition;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.lts.ltl.FormulaSyntax;
import ltsa.lts.ltl.PredicateDefinition;
import ltsa.updatingControllers.UpdateConstants;
import ltsa.updatingControllers.synthesis.UpdatingControllersUtils;

public class UpdatingControllersGoalsMaker {

	static Logger logger = Logger.getLogger(Logger.GLOBAL_LOGGER_NAME);

	/**
	 * Saves each old safety goals as [](!StopOldSpec -> OLD)
	 *
	 * @param formulaName
	 * @param cgd
	 */
	public static void addOldGoals(Symbol formulaName, ControllerGoalDefinition cgd) {
		// getting elements that I need to build the formula
		Symbol always = new Symbol(Symbol.ALWAYS);
		Symbol arrow = new Symbol(Symbol.ARROW);
		Symbol not = new Symbol(Symbol.PLING);
		ActionName stopOldSpecActionName = new ActionName(new Symbol(Symbol.UPPERIDENT, UpdateConstants.STOP_OLD_SPEC_FLUENT_NAME));
		FormulaSyntax stopOldSpecFormula = FormulaSyntax.make(stopOldSpecActionName);
		FormulaSyntax dontDo = FormulaSyntax.make(null, not, stopOldSpecFormula);
		FormulaSyntax originalFormula = obtainFormula(formulaName);
		// building formula
		FormulaSyntax finalFormula = FormulaSyntax.make(dontDo, arrow, originalFormula);
		FormulaSyntax finalFinalFormula = FormulaSyntax.make(null, always, finalFormula);
		// saving formula
		addFormula(cgd, formulaName.toString(), finalFinalFormula, UpdateConstants.OLD_SUFFIX);
		
	}

	/**
	 * Saves each new safety goals as [](StartNewSpec -> NEW)
	 *
	 * @param formulaName
	 * @param cgd
	 */
	public static void addImplyUpdatingGoal(Symbol formulaName, ControllerGoalDefinition cgd) {
		// getting elements that I need to build the formula
		Symbol always = new Symbol(Symbol.ALWAYS);
		Symbol arrow = new Symbol(Symbol.ARROW);
		ActionName startNewSpecActionName = new ActionName(new Symbol(Symbol.UPPERIDENT, UpdateConstants.START_NEW_SPEC_FLUENT_NAME));
		FormulaSyntax startNewSpecFormula = FormulaSyntax.make(startNewSpecActionName);
		FormulaSyntax originalFormula = obtainFormula(formulaName);
		// building formula
		FormulaSyntax finalFormula = FormulaSyntax.make(startNewSpecFormula, arrow, originalFormula);
		FormulaSyntax finalFinalFormula = FormulaSyntax.make(null, always, finalFormula);
		// saving formula
		addFormula(cgd, formulaName.toString(), finalFinalFormula, UpdateConstants.NEW_SUFFIX);
	}

	/**
	 * @param formulaName
	 * @return
	 */
	private static FormulaSyntax obtainFormula(Symbol formulaName) {
		//TODO: Also consider that instead of a formula we could get a machine / lts
		AssertDefinition def = AssertDefinition.getConstraint(formulaName.getName());
		if (def == null) {
			throw new RuntimeException("ltl_property " + formulaName + " not found");
		}
		return def.getLTLFormula().removeLeftTemporalOperators();
	}

	private static void addFormula(ControllerGoalDefinition cgd, String name, FormulaSyntax formula, String suffix) {
		Symbol finalFormulaName = new Symbol(Symbol.UPPERIDENT, name + suffix);
		if (AssertDefinition.getConstraint(finalFormulaName.toString()) == null) {
			//TODO display a warning about possible duplicate property
			AssertDefinition.put(finalFormulaName, formula, null, null, null, true, false);
		}
		cgd.addSafetyDefinition(finalFormulaName);
	}

	public static void addUpdateFluents() {
		for (Fluent fluent : UpdatingControllersUtils.UPDATE_FLUENTS) {
			Symbol fluentName = new Symbol(Symbol.UPPERIDENT, fluent.getName());
			if (notDefinedByUser(fluentName)) {
				ActionSet initActions = getActionSet(fluent.getInitiatingActions());
				ActionSet terminatingActions = getActionSet(fluent.getTerminatingActions());
				PredicateDefinition.put(fluentName, null, initActions, terminatingActions, null);
			} else {
				logger.info(String.format("Not adding Fluent definition for %s as the user has defined it "
						+ "(or, if you're doing Graph Update, this Fluent may have been added by a previous iteration).", fluentName));
			}
		}
	}

	private static boolean notDefinedByUser(Symbol nameSymbol) {
		return !PredicateDefinition.contains(nameSymbol);
	}

	private static ActionSet getActionSet(Set<MTSSynthesis.ar.dc.uba.model.language.Symbol> initiatingActions) {
		Vector<ActionLabels> vector = new Vector();
		for (MTSSynthesis.ar.dc.uba.model.language.Symbol initiatingAction : initiatingActions) {
			ActionName actionName = new ActionName(new Symbol(Symbol.IDENTIFIER, ((SingleSymbol) initiatingAction).strSymbol));
			vector.add(actionName);
		}
		LabelSet labelSet = new LabelSet(vector);
		return new ActionSet(labelSet);
	}

}