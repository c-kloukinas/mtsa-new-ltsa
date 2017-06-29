package MTSA2RATSY.adapter;

import ltsa.lts.LTSOutput;
import ltsa.ui.StandardOutput;

public class MTSA2RATSYApplication {
	
	protected static MTSA2RATSYAdapter adapter;

	protected static void runGenBufAddedRestriction(){
		LTSOutput output	= new StandardOutput();
		int runs			= 1;
		String content		= "Case \t Time \t |S_e| \t |S_e_kappa| \t |Delta_e| \t |Delta_e_kappa| \t steps \n";
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/gsExamples/genbuf01_addedrestriction.lts", "C", "G1","gen buf added restriction", output, runs);
		//content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/gsExamples/genbuf01.lts", "C", "G1","gen buf", output, runs);
		adapter.saveAtFile(content,"./src/test/genBufAddedRestriction.csv");		
		
		/*
		singleDiagnosis("./src/test/java/RATSY2MTSA/gsExamples/mutex_unrealizable.lts", "C", "G1");
		singleDiagnosis("./src/test/java/RATSY2MTSA/gsExamples/fec_simplified_defective.lts", "C", "G1");
		*/
	}	
	
	protected static void runHardwareDiagnoses(){
		LTSOutput output	= new StandardOutput();
		int runs			= 1;
		String content		= "Case \t Time \t |S_e| \t |S_e_kappa| \t |Delta_e| \t |Delta_e_kappa| \t steps \n";
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/gsExamples/genbuf01_missass.lts", "C", "G1","gen buf missing assumption", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/gsExamples/genbuf01_addedgoal.lts", "C", "G1","gen buf added goal", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/gsExamples/genbuf01_addedrestriction.lts", "C", "G1","gen buf added restriction", output, runs);		
		//content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/gsExamples/genbuf01.lts", "C", "G1","gen buf", output, runs);
		adapter.saveAtFile(content,"./src/test/hardwareDiagnoses.csv");		
		
		/*
		singleDiagnosis("./src/test/java/RATSY2MTSA/gsExamples/mutex_unrealizable.lts", "C", "G1");
		singleDiagnosis("./src/test/java/RATSY2MTSA/gsExamples/fec_simplified_defective.lts", "C", "G1");
		*/
	}	
	
	protected static void runMiscDiagnoses(){
		LTSOutput output	= new StandardOutput();
		int runs			= 20;
		String content		= "Case \t Time \t |S_e| \t |S_e_kappa| \t |Delta_e| \t |Delta_e_kappa| \t steps \n";
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/gsExamples/modifiedSimplifiedLiftController.lts", "C", "G1","lift controller", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/gsExamples/minePumpNoMethaneSimplified.lts", "C", "G1","mine pump", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/jukebox_defective.lts", "C", "G1","jukebox", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/memory_counter.lts", "C", "G1","memory counter", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/minesweeper.lts", "C", "G1","mine sweeper", output, runs);		
		adapter.saveAtFile(content,"./src/test/miscDiagnoses.csv");		
		
		/*
		singleDiagnosis("./src/test/java/RATSY2MTSA/gsExamples/mutex_unrealizable.lts", "C", "G1");
		singleDiagnosis("./src/test/java/RATSY2MTSA/gsExamples/fec_simplified_defective.lts", "C", "G1");
		*/
	}	
	
	protected static void runTicTacToeDiagnoses(){
		LTSOutput output	= new StandardOutput();
		int runs			= 3;
		String content		= "Case \t Time \t |S_e| \t |S_e_kappa| \t |Delta_e| \t |Delta_e_kappa| \t steps \n";
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/tictactoe_unrealizable_2.lts", "ControlO", "SPECO","tictactoe2", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/tictactoe_unrealizable_3.lts", "ControlO", "SPECO","tictactoe3", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/tictactoe_unrealizable_4.lts", "ControlO", "SPECO","tictactoe4", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/tictactoe_unrealizable_5.lts", "ControlO", "SPECO","tictactoe5", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/tictactoe_unrealizable_6.lts", "ControlO", "SPECO","tictactoe6", output, runs);		
		adapter.saveAtFile(content,"./src/test/tictactoeDiagnoses.csv");		
		
		/*
		singleDiagnosis("./src/test/java/RATSY2MTSA/gsExamples/mutex_unrealizable.lts", "C", "G1");
		singleDiagnosis("./src/test/java/RATSY2MTSA/gsExamples/fec_simplified_defective.lts", "C", "G1");
		*/
	}	
	
	protected static void runHeavyDiagnoses(){
		LTSOutput output	= new StandardOutput();
		int runs			= 5;
		String content		= "Case \t Time \t |S_e| \t |S_e_kappa| \t |Delta_e| \t |Delta_e_kappa| \t steps \n";
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/gsExamples/mutex_unrealizable.lts", "C", "G1","mutex", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/gsExamples/fec_simplified_defective.lts", "C", "G1","fec", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/counterplay_tea.lts", "C", "G1","counter tea", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/tv_controller.lts", "CONTROLLER", "SPEC",
				"tv_controller", output, runs);		
		adapter.saveAtFile(content,"./src/test/heavyDiagnoses.csv");		
		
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
		LTSOutput output	= new StandardOutput();
		int runs			= 20;
		String content		= "Case \t Time \t |S_e| \t |S_e_kappa| \t |Delta_e| \t |Delta_e_kappa| \t steps \n";
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/several_conflicts_vic.lts", "C", "G1"
				,"several conflicts vic", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/2012-Biscotti.lts", "C", "G1","Biscotti", output, runs);		
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/flood.lts", "C", "G1","flood", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/motivating_example.lts", "C", "G1","motivating example", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/flood_no_g.lts", "C", "G1","flood no g", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/no_flood_no_g.lts", "C", "G1","no flood no g", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/simple.lts", "C", "G1","simple", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/more_simple.lts", "C", "G1","more simple", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/t_strong_fairness.lts", "C", "G1","t strong fairness", output, runs);
		content 			+= adapter.runConflictSearch("./src/test/java/RATSY2MTSA/t_strong_fairness.b.lts", "C", "G1","t strong fairness b", output, runs);
		adapter.saveAtFile(content,"./src/test/lightDiagnoses.csv");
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

		runGenBufAddedRestriction();
		/*
		runLightDiagnoses();
		runMiscDiagnoses();
		runTicTacToeDiagnoses();
		runLightDiagnoses();
		runHeavyDiagnoses();
		runHardwareDiagnoses();		
*/
	}
	
}
