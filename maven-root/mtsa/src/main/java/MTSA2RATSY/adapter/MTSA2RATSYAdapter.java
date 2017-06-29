package MTSA2RATSY.adapter;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.lang.ProcessBuilder.Redirect;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import javax.xml.transform.TransformerFactoryConfigurationError;

import org.apache.commons.io.FileUtils;

import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import gov.nasa.ltl.graph.Pair;
import ltsa.dispatcher.TransitionSystemDispatcher;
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
	

	public MTSA2RATSYAdapter(){
		
	}	

	public String runConflictSearch(String inputFileLocation, String controllerName,
			String controllerGoal, String caseName, LTSOutput output, int runs){
		
		MTSAWrapperFS wrapper		= new MTSAWrapperFS(inputFileLocation, controllerName, controllerGoal);				
		
		String content				= "";
		
		for(int i = 0; i < runs; i++){
		
			LTSCompiler.resetGlobalState();
			
			long initialTime 		= System.currentTimeMillis();
			int initialStateCount	= wrapper.getEnvironment().getStates().size();
			int initialEdgeCount	= 0;
			for(Long s : wrapper.getEnvironment().getStates()){
				initialEdgeCount 	+= wrapper.getEnvironment().getTransitions(s).size();
			}
			
			
			MTS<Long, String> conflict	= TransitionSystemDispatcher.getConflict(wrapper.getCompositeState()
					, wrapper.getGRControllerGoal(), output);
			
			long	totalTime		= System.currentTimeMillis() - initialTime;		
			int finalStateCount		= conflict.getStates().size();
			int finalEdgeCount	= 0;
			for(Long s : conflict.getStates()){
				finalEdgeCount 	+= conflict.getTransitions(s, TransitionType.POSSIBLE).size();
			}
			
			content				+= (caseName + "\t" +  String.valueOf(totalTime) + "\t" + String.valueOf(initialStateCount) + "\t"
					+ String.valueOf(finalStateCount) + "\t" + String.valueOf(initialEdgeCount) + "\t" 
					+ String.valueOf(finalEdgeCount) + "\t" + String.valueOf(TransitionSystemDispatcher.lastConflictSearchSteps) + "\n");
		}
		return content;
	}		
	
	protected void clearConflictsFile(){
		writeConflictsFile("");
	}
	
	protected void writeConflictsFile(String content){
		File conflictsFile					= new File(CONFLICTS_FILE_LOCATION);
		FileOutputStream conflictsStream;
		try {
			conflictsStream = new FileOutputStream(conflictsFile, false);
			byte[] myBytes = content.getBytes(); 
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

	public void saveAtConflictsFile(String content){
		saveAtFile(content, CONFLICTS_FILE_LOCATION);
	}

	public void saveAtFile(String content, String fileLocation){	
		File conflictsFile					= new File(fileLocation);
		FileOutputStream conflictsStream;
		try {
			conflictsStream = new FileOutputStream(conflictsFile, false);
			byte[] myBytes = content.getBytes(); 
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
			, GRControllerGoal<String> grControllerGoal, MTSAAdapterConfiguration configuration){
		String conflictsString = "";

		try {
			if(Files.exists(Paths.get(AUTOMATON_FILE_LOCATION)))
				Files.delete(Paths.get(AUTOMATON_FILE_LOCATION));
		} catch (Exception e) {
			e.printStackTrace();
		}		
		
		long initialTime 	= System.currentTimeMillis();
		
		
		MTSAWrapperCompositeState wrapper = new MTSAWrapperCompositeState(target, grControllerGoal, ltsOutput);
		
		long	totalTime		= System.currentTimeMillis() - initialTime;
		ltsOutput.outln("Composition + translation took " + String.valueOf(totalTime) + "ms");
		initialTime 	= System.currentTimeMillis();
		runMTSA2RATSYExample(wrapper, "__mtsa_to_ratsy_tmp_spec__.xml"
				, "__mtsa_to_ratsy_tmp_spec__.xml.simpl", configuration);
		totalTime		= System.currentTimeMillis() - initialTime;
		ltsOutput.outln("Minimization took " + String.valueOf(totalTime) + "ms");
		
		
		try {
			  byte[] encoded = Files.readAllBytes(Paths.get(AUTOMATON_FILE_LOCATION));
			  conflictsString = new String(encoded);

		} catch (Exception e) {
			e.printStackTrace();
		}
		return conflictsString;		
	}
	
	public boolean runCompleteTranslation(String inputFileLocation, String controllerName, String controllerGoal
			, String outputFileLocation, MTSAAdapterConfiguration configuration){

		boolean result = runCompleteTranslation(inputFileLocation, controllerName, controllerGoal
				, inputFileLocation + ".tmp.xml", inputFileLocation + ".simpl", outputFileLocation
				, configuration);
		return result;
	}
	
	public boolean  runCompleteTranslation(String inputFileLocation, String controllerName, String controllerGoal
			, String temporalFileLocation, String simplifiedOutputFileLocation, String outputFileLocation, 
			MTSAAdapterConfiguration configuration){
		clearConflictsFile();
		boolean retValue	= runMTSA2RATSYExample(inputFileLocation, controllerName, controllerGoal, temporalFileLocation, simplifiedOutputFileLocation
				, configuration);
		if(retValue){
			if(configuration.useAutomatonDebugger){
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
			, String outputFileLocation, String simplifiedOutputFileLocation, MTSAAdapterConfiguration configuration){
		MTSAWrapperFS wrapper		= new MTSAWrapperFS(inputFileLocation, controllerName, controllerGoal);
		wrapper.saveTimesTo(outputFileLocation + "times.log");
		boolean result 			= runMTSA2RATSYExample(wrapper, outputFileLocation, simplifiedOutputFileLocation, configuration);
		
		return result;
	}
	
	
	public boolean runMTSA2RATSYExample(MTSAWrapper wrapper, String outputFileLocation, String simplifiedOutputFileLocation
			, MTSAAdapterConfiguration configuration){
		boolean result;
				
		
		LTSCompiler.resetGlobalState();
		
		String currentDirectory = "";
		
		try{
			currentDirectory	= (new File(".")).getCanonicalPath();		
		}catch(Exception e){
			currentDirectory 	= "";
		}
		
		SymbolicBuilder builder	= new SymbolicSynchronousFragmentBuilder(wrapper);// new SymbolicSynchronousBuilder(wrapper);
		result					= builder.buildSpecification(outputFileLocation, simplifiedOutputFileLocation);

		
		if(!result)
			return false;
		
		return runMarduk(outputFileLocation, configuration);

	}		

	
	protected boolean runMarduk(String temporalFileLocation, MTSAAdapterConfiguration configuration){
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
		
		String args = "-d --r1 --r2 -i " + temporalFileLocation +" -o ./out0.v --dm ";
		
		if(configuration.useAutomatonDebugger){
			if(configuration.useDDOnly){
				args += "FO";
			}else{
				args += "Fu";
			}
			if(configuration.useStripsOptimization){
				args += "x";
			} 
			if(configuration.useKApproximation){
				args += "k";
			}
			if(configuration.runCount > 1){
				args += String.valueOf(configuration.runCount);
			}
			if(configuration.buildCounterStrategy){
				args += "CMG";
			}
		}else if(configuration.lookForFragment){
			args += "MuDm8FG";
		}else{
			args += "MuDum8G";
		}
		String cmd		= "python " + APP_DIRECTORY + MARDUK_FILE_LOCATION + " " + args + " 1";
		
		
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
				   System.out.println(line);
				   //System.out.flush();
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
