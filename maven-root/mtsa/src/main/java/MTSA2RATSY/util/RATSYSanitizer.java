package MTSA2RATSY.util;

public class RATSYSanitizer {
	private static RATSYSanitizer instance;
	
	public static RATSYSanitizer getInstance(){
		if(instance == null)
			instance	= new RATSYSanitizer();
		return instance;
	}
	
	public String sanitize(String value){ return value.replace("@", "AT_").replaceAll("\\.", "__");}
}
