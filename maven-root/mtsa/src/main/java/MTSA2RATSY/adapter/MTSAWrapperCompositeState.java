package MTSA2RATSY.adapter;


import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTSConstants;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;


public class MTSAWrapperCompositeState extends MTSAWrapper {

	GRControllerGoal<String> goal;
	
	protected CompositeState target;
	
	public LTS<Long, String> getEnvironment(){
		return environment;
	}
	
	
	public MTSAWrapperCompositeState(CompositeState target, GRControllerGoal<String> goal
			, LTSOutput output){
		super(output);

		this.target	= target;
		this.goal			= goal;
		
		start();
	}
	
	@Override
	protected CompositeState buildCompositeState() {
		String[] elements	= this.target.composition.getAlphabet();
		for(int i = 0; i < elements.length; i++){
			if(!(elements[i].equals(MTSConstants.TAU)))
				actions.add(elements[i]);
		}	
		
		return this.target;
	}
}
