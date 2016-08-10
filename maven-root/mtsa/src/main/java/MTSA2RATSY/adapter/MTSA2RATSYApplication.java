package MTSA2RATSY.adapter;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.CopyOption;
import java.nio.file.StandardCopyOption;

import org.apache.commons.io.FileUtils;
import org.springframework.core.io.ResourceLoader;
import org.springframework.instrument.classloading.ResourceOverridingShadowingClassLoader;

import com.google.common.io.Files;

import ltsa.lts.LTSCompiler;

public class MTSA2RATSYApplication {

	public static String APP_DIRECTORY				= "./target/classes";
	
	public static String MARDUK_FILE_LOCATION		= "/marduk/marduk.py";
	public static String CONFLICTS_FILE_LOCATION	= "./spec_debug_results/conflicts.txt";
	
		
	
	public static void main(String[] args) {
		
		boolean keep	= false;
/*
		keep = runCompleteTranslation("./src/test/java/RATSY2MTSA/flood_no_g.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/flood_no_g.conflicts.lts");
		if(!keep)
			return;

		keep = runCompleteTranslation("./src/test/java/RATSY2MTSA/flood.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/flood.conflicts.lts");
		if(!keep)
			return;
		
		
		keep = runCompleteTranslation("./src/test/java/RATSY2MTSA/no_flood_no_g.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/no_flood_no_g.conflicts.lts");
		if(!keep)
			return;				
		
		keep = runCompleteTranslation("./src/test/java/RATSY2MTSA/2012-Biscotti.lts", "C", "G1"
				,true, "./src/test/java/RATSY2MTSA/2012-Biscotti.conflicts.lts");
		if(!keep)
			return;
		
		keep = runCompleteTranslation("src/test/java/RATSY2MTSA/simple.lts", "C", "G1"
				,true, "src/test/java/RATSY2MTSA/simple.conflicts.lts");
		if(!keep)
			return;
		keep = runCompleteTranslation("src/test/java/RATSY2MTSA/more_simple.lts", "C", "G1"
				,true, "src/test/java/RATSY2MTSA/more_simple.conflicts.lts");
		if(!keep)
			return;

		
		keep = runCompleteTranslation("src/test/java/RATSY2MTSA/t_strong_fairness.lts", "C", "G1"
				,true, "src/test/java/RATSY2MTSA/t_strong_fairness.conflicts.lts");
		if(!keep)
			return;		
		
		keep = runCompleteTranslation("src/test/java/RATSY2MTSA/tv_controller.lts", "CONTROLLER", "SPEC"
				,true, "src/test/java/RATSY2MTSA/tv_controller.conflicts.lts");
		if(!keep)
			return;
*/
		keep = runCompleteTranslation("src/test/java/RATSY2MTSA/tv_controller_partial_obs.lts", "CONTROLLER", "SPEC"
				,true, "src/test/java/RATSY2MTSA/tv_controller_partial_obs.conflicts.lts");
		if(!keep)
			return;
		keep = runCompleteTranslation("src/test/java/RATSY2MTSA/tv_controller_partial_obs_2.lts", "CONTROLLER", "SPEC"
				,true, "src/test/java/RATSY2MTSA/tv_controller_partial_obs_2.conflicts.lts");
		if(!keep)
			return;

	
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

		boolean result = runCompleteTranslation(inputFileLocation, controllerName, controllerGoal
				, inputFileLocation + ".tmp.xml", inputFileLocation + ".simpl", wholeEnvironment, outputFileLocation);
		System.out.println("Translation of " + inputFileLocation + " " + (result? "OK" : "NOK"));
		return result;
	}
	
	protected static boolean  runCompleteTranslation(String inputFileLocation, String controllerName, String controllerGoal
			, String temporalFileLocation, String simplifiedOutputFileLocation, boolean wholeEnvironment
			, String outputFileLocation){
		clearConflictsFile();
		boolean retValue	= runMTSA2RATSYExample(inputFileLocation, controllerName, controllerGoal, temporalFileLocation, simplifiedOutputFileLocation, wholeEnvironment);
		if(retValue){
			try {
				FileUtils.copyFile(new File(CONFLICTS_FILE_LOCATION), new File(outputFileLocation + ".source"));
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			runRATSY2MTSAExample(CONFLICTS_FILE_LOCATION, outputFileLocation);
		}
		
		return retValue;
	}
	
	protected static boolean runMTSA2RATSYExample(String inputFileLocation, String controllerName, String controllerGoal
			, String outputFileLocation, String simplifiedOutputFileLocation, boolean wholeEnvironment){
		boolean result;
		LTSCompiler.resetGlobalState();
		MTSAWrapper wrapper		= new MTSAWrapper(inputFileLocation, controllerName, controllerGoal);
		SymbolicBuilder builder	= new SymbolicSynchronousBuilder(wrapper);
		result					= builder.buildSpecification(outputFileLocation, simplifiedOutputFileLocation);
		
		if(!result)
			return false;
		//DuvtSTuGP
		//Duve3
		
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
         - The default debug mode is 'MuvSTuGP'
		 * */
		
		String args 	= "-d --r1 --r2 -i " + outputFileLocation +" -o ./out0.v --dm Duvm3 1";
		String cmd		= "python " + APP_DIRECTORY + MARDUK_FILE_LOCATION + " " + args;
		try {
			Process p = Runtime.getRuntime().exec(cmd);
			p.waitFor();
			
			return p.exitValue() == 0;
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return false;
	}

	protected static void runRATSY2MTSAExample(String inputFileLocation, String outputFileLocation){
		AutomataWriter writer	= new AutomataWriter(inputFileLocation);
		writer.writeAutomata(outputFileLocation);
	}	
	
}
