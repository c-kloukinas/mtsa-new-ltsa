package MTSA2RATSY.adapter;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.ProcessBuilder.Redirect;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import org.apache.commons.io.FileUtils;

import MTSSynthesis.controller.model.gr.GRControllerGoal;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSInput;
import ltsa.lts.LTSOutput;
import ltsa.lts.Symbol;

public class MTSA2RATSYAdapter {

	public static String APP_DIRECTORY				= "./src/main/python/ratsy_v2.1.0_2010-06-17_0839/marduk/src";
	
	public static String MARDUK_FILE_LOCATION		= "/marduk.py";
	public static String CONFLICTS_FILE_LOCATION	= "./spec_debug_results/conflicts.txt";
	public static String AUTOMATON_FILE_LOCATION	= "./spec_debug_results/automaton.lts";
	
	protected LTSOutput ltsOutput;
	
	public MTSA2RATSYAdapter(LTSOutput ltsOutput){
		this.ltsOutput = ltsOutput;
	}
	
	protected void clearConflictsFile(){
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

	
	
	public String getConflictForUI(LTSInput ltsInput, LTSOutput ltsOutput, String currentDirectory, CompositeState target
			, GRControllerGoal<String> grControllerGoal, boolean useDDOnly){
		String conflictsString = "";

		try {
			if(Files.exists(Paths.get(AUTOMATON_FILE_LOCATION)))
				Files.delete(Paths.get(AUTOMATON_FILE_LOCATION));
		} catch (Exception e) {
			e.printStackTrace();
		}		
		
		MTSAWrapperCompositeState wrapper = new MTSAWrapperCompositeState(target, grControllerGoal, ltsOutput);
		runMTSA2RATSYExample(wrapper, "__mtsa_to_ratsy_tmp_spec__.xml"
				, "__mtsa_to_ratsy_tmp_spec__.xml.simpl", true, true, true, useDDOnly);
		
		try {
			  byte[] encoded = Files.readAllBytes(Paths.get(AUTOMATON_FILE_LOCATION));
			  conflictsString = new String(encoded);

		} catch (Exception e) {
			e.printStackTrace();
		}
		return conflictsString;		
	}

	
	
	
	public boolean runCompleteTranslation(String inputFileLocation, String controllerName, String controllerGoal
			, boolean wholeEnvironment, String outputFileLocation){
		boolean result = runCompleteTranslation(inputFileLocation, controllerName, controllerGoal, wholeEnvironment, outputFileLocation
				, false, false, false);
		return result;		
	}
	
	public boolean runCompleteTranslation(String inputFileLocation, String controllerName, String controllerGoal
			, boolean wholeEnvironment, String outputFileLocation, boolean lookForFragment, boolean useAutomatonDebugger
			, boolean useDDOnly){

		boolean result = runCompleteTranslation(inputFileLocation, controllerName, controllerGoal
				, inputFileLocation + ".tmp.xml", inputFileLocation + ".simpl", wholeEnvironment, outputFileLocation
				, lookForFragment, useAutomatonDebugger, useDDOnly);
		return result;
	}
	
	public boolean  runCompleteTranslation(String inputFileLocation, String controllerName, String controllerGoal
			, String temporalFileLocation, String simplifiedOutputFileLocation, boolean wholeEnvironment
			, String outputFileLocation, boolean lookForFragment, boolean useAutomatonDebugger
			, boolean useDDOnly){
		clearConflictsFile();
		boolean retValue	= runMTSA2RATSYExample(inputFileLocation, controllerName, controllerGoal, temporalFileLocation, simplifiedOutputFileLocation
				, wholeEnvironment, lookForFragment, useAutomatonDebugger, useDDOnly);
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
		return retValue;
	}
	

	
	public boolean runMTSA2RATSYExample(String inputFileLocation, String controllerName, String controllerGoal
			, String outputFileLocation, String simplifiedOutputFileLocation, boolean wholeEnvironment, boolean lookForFragment, boolean useAutomatonDebugger
			, boolean useDDOnly){
		MTSAWrapper wrapper		= new MTSAWrapperFS(inputFileLocation, controllerName, controllerGoal);
		

		return runMTSA2RATSYExample(wrapper, outputFileLocation, simplifiedOutputFileLocation
				, wholeEnvironment, lookForFragment, useAutomatonDebugger, useDDOnly);
	}
	
	
	public boolean runMTSA2RATSYExample(MTSAWrapper wrapper, String outputFileLocation, String simplifiedOutputFileLocation
			, boolean wholeEnvironment, boolean lookForFragment, boolean useAutomatonDebugger, boolean useDDOnly){
		boolean result;
		
		long initialTime 	= System.currentTimeMillis();
		
		LTSCompiler.resetGlobalState();
		
		String currentDirectory = "";
		
		try{
			currentDirectory	= (new File(".")).getCanonicalPath();		
		}catch(Exception e){
			currentDirectory 	= "";
		}
		
		SymbolicBuilder builder	= new SymbolicSynchronousFragmentBuilder(wrapper);// new SymbolicSynchronousBuilder(wrapper);
		result					= builder.buildSpecification(outputFileLocation, simplifiedOutputFileLocation);
		
		long	totalTime		= System.currentTimeMillis() - initialTime;
		
		ltsOutput.outln("Composition + translation took " + String.valueOf(totalTime) + "ms");
		
		if(!result)
			return false;
		
		return runMarduk(outputFileLocation, lookForFragment, useAutomatonDebugger, useDDOnly);

	}		
	
	protected boolean runMarduk(String temporalFileLocation, boolean lookForFragment, boolean useAutomatonDebugger
			, boolean useDDOnly){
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
			if(useDDOnly)
				args = "-d --r1 --r2 -i " + temporalFileLocation +" -o ./out0.v --dm MuFO 1";
			else
				args = "-d --r1 --r2 -i " + temporalFileLocation +" -o ./out0.v --dm MuFuG 1";
		else if(lookForFragment)
			args = "-d --r1 --r2 -i " + temporalFileLocation +" -o ./out0.v --dm MuDm8FG 1";
		else
			args = "-d --r1 --r2 -i " + temporalFileLocation +" -o ./out0.v --dm MuDum8G 1";
		String cmd		= "python " + APP_DIRECTORY + MARDUK_FILE_LOCATION + " " + args;
		
		
		System.out.println("Calling marduk with the following arguments: " + cmd + "\n");
		
		boolean retValue= false;
		try {
			long initialTime		= System.currentTimeMillis();
			
			Process p = Runtime.getRuntime().exec(cmd);
			
		    InputStream is = p.getInputStream();
		    InputStreamReader isr = new InputStreamReader(is);
		    BufferedReader br = new BufferedReader(isr);
		    String line;

		    
			while ((line = br.readLine()) != null) {
				   ltsOutput.outln(line);
			}
						
			
			p.waitFor();
			
			int exitValue	= p.exitValue();
			
			retValue = exitValue == 0 || exitValue == 1;
			
			long	totalTime		= System.currentTimeMillis() - initialTime;
			
			System.out.println("Marduk took " + String.valueOf(totalTime) + "ms");			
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

	protected void runRATSY2MTSAExample(String inputFileLocation, String outputFileLocation){
		AutomataWriter writer	= new AutomataWriter(inputFileLocation);
		writer.writeAutomata(outputFileLocation);
	}	
	
}
