package MTSA2RATSY.util;

import MTSTools.ac.ic.doc.mtstools.model.MTSConstants;

public class RATSYSanitizer {
	private static RATSYSanitizer instance;
	
	public static RATSYSanitizer getInstance(){
		if(instance == null)
			instance	= new RATSYSanitizer();
		return instance;
	}
	
	public String sanitize(String value){ return value.replaceAll("@", "AT_").replaceAll("\\.", "__").replaceAll(MTSConstants.TAU, "t_a_u");}
	public String sanitizeSignal(String value){ return sanitize(value).replaceAll("-", "neg_");}
}
