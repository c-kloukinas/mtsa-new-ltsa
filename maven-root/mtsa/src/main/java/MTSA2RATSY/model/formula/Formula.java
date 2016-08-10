package MTSA2RATSY.model.formula;

import MTSA2RATSY.model.ControllableType;
import MTSA2RATSY.model.IRATSYSpecification;
import MTSA2RATSY.util.RATSYSanitizer;

public class Formula implements IRATSYSpecification {
	protected String 			id;
	protected FormulaNode		rootNode;
	protected ControllableType	type;
	
	public String getID(){
		return id;
	}
	
	public FormulaNode getRootNode(){
		return rootNode;
	}
	
	public ControllableType getType(){
		return type;
	}
	
	public Formula(String id, FormulaNode rootNode, ControllableType type){
		this.id			= RATSYSanitizer.getInstance().sanitize(id);
		this.rootNode	= rootNode;
		this.type		= type;
	}
	
	protected String getControllableDefinition(){
		return (type.isControllable())? "G" : "A"; 
	}
	
	@Override
	public String getDescription() {
		return id + "\t" + getControllableDefinition() + "\t" +  rootNode.getDescription().replaceAll(" ", "").replaceAll("&amp;", "&").replaceAll("&gt;", ">");
	}

	@Override
	public String getXMLDescription() {
		return "\t\t<requirement>\n\t\t\t<name>" + id + "</name>\n\t\t\t<property>" + rootNode.getDescription() 
			+ "</property>\n\t\t\t<kind>" + getControllableDefinition() + "</kind>\n\t\t\t"
			+ "<base_automaton_name></base_automaton_name>\n\t\t\t<notes></notes>\n\t\t\t<toggled>1</toggled>\n\t\t</requirement>\n";
	}

}
