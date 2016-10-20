package MTSA2RATSY.model;

public class MTSAAction {
	protected String name;
	protected boolean controllable;
	
	public String getName(){ return name; }
	public boolean isControllable(){ return controllable; }
	
	public MTSAAction(String name, boolean controllable){
		this.name			= name;
		this.controllable	= controllable;
	}
}
