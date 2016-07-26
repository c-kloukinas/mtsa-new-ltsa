package MTSA2RATSY.model.formula;


import MTSA2RATSY.model.signal.Signal;

public class SignalNode extends FormulaNode {

	protected Signal signal;
	
	public Signal getSignal(){
		return signal;
	}
	
	public SignalNode(Signal signal){
		this.signal	= signal;
	}
	
	@Override
	public String getDescription() {
		return signal.getID();
	}

	@Override
	public String getXMLDescription() {
		return "<signal>" + getDescription() + "</signal>";
	}

	@Override
	public boolean equals(Object obj) {
		if(!(obj instanceof SignalNode))
			return false;
		SignalNode otherNode	= (SignalNode)obj;
		
		return otherNode.getSignal().getID().equals(signal.getID());
	}
	
}
