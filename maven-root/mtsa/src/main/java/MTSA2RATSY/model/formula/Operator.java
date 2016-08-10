package MTSA2RATSY.model.formula;

import MTSA2RATSY.model.IRATSYSpecification;
import MTSA2RATSY.util.RATSYSanitizer;

public class Operator implements IRATSYSpecification{
	protected String id;
	
	public String getID(){
		return id;
	}
	
	public Operator(String id){
		this.id	= RATSYSanitizer.getInstance().sanitize(id);
	}

	@Override
	public String getDescription() {
		return id;
	}

	@Override
	public String getXMLDescription() {
		return "<id>"+ RATSYSanitizer.getInstance().sanitize(id) +"</id>";
	}
}
