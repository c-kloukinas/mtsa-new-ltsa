package ltsa.control.util;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.controller.gr.time.model.ActivityRelations;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import ltsa.control.ControllerGoalDefinition;
import ltsa.lts.Diagnostics;
import ltsa.lts.LabelSet;
import ltsa.lts.Symbol;
import ltsa.lts.chart.util.FormulaUtils;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.lts.ltl.Formula;
import ltsa.lts.ltl.FormulaFactory;
import ltsa.lts.ltl.PredicateDefinition;

import java.util.*;

public class GoalDefToControllerGoal {
	private static GoalDefToControllerGoal instance = new GoalDefToControllerGoal();
	public static GoalDefToControllerGoal getInstance() {return instance;}
	
	public GRControllerGoal<String> buildControllerGoal(ControllerGoalDefinition goalDef) {
		GRControllerGoal<String> result = new GRControllerGoal<String>();
		result.setPermissive(goalDef.isPermissive());
		this.buildSubGoals(result, goalDef);
		result.setNonBlocking(goalDef.isNonBlocking());
		result.setExceptionHandling(goalDef.isExceptionHandling());
		this.buildControllableActionSet(result, goalDef);
		result.setLazyness(goalDef.getLazyness());
		result.setHeuristicType(goalDef.getHeuristicType());
		result.setSynthesisType(goalDef.getSynthesisType());
        result.setReachability(goalDef.isReachability());
        if(goalDef.isTestLatency()){
            result.setTestLatency(goalDef.getMaxSchedulers(), goalDef.getMaxControllers());
        }
		return result;
	}

	@SuppressWarnings("unchecked")
	private void buildControllableActionSet(ControllerGoal<String> goal, ControllerGoalDefinition goalDef) {

		Hashtable<?, ?> constants = LabelSet.getConstants();
		Symbol controllableActionSet = goalDef.getControllableActionSet();
		LabelSet labelSet = (LabelSet) constants.get(controllableActionSet.toString());
		if (labelSet==null) {
			Diagnostics.fatal("Controllable actions set not defined.");
		}
		Vector<String> actions = labelSet.getActions(null);
		goal.addAllControllableActions(new HashSet<String>(actions));
	}

	private void buildSubGoals(ControllerGoal<String> result, ControllerGoalDefinition goalDef) {
		Set<Fluent> involvedFluents = new HashSet<Fluent>();
		
		Set<Fluent> fluentsInFaults = new HashSet<Fluent>();
		//Convert faults to Set<Formula>
		for (Symbol faultDefinition : goalDef.getFaultsDefinitions()) {
			AssertDefinition def = AssertDefinition.getDefinition(faultDefinition.getName());
			if (def!=null){
				result.addFault(FormulaUtils.adaptFormulaAndCreateFluents(def.getFormula(true), fluentsInFaults));
			} else {
				Diagnostics.fatal("Assertion not defined [" + faultDefinition.getName() + "].");
			}
		}
		involvedFluents.addAll(fluentsInFaults);
		result.addAllFluentsInFaults(fluentsInFaults);

		//Convert assumptions to Set<Formula> 
		for (ltsa.lts.Symbol assumeDefinition : goalDef.getAssumeDefinitions()) {
			AssertDefinition def = AssertDefinition.getDefinition(assumeDefinition.getName());
			if (def!=null){
				result.addAssume(FormulaUtils.adaptFormulaAndCreateFluents(def.getFormula(true), involvedFluents));
			} else {
				Diagnostics.fatal("Assertion not defined [" + assumeDefinition.getName() + "].");
			}
		}

		//Convert guarantees to Set<Formula> 
		for (ltsa.lts.Symbol guaranteeDefinition : goalDef.getGuaranteeDefinitions()) {
			AssertDefinition def = AssertDefinition.getDefinition(guaranteeDefinition.getName());
			if (def!=null){
				result.addGuarantee(FormulaUtils.adaptFormulaAndCreateFluents(def.getFormula(true), involvedFluents));
			} else {
			  PredicateDefinition fdef = PredicateDefinition.get(guaranteeDefinition.getName());
			  if (fdef != null)
			    result.addGuarantee(FormulaUtils.adaptFormulaAndCreateFluents(new FormulaFactory().make
					    (guaranteeDefinition), involvedFluents));
			  else
				  //Diagnostics.fatal("Assertion not defined [" + guaranteeDefinition.getName() + "].");
			    Diagnostics.fatal("Fluent/assertion not defined [" + guaranteeDefinition.getName() + "].");
			}
		}

		Set<Fluent> activityFluents = new HashSet<Fluent>();
		//Convert faults to Set<Formula>
		int previousSize = 0;
		Map<Symbol,Fluent> assertionActivities = new HashMap<Symbol,Fluent>();
		for (Symbol activityDefinition : goalDef.getActivityDefinitions()) {
			AssertDefinition def = AssertDefinition.getDefinition(activityDefinition.getName());
			//Defining the activity fluents as an assertion might be useful for cases that are parametric.
			if(def!=null){
				Formula formula = def.getFormula(true);
				Set<Fluent> associatedFluents = new HashSet<>();
				FormulaUtils.adaptFormulaAndCreateFluents(formula, associatedFluents);
				//TODO: Mentira, debería permitir usar un assert para definir varias actividades y que sea más flexible en los ejemplos paramétricos.
				//Creo que me la estoy complicando por no arreglar que en el parser de las activityRelations se pueda definir un fluent con parámetros.
				if(associatedFluents.size()!=1){
					throw new RuntimeException("Assertion can be used as a way to refer to parametric fluents. It must be associated to only one fluent.");
				}
				for(Fluent associatFluent: associatedFluents){
					activityFluents.add(associatFluent);
					assertionActivities.put(activityDefinition,associatFluent);
				}
				previousSize = activityFluents.size();
			}else{
				FormulaUtils.adaptFormulaAndCreateFluents(new FormulaFactory().make(activityDefinition), activityFluents);
				if(activityFluents.size()!= (++previousSize)){
					Diagnostics.fatal("Fluent not defined [" + activityDefinition.getName() + "].");
				}
			}
		}
		result.addAllActivityFluents(activityFluents);
		involvedFluents.addAll(activityFluents);

		result.addAllFluents(involvedFluents);

		result.addActivityRelations(new ActivityRelations(goalDef.getActivityRelations(),assertionActivities));
	}
}