package MTSA2RATSY.model.signal;

import MTSA2RATSY.model.IRATSYSpecification;
import MTSA2RATSY.util.RATSYSanitizer;
import MTSA2RATSY.model.ControllableType;

public class Signal implements IRATSYSpecification {

	protected ControllableType	type;
	protected SignalDataType	dataType;
	protected boolean			stateSignal;
	
	protected String			id;
	
	public String getID(){
		return id;
	}
	
	public ControllableType getType(){
		return type;
	}
	
	public SignalDataType getDataType(){
		return dataType;
	}
	
	public boolean isStateSignal(){
		return stateSignal;
	}
	
	public Signal(String id, boolean isControllable){
		this(id, isControllable, false);
	}
	
	public Signal(String id, boolean isControllable, boolean stateSignal){
		//boolean as default
		this(id, isControllable, 0, 1);
	}
	
	public Signal(String id, boolean isControllable, int lowerBound, int upperBound){
		this(id, isControllable, lowerBound, upperBound, false);
	}
	
	public Signal(String id, boolean isControllable, int lowerBound, int upperBound, boolean stateSignal){
		this.id			= id;
		if(!id.equals("-1"))
			this.id			= RATSYSanitizer.getInstance().sanitizeSignal(id);
		this.type		= new ControllableType(isControllable);
		this.dataType	= new SignalDataType(lowerBound, upperBound);
		this.stateSignal	= stateSignal;
	}
	
	@Override
	public String getDescription() {
		return id + "\t" + type.getDescription() + "\t" + dataType.getDescription();
	}

	@Override
	public String getXMLDescription() {
		// TODO Auto-generated method stub
		return "\t\t<signal>\n\t\t\t<name>" + id + "</name>\n" + this.type.getXMLDescription() + this.dataType.getXMLDescription()
			+ "\t\t\t<auto_signal value=\"False\"/>\n\t\t\t<notes></notes>\n\t\t</signal>\n";
	}

}
