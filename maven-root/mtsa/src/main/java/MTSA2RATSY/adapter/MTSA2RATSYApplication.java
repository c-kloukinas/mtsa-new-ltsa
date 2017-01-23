package MTSA2RATSY.adapter;


public class MTSA2RATSYApplication {
	
	protected static MTSA2RATSYAdapter adapter;

	protected static void runHeavyDiagnoses(){
		singleDiagnosis("./src/test/java/RATSY2MTSA/tv_controller.lts", "CONTROLLER", "SPEC");
		
		/*
		singleDiagnosis("./src/test/java/RATSY2MTSA/gsExamples/mutex_unrealizable.lts", "C", "G1");
		singleDiagnosis("./src/test/java/RATSY2MTSA/gsExamples/fec_simplified_defective.lts", "C", "G1");
		*/
	}
	
	protected static void runHeavyDiagnoses(boolean useProperFragments, boolean useAutomatonDebugger, boolean useDDOnly){
	/*
		adapter.runCompleteTranslation("src/test/java/RATSY2MTSA/tv_controller.lts", "CONTROLLER", "SPEC"
				,true, "src/test/java/RATSY2MTSA/heavy/tv_controller.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		adapter.runCompleteTranslation("src/test/java/RATSY2MTSA/tv_controller_partial_obs.lts", "CONTROLLER", "SPEC"
				,true, "src/test/java/RATSY2MTSA/heavy/tv_controller_partial_obs.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		adapter.runCompleteTranslation("src/test/java/RATSY2MTSA/tv_controller_partial_obs_2.lts", "CONTROLLER", "SPEC"
				,true, "src/test/java/RATSY2MTSA/heavy/tv_controller_partial_obs_2.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		adapter.runCompleteTranslation("./src/test/java/RATSY2MTSA/philosophers_dani_ciolek.lts", "Controller", "Goal"
				,true, "./src/test/java/RATSY2MTSA/heavy/philosophers_dani_ciolek.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		adapter.runCompleteTranslation("./src/test/java/RATSY2MTSA/robot_dipi.lts", "C", "Goal"
				,true, "./src/test/java/RATSY2MTSA/heavy/robot_dipi.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);		
		
		adapter.runCompleteTranslation("./src/test/java/RATSY2MTSA/counterplay_tea.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/heavy/counterplay_tea.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		*/
	}
	
	protected static void runLightDiagnoses(){
		fullDiagnosis("./src/test/java/RATSY2MTSA/several_conflicts_vic.lts", "C", "G1");
		fullDiagnosis("./src/test/java/RATSY2MTSA/flood.lts", "C", "G1");
		fullDiagnosis("./src/test/java/RATSY2MTSA/motivating_example.lts", "C", "G1");
		fullDiagnosis("./src/test/java/RATSY2MTSA/flood_no_g.lts", "C", "G1");
		fullDiagnosis("./src/test/java/RATSY2MTSA/no_flood_no_g.lts", "C", "G1");
		fullDiagnosis("./src/test/java/RATSY2MTSA/simple.lts", "C", "G1");
		fullDiagnosis("./src/test/java/RATSY2MTSA/more_simple.lts", "C", "G1");
		fullDiagnosis("./src/test/java/RATSY2MTSA/t_strong_fairness.lts", "C", "G1");
		fullDiagnosis("./src/test/java/RATSY2MTSA/t_strong_fairness.b.lts", "C", "G1");
		
	}
	
	protected static void runLightDiagnoses(boolean useProperFragments, boolean useAutomatonDebugger, boolean useDDOnly){
/*
		adapter.runCompleteTranslation("./src/test/java/RATSY2MTSA/several_conflicts_vic.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/several_conflicts_vic.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		adapter.runCompleteTranslation("./src/test/java/RATSY2MTSA/flood.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/flood.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);		

		adapter.runCompleteTranslation("./src/test/java/RATSY2MTSA/motivating_example.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/motivating_example.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);		

		adapter.runCompleteTranslation("./src/test/java/RATSY2MTSA/flood_no_g.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/flood_no_g.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		
		
		adapter.runCompleteTranslation("./src/test/java/RATSY2MTSA/no_flood_no_g.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/no_flood_no_g.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		adapter.runCompleteTranslation("src/test/java/RATSY2MTSA/simple.lts", "C", "G1"
				,true, "src/test/java/RATSY2MTSA/light/simple.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		adapter.runCompleteTranslation("src/test/java/RATSY2MTSA/more_simple.lts", "C", "G1"
				,true, "src/test/java/RATSY2MTSA/light/more_simple.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		adapter.runCompleteTranslation("src/test/java/RATSY2MTSA/t_strong_fairness.lts", "C", "G1"
				,true, "src/test/java/RATSY2MTSA/light/t_strong_fairness.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		adapter.runCompleteTranslation("src/test/java/RATSY2MTSA/t_strong_fairness.b.lts", "C", "G1"
				,true, "src/test/java/RATSY2MTSA/light/t_strong_fairness.b.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		adapter.runCompleteTranslation("./src/test/java/RATSY2MTSA/flood_no_g.c.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/flood_no_g.c.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
		
		adapter.runCompleteTranslation("./src/test/java/RATSY2MTSA/flood_no_g.d.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/flood_no_g.d.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger, useDDOnly);
				*/
										
	}
	
	protected static void singleDiagnosis(String filename, String controllerName, String goalName){
		MTSAAdapterConfiguration plainConfiguration = new MTSAAdapterConfiguration();
		plainConfiguration.runCount = 1;
		plainConfiguration.useKApproximation = true;
		plainConfiguration.useStripsOptimization = true;		
		
		adapter.runCompleteTranslation(filename, controllerName, goalName
				,filename + ".conflicts.lts", plainConfiguration);
	}	
	
	protected static void fullDiagnosis(String filename, String controllerName, String goalName){
		MTSAAdapterConfiguration plainConfiguration = new MTSAAdapterConfiguration();
		plainConfiguration.runCount = 10;
		plainConfiguration.useKApproximation = false;
		plainConfiguration.useStripsOptimization = false;
		
		MTSAAdapterConfiguration stripsConfiguration = new MTSAAdapterConfiguration();
		stripsConfiguration.runCount = 10;
		stripsConfiguration.useKApproximation = false;
		stripsConfiguration.useStripsOptimization = true;
		
		MTSAAdapterConfiguration kConfiguration = new MTSAAdapterConfiguration();
		kConfiguration.runCount = 10;
		kConfiguration.useKApproximation = true;
		kConfiguration.useStripsOptimization = false;		
		
		MTSAAdapterConfiguration fullConfiguration = new MTSAAdapterConfiguration();
		fullConfiguration.runCount = 10;
		fullConfiguration.useKApproximation = true;
		fullConfiguration.useStripsOptimization = true;		
		
		adapter.runCompleteTranslation(filename, controllerName, goalName
				,filename + ".conflicts.lts", plainConfiguration);
		adapter.runCompleteTranslation(filename, controllerName, goalName
				,filename + ".conflicts.lts", stripsConfiguration);
		adapter.runCompleteTranslation(filename, controllerName, goalName
				,filename + ".conflicts.lts", kConfiguration);
		adapter.runCompleteTranslation(filename, controllerName, goalName
				,filename + ".conflicts.lts", fullConfiguration);

		
	}
	
	public static void main(String[] args) {
		adapter = new MTSA2RATSYAdapter();
		runHeavyDiagnoses();
		//runLightDiagnoses();
		//runLightDiagnoses(true, false, false);
		//runLightDiagnoses(true, true, true);
		//runLightDiagnoses(false, false);
	}
	
}
