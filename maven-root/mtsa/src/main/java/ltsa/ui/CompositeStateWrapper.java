package ltsa.ui;

import java.io.File;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.Vector;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSInput;
import ltsa.ui.FileInput;
import ltsa.ui.StandardOutput;

public class CompositeStateWrapper {
	protected String ltsFileLocation;

	CompositeState compositeState;
	
	protected Map<String, LTS<Long, String>> ltss;
	
	protected File ltsFile;
	
	public String getLtsFileLocation(){ 
		return ltsFileLocation; 
	}
	
	public Map<String, LTS<Long, String>> getAllLTSs() {
		return ltss;
	}	
	
	public LTS<Long, String> getLTS(String modelName) {
		return ltss.get(modelName);
	}

	
	public CompositeState getCompositeState(){
		return compositeState;				
	} 
	
	public CompositeStateWrapper(String ltsFileLocation){
		this.ltsFileLocation	= ltsFileLocation;
		
		ltss			= new HashMap<String, LTS<Long,String>>();
		
		ltsFile 		= new File(ltsFileLocation);
		
		compositeState	= buildCompositeState();
	}
	
	protected CompositeState buildCompositeState() {
		try {
			LTSInput input = new FileInput(ltsFile);
			StandardOutput output = new StandardOutput();
			String currentDirectory = (new File(".")).getCanonicalPath();
			LTSCompiler compiler = new LTSCompiler(input, output,
					currentDirectory);
			compiler.compile();
			
			CompositeState temporaryComposite = new CompositeState(new Vector<CompactState>());
			
			Enumeration<String> keys = compiler.getProcesses().keys();
			while(keys.hasMoreElements()){
				String key	= keys.nextElement();
				CompactState c = compiler.getProcessCompactStateByName(key);
				temporaryComposite.machines.add(c);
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
			compositeState = temporaryComposite;


			return compositeState;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}
}
