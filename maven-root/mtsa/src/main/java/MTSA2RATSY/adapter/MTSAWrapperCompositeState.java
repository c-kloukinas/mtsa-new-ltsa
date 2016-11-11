package MTSA2RATSY.adapter;


import java.util.HashSet;
import java.util.Set;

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
		return this.target;
	}
	
	@Override
	protected Set<String> buildActions() {
		Set<String> actions	= new HashSet<String>();
		
		for(String action : environment.getActions()){
			actions.add(action);
		}
		
		return actions;
	}
}
