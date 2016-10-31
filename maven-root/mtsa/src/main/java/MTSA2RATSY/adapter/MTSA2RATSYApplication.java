package MTSA2RATSY.adapter;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import org.apache.commons.io.FileUtils;
import org.springframework.core.io.ResourceLoader;
import org.springframework.instrument.classloading.ResourceOverridingShadowingClassLoader;

import ltsa.lts.LTSCompiler;

public class MTSA2RATSYApplication {

	public static String APP_DIRECTORY				= "./src/main/python/ratsy_v2.1.0_2010-06-17_0839/marduk/src";
	
	public static String MARDUK_FILE_LOCATION		= "/marduk.py";
	public static String CONFLICTS_FILE_LOCATION	= "./spec_debug_results/conflicts.txt";
	public static String AUTOMATON_FILE_LOCATION	= "./spec_debug_results/automaton.lts";
	
	protected static void runHeavyDiagnoses(boolean useProperFragments, boolean useAutomatonDebugger){
		runCompleteTranslation("src/test/java/RATSY2MTSA/tv_controller.lts", "CONTROLLER", "SPEC"
				,true, "src/test/java/RATSY2MTSA/heavy/tv_controller.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
		runCompleteTranslation("src/test/java/RATSY2MTSA/tv_controller_partial_obs.lts", "CONTROLLER", "SPEC"
				,true, "src/test/java/RATSY2MTSA/heavy/tv_controller_partial_obs.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
		runCompleteTranslation("src/test/java/RATSY2MTSA/tv_controller_partial_obs_2.lts", "CONTROLLER", "SPEC"
				,true, "src/test/java/RATSY2MTSA/heavy/tv_controller_partial_obs_2.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
		runCompleteTranslation("./src/test/java/RATSY2MTSA/philosophers_dani_ciolek.lts", "Controller", "Goal"
				,true, "./src/test/java/RATSY2MTSA/heavy/philosophers_dani_ciolek.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
		runCompleteTranslation("./src/test/java/RATSY2MTSA/robot_dipi.lts", "C", "Goal"
				,true, "./src/test/java/RATSY2MTSA/heavy/robot_dipi.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);		
		
		runCompleteTranslation("./src/test/java/RATSY2MTSA/counterplay_tea.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/heavy/counterplay_tea.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
	}
	
	protected static void runLightDiagnoses(boolean useProperFragments, boolean useAutomatonDebugger){
		runCompleteTranslation("./src/test/java/RATSY2MTSA/several_conflicts_vic.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/several_conflicts_vic.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger);
		
		runCompleteTranslation("./src/test/java/RATSY2MTSA/flood.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/flood.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);		
		/*
		runCompleteTranslation("./src/test/java/RATSY2MTSA/motivating_example.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/motivating_example.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts"
				, useProperFragments, useAutomatonDebugger);		

		runCompleteTranslation("./src/test/java/RATSY2MTSA/flood_no_g.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/flood_no_g.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
		
		
		runCompleteTranslation("./src/test/java/RATSY2MTSA/no_flood_no_g.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/no_flood_no_g.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
		runCompleteTranslation("src/test/java/RATSY2MTSA/simple.lts", "C", "G1"
				,true, "src/test/java/RATSY2MTSA/light/simple.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
		runCompleteTranslation("src/test/java/RATSY2MTSA/more_simple.lts", "C", "G1"
				,true, "src/test/java/RATSY2MTSA/light/more_simple.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
		runCompleteTranslation("src/test/java/RATSY2MTSA/t_strong_fairness.lts", "C", "G1"
				,true, "src/test/java/RATSY2MTSA/light/t_strong_fairness.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
		runCompleteTranslation("src/test/java/RATSY2MTSA/t_strong_fairness.b.lts", "C", "G1"
				,true, "src/test/java/RATSY2MTSA/light/t_strong_fairness.b.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
		runCompleteTranslation("./src/test/java/RATSY2MTSA/flood_no_g.c.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/flood_no_g.c.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
		
		runCompleteTranslation("./src/test/java/RATSY2MTSA/flood_no_g.d.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/light/flood_no_g.d.conflicts" + (useProperFragments? ".fragment" : "") + (useAutomatonDebugger? ".automaton" : "") + ".lts", useProperFragments, useAutomatonDebugger);
				*/
										
	}
	
	
	public static void main(String[] args) {
		runLightDiagnoses(true, false);
		runLightDiagnoses(true, true);
		//runLightDiagnoses(false, false);
	}
	
	protected static void clearConflictsFile(){
		File conflictsFile					= new File(CONFLICTS_FILE_LOCATION);
		FileOutputStream conflictsStream;
		try {
			conflictsStream = new FileOutputStream(conflictsFile, false);
			byte[] myBytes = "".getBytes(); 
			conflictsStream.write(myBytes);
			conflictsStream.close();				
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	
	}

	protected static boolean runCompleteTranslation(String inputFileLocation, String controllerName, String controllerGoal
			, boolean wholeEnvironment, String outputFileLocation){
		boolean result = runCompleteTranslation(inputFileLocation, controllerName, controllerGoal, wholeEnvironment, outputFileLocation, false, false);
		return result;		
	}
	
	protected static boolean runCompleteTranslation(String inputFileLocation, String controllerName, String controllerGoal
			, boolean wholeEnvironment, String outputFileLocation, boolean lookForFragment, boolean useAutomatonDebugger){

		boolean result = runCompleteTranslation(inputFileLocation, controllerName, controllerGoal
				, inputFileLocation + ".tmp.xml", inputFileLocation + ".simpl", wholeEnvironment, outputFileLocation, lookForFragment, useAutomatonDebugger);
		return result;
	}
	
	protected static boolean  runCompleteTranslation(String inputFileLocation, String controllerName, String controllerGoal
			, String temporalFileLocation, String simplifiedOutputFileLocation, boolean wholeEnvironment
			, String outputFileLocation, boolean lookForFragment, boolean useAutomatonDebugger){
		clearConflictsFile();
		boolean retValue	= runMTSA2RATSYExample(inputFileLocation, controllerName, controllerGoal, temporalFileLocation, simplifiedOutputFileLocation
				, wholeEnvironment, lookForFragment, useAutomatonDebugger);
		if(retValue){
			if(useAutomatonDebugger){
				try {
					Files.copy(Paths.get(AUTOMATON_FILE_LOCATION), Paths.get(outputFileLocation), StandardCopyOption.REPLACE_EXISTING);
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}else{
				runRATSY2MTSAExample(CONFLICTS_FILE_LOCATION, outputFileLocation);
			}
		}
		System.out.println("Translation of " + inputFileLocation + " " + (retValue? "OK" : "NOK"));		
		return retValue;
	}
	
	protected static boolean runMTSA2RATSYExample(String inputFileLocation, String controllerName, String controllerGoal
			, String outputFileLocation, String simplifiedOutputFileLocation, boolean wholeEnvironment, boolean lookForFragment, boolean useAutomatonDebugger){
		boolean result;
		LTSCompiler.resetGlobalState();
		MTSAWrapper wrapper		= new MTSAWrapper(inputFileLocation, controllerName, controllerGoal);
		
		SymbolicBuilder builder	= new SymbolicSynchronousFragmentBuilder(wrapper);// new SymbolicSynchronousBuilder(wrapper);
		result					= builder.buildSpecification(outputFileLocation, simplifiedOutputFileLocation);
		
		if(!result)
			return false;
		
		return runMarduk(outputFileLocation, lookForFragment, useAutomatonDebugger);

	}
	
	protected static boolean runMarduk(String temporalFileLocation, boolean lookForFragment, boolean useAutomatonDebugger){
		//DuvtSTuGP
		//Duve3
		//Duvm3
		
		/*
		 *         This method parses the debug_mode string passed to the debug()-
        method. debug_mode can contain certain substrings, each activating a
        certain feature. The substrings and their effects are:
         - D:    compute diagnoses (experimental)
         - Du:   compute diagnoses (experimental), use a conflict in the game
         - m<i>: compute at most <i> diagnoses (e.g. m42)
         - e<i>: compute only diagnoses with at most <i> elements (e.g. e42)
         - M:    minimize the specification, i.e, compute an unrealizable core
         - Mu:   minimize the specification, use result
         - v:    also minimize output variables when minimizing
         - t:    compare minimization to trivial minimization
         - d:    compare minimization to simple delta debugging
         - S:    check for satisfiability
         - T:    search for countertrace
         - Tu:   search for countertrace and use it
         - G:    compute graph that summarizes all plays
         - P:    play the interactive game
         - F:    in order to search for a proper fragment
         - The default debug mode is 'MuvSTuGP'
		 * */
		
		String args;
		if(useAutomatonDebugger)
			args = "-d --r1 --r2 -i " + temporalFileLocation +" -o ./out0.v --dm Fu 1";
		else if(lookForFragment)
			args = "-d --r1 --r2 -i " + temporalFileLocation +" -o ./out0.v --dm Dm8F 1";
		else
			args = "-d --r1 --r2 -i " + temporalFileLocation +" -o ./out0.v --dm Dum8 1";
		String cmd		= "python " + APP_DIRECTORY + MARDUK_FILE_LOCATION + " " + args;
		
		boolean retValue= false;
		try {
			Process p = Runtime.getRuntime().exec(cmd);
			p.waitFor();
			
			int exitValue	= p.exitValue();
			
			retValue = exitValue == 0 || exitValue == 1;
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		try {
			FileUtils.copyFile(new File(CONFLICTS_FILE_LOCATION), new File(temporalFileLocation + ".source"));
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}		
				
		
		return retValue;
	}

	protected static void runRATSY2MTSAExample(String inputFileLocation, String outputFileLocation){
		AutomataWriter writer	= new AutomataWriter(inputFileLocation);
		writer.writeAutomata(outputFileLocation);
	}	
	
}
