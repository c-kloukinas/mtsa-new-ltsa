package MTSA2RATSY.model.formula;

public class BooleanNode extends FormulaNode {

	protected boolean value;
	
	public BooleanNode(boolean value){
		this.value		= value;
	}
	
	@Override
	public String getDescription() {
		return this.value? "TRUE" : "FALSE";
	}

	@Override
	public String getXMLDescription() {
		// TODO Auto-generated method stub
		return "<node>" + getDescription() + "</node>";
	}

}
