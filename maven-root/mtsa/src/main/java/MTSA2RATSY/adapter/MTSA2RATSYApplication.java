package MTSA2RATSY.adapter;

public class MTSA2RATSYApplication {

	public static void main(String[] args) {
		runExample("src/test/java/RATSY2MTSA/2012-Biscotti.lts", "C", "G1", "src/test/java/RATSY2MTSA/2012-Biscotti.xml","src/test/java/RATSY2MTSA/2012-Biscotti.symb");
		runExample("src/test/java/RATSY2MTSA/simple.lts", "C", "G1", "src/test/java/RATSY2MTSA/simple.xml","src/test/java/RATSY2MTSA/simple.symb");
		runExample("src/test/java/RATSY2MTSA/more_simple.lts", "C", "G1", "src/test/java/RATSY2MTSA/more_simple.xml","src/test/java/RATSY2MTSA/more_simple.symb");
	}
	
	protected static void runExample(String inputFileLocation, String controllerName, String controllerGoal
			, String outputFileLocation, String simplifiedOutputFileLocation){
		MTSAWrapper wrapper		= new MTSAWrapper(inputFileLocation, controllerName, controllerGoal);
		SymbolicBuilder builder	= new SymbolicBuilder(wrapper);
		builder.buildSpecification(outputFileLocation, simplifiedOutputFileLocation);
		
	}

}
