package MTSA2RATSY.adapter;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.xml.transform.TransformerFactoryConfigurationError;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTSConstants;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.control.ControllerGoalDefinition;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSInput;
import ltsa.lts.Symbol;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.ui.FileInput;
import ltsa.ui.StandardOutput;

public class MTSAWrapperFS extends MTSAWrapper {
	protected String ltsFileLocation;
	protected String controllerName;
	protected String controllerGoalName;
	protected Map<String, LTS<Long, String>> ltss;
	protected Map<String,LTS<Long, String>> safetyReqs;	
	
	
	protected long composingElapsedTime;
	protected long synthesizingElapsedTime;	
	
	protected File ltsFile;
	
	public long getComposingElapsedTime(){
		return this.composingElapsedTime;
	}
	
	public long getSynthesizingElapsedTime(){
		return this.synthesizingElapsedTime;
	}
	
	
	public String getLtsFileLocation(){ 
		return ltsFileLocation; 
	}
	
	public String getControllerName(){ 
		return controllerName; 
	}
	
	public String getcontrollerGoalName(){ 
		return controllerGoalName; 
	}
	
	
	public Map<String, LTS<Long, String>> getAllLTSs() {
		return ltss;
	}	
	
	public LTS<Long, String> getLTS(String modelName) {
		return ltss.get(modelName);
	}

	public Map<String, LTS<Long, String>> getSafetyProcesses() {
		return safetyReqs;
	}	
	
	public MTSAWrapperFS(String ltsFileLocation, String controllerName, String controllerGoalName){
		super(new StandardOutput());
		this.ltsFileLocation	= ltsFileLocation;
		this.controllerName		= controllerName;
		this.controllerGoalName	= controllerGoalName;
		
		ltss	= new HashMap<String, LTS<Long,String>>();
		safetyReqs	= new HashMap<String, LTS<Long,String>>();			
		
		ltsFile = new File(ltsFileLocation);
		
		this.composingElapsedTime 		= -1l;
		this.synthesizingElapsedTime	= -1l;		
		
		start();
	}
	
	@Override
	protected CompositeState buildCompositeState() {
		try {
			long initialTime 		= System.nanoTime();
			
			LTSInput input 			= new FileInput(ltsFile);
			StandardOutput output 	= new StandardOutput();
			String currentDirectory	= (new File(".")).getCanonicalPath();
			LTSCompiler compiler 	= new LTSCompiler(input, output,
					currentDirectory);
			compiler.compile();
			
			Enumeration<String> keys = compiler.getProcesses().keys();
			while(keys.hasMoreElements()){
				String key	= keys.nextElement();
				CompactState c = compiler.getProcessCompactStateByName(key);
				if (c == null) {
					CompositeState compo = compiler.continueCompilation(key);
					compo.compose(output);
					if (compo != null)
						c = compo.composition;
				}
				// get model lts				
				ltss.put(key, new LTSAdapter<Long, String>(
						AutomataToMTSConverter.getInstance().convert(c),
						TransitionType.POSSIBLE));
			}			
			
			// get model name
			compositeState = compiler.continueCompilation(controllerName);
			
			
			// CompositeState c = compiler.continueCompilation(controllerName);
			// TransitionSystemDispatcher.applyComposition(c, output);
			// get model name
			Symbol controllerSymbol = new Symbol();
			controllerSymbol.setString(controllerGoalName);
			ControllerGoalDefinition goalDefinition = ControllerGoalDefinition
					.getDefinition(controllerSymbol);

			
			for (Symbol safetyDef : goalDefinition.getSafetyDefinitions()) {
				CompactState c = compiler
						.getProcessCompactStateByName(safetyDef.getName());
				// TODO:what happens with assertions? they are not automata
				if (c == null)
					c = AssertDefinition.compileConstraint(output,
							safetyDef.getName());
				
				if(c == null)
					continue;
				LTSAdapter<Long, String> safe = new LTSAdapter<Long, String>(
						AutomataToMTSConverter.getInstance().convert(c),
						TransitionType.POSSIBLE);
				safetyReqs.put(safetyDef.getName(), safe);
			}			
			
			this.composingElapsedTime 	= System.nanoTime() - initialTime;
			
			initialTime 				= System.nanoTime();
			
			TransitionSystemDispatcher.applyComposition(compositeState, output);
			
			this.synthesizingElapsedTime= System.nanoTime() - initialTime;
			/*
			GRGameBuilder<Long, String> grGameBuilder = new GRGameBuilder<Long, String>();
			GRGame<Long> grGame = grGameBuilder
					.buildGRGameFrom(AutomataToMTSConverter.getInstance()
							.convert(compositeState.composition), compositeState.goal);
			grGoal	= grGame.getGoal();			
			*/

			return compositeState;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}
	
	
	public boolean saveTimesTo(String outputFileLocation){
		PrintWriter out;
		
		
		
		try {
			out = new PrintWriter(outputFileLocation);
			out.print(this.composingElapsedTime + "," + this.synthesizingElapsedTime +"\n");
			out.close();
			return true;
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (TransformerFactoryConfigurationError e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return false;
	}		
	
	@Override
	protected Set<String> buildActions() {
		Set<String> actions	= new HashSet<String>();
		
		for(LTS<Long, String> lts : ltss.values()){
			for(String action : lts.getActions()){
				actions.add(action);
			}
		}
		
		for(String action: compositeState.composition.getAlphabet()){
			actions.add(action);
		}
		
		return actions;
	}
}
