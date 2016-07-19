package MTSA2RATSY.adapter;

public class MTSA2RATSYApplication {

	public static void main(String[] args) {
		MTSAWrapper wrapper		= new MTSAWrapper("target/classes/ltsa/dist/examples/2012-Biscotti.lts", "C", "G1");
		SymbolicBuilder builder	= new SymbolicBuilder(wrapper);
		builder.buildSpecification();
		builder.saveSpecification("target/classes/MTSA2RATSY/results/biscotti.xml");
	}

}
