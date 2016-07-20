package MTSA2RATSY.adapter;

public class MTSA2RATSYApplication {

	public static void main(String[] args) {
		MTSAWrapper wrapper		= new MTSAWrapper("src/test/java/RATSY2MTSA/2012-Biscotti.lts", "C", "G1");
		SymbolicBuilder builder	= new SymbolicBuilder(wrapper);
		builder.buildSpecification();
		
		
		
		builder.saveSpecification("target/classes/MTSA2RATSY/results/biscotti.xml");
	}

}
