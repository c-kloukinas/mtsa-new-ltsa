package ltsa.control.util;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentPropositionalVariable;
import MTSSynthesis.controller.gr.time.model.ActivityRelations;
import MTSSynthesis.controller.gr.time.model.LogicExpression;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.ControllerGoalDefinition;
import ltsa.lts.CompactState;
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
	
	public GRControllerGoal<String> buildControllerGoal(ControllerGoalDefinition goalDef, Collection<CompactState> machines) {
		GRControllerGoal<String> result = new GRControllerGoal<String>();
		result.setPermissive(goalDef.isPermissive());
		this.buildSubGoals(result, goalDef, machines);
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

	private void buildSubGoals(ControllerGoal<String> result, ControllerGoalDefinition goalDef, Collection<CompactState> machines) {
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

		Set<Fluent> guaranteesFluents = new HashSet<>();
		//Convert guarantees to Set<Formula>
		for (ltsa.lts.Symbol guaranteeDefinition : goalDef.getGuaranteeDefinitions()) {
			AssertDefinition def = AssertDefinition.getDefinition(guaranteeDefinition.getName());
			if (def!=null){
				result.addGuarantee(FormulaUtils.adaptFormulaAndCreateFluents(def.getFormula(true), guaranteesFluents));
			} else {
			  PredicateDefinition fdef = PredicateDefinition.get(guaranteeDefinition.getName());
			  if (fdef != null)
			    result.addGuarantee(FormulaUtils.adaptFormulaAndCreateFluents(new FormulaFactory().make
					    (guaranteeDefinition), guaranteesFluents));
			  else
				  //Diagnostics.fatal("Assertion not defined [" + guaranteeDefinition.getName() + "].");
			    Diagnostics.fatal("Fluent/assertion not defined [" + guaranteeDefinition.getName() + "].");
			}
		}

		involvedFluents.addAll(guaranteesFluents);

		Set<Fluent> activityFluents = new HashSet<Fluent>();
		//Convert faults to Set<Formula>
		int previousSize = 0;
		Map<String,Fluent> fluentNames = new HashMap<String,Fluent>();
		for (Symbol activityDefinition : goalDef.getActivityDefinitions()) {
			AssertDefinition def = AssertDefinition.getDefinition(activityDefinition.getName());
			//Defining the activity fluents as an assertion might be useful for cases that are parametric.
			if(def!=null){
				Formula formula = def.getFormula(true);
				Set<Fluent> associatedFluents = new HashSet<>();
				FormulaUtils.adaptFormulaAndCreateFluents(formula, associatedFluents);
				//TODO: Mentira, debería permitir usar un assert para definir varias actividades y que sea más flexible en los ejemplos paramétricos.
				//Creo que me la estoy complicando por no arreglar que en el parser de las activityRelations se pueda definir un fluent con parámetros.
				for (Fluent fluent : associatedFluents) {
					String name = fluent.getName().replace(".", "_");
					activityFluents.add(fluent);
					fluentNames.put(name, fluent);
				}
				previousSize = activityFluents.size();
			}else{
				Set<Fluent> newFluents = new HashSet<>();
				FormulaUtils.adaptFormulaAndCreateFluents(new FormulaFactory().make(activityDefinition), newFluents);
				Fluent newFluent = newFluents.iterator().next();
				fluentNames.put(activityDefinition.getName(), newFluent);
				activityFluents.add(newFluent);
				if(activityFluents.size()!= (++previousSize)){
					Diagnostics.fatal("Fluent not defined [" + activityDefinition.getName() + "].");
				}
			}
		}

		result.addAllActivityFluents(activityFluents);
		involvedFluents.addAll(activityFluents);

		for(LogicExpression exp : goalDef.getActivityRelations()){
			validateActivityNames(exp, fluentNames);
		}


		//In order to allow more instances per activity we should modifiy this safety restriction.
		Vector<CompactState> safetyOneInstanceOfActivity = new Vector<>();
		for(Fluent activityFluent : activityFluents){
			LTS<Long, String> takosan = new LTSImpl<>();
			takosan.addState(0L);
			takosan.addState(1L);
			takosan.addState(-1L);
			takosan.setInitialState(0L);

			for(MTSSynthesis.ar.dc.uba.model.language.Symbol action: activityFluent.getInitiatingActions()){
				String start = String.valueOf(action);
				takosan.addAction(start);
				takosan.addTransition(0L, start, 1L);
				takosan.addTransition(1L, start, -1L);

			}
			for(MTSSynthesis.ar.dc.uba.model.language.Symbol action: activityFluent.getTerminatingActions()) {
				String end = String.valueOf(action);
				takosan.addAction(end);
				takosan.addTransition(0L, end ,0L);
				takosan.addTransition(1L, end, 1L);
			}
			for(Fluent guaranteeFluent: guaranteesFluents){
				for(MTSSynthesis.ar.dc.uba.model.language.Symbol action: guaranteeFluent.getInitiatingActions()){
					String reset = String.valueOf(action);
					takosan.addAction(reset);
					takosan.addTransition(0L, reset, 0L);
					takosan.addTransition(1L, reset, 0L);
				}
			}

			safetyOneInstanceOfActivity.add(MTSToAutomataConverter.getInstance().convert(new MTSAdapter<Long,String>(takosan),"OneInstance"+ activityFluent.getName()));

		}

//		machines.addAll(safetyOneInstanceOfActivity);

		result.addAllFluents(involvedFluents);

		result.addActivityRelations(new ActivityRelations(goalDef.getActivityRelations(),fluentNames));
	}

	private void validateActivityNames(LogicExpression exp, Map<String, Fluent> assertionActivities){
		validateCollectionOfActivityNames(assertionActivities, exp.getLeft());
		validateCollectionOfActivityNames(assertionActivities, exp.getRight());
	}

	private void validateCollectionOfActivityNames(Map<String, Fluent> assertionActivities, Collection<Symbol> collection) {
		Iterator<Symbol> it = collection.iterator();
		while(it.hasNext()){
			Symbol symbol = it.next();
			if(symbol.kind == Symbol.UPPERIDENT && !assertionActivities.containsKey(symbol.getName())){
				Diagnostics.fatal("Activity not defined [" + symbol.getName() + "] in the activity fluents set. " +
						"If you are trying to refer to an activity that was defined using a parametric fluent use the name of the fluent adding '_' between the name of the fluent and the variables." +
						"For instance: assert ASSSERT = FLUENT[5][4] should be named FLUENT_5_4 in the activity relations definition.");
			}
		}
	}

}

