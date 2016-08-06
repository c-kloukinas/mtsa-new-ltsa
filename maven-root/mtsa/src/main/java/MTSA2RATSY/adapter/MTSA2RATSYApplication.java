package MTSA2RATSY.adapter;

public class MTSA2RATSYApplication {

	public static void main(String[] args) {
		/*
		runMTSA2RATSYExample("src/test/java/RATSY2MTSA/2012-Biscotti.lts", "C", "G1", "src/test/java/RATSY2MTSA/2012-Biscotti.xml","src/test/java/RATSY2MTSA/2012-Biscotti.symb",true);
		runMTSA2RATSYExample("src/test/java/RATSY2MTSA/simple.lts", "C", "G1", "src/test/java/RATSY2MTSA/simple.xml","src/test/java/RATSY2MTSA/simple.symb",true);
		runMTSA2RATSYExample("src/test/java/RATSY2MTSA/more_simple.lts", "C", "G1", "src/test/java/RATSY2MTSA/more_simple.xml","src/test/java/RATSY2MTSA/more_simple.symb",true);
		runMTSA2RATSYExample("src/test/java/RATSY2MTSA/tv_controller.lts", "CONTROLLER", "SPEC", "src/test/java/RATSY2MTSA/tv_controller.xml","src/test/java/RATSY2MTSA/tv_controller.symb",true);
		runMTSA2RATSYExample("src/test/java/RATSY2MTSA/tv_controller_partial_obs.lts", "CONTROLLER", "SPEC", "src/test/java/RATSY2MTSA/tv_controller_partial_obs.xml","src/test/java/RATSY2MTSA/tv_controller_partial_obs.symb",true);		
		runMTSA2RATSYExample("src/test/java/RATSY2MTSA/tv_controller_partial_obs_2.lts", "CONTROLLER", "SPEC", "src/test/java/RATSY2MTSA/tv_controller_partial_obs_2.xml","src/test/java/RATSY2MTSA/tv_controller_partial_obs_2.symb",true);
		runMTSA2RATSYExample("src/test/java/RATSY2MTSA/t_strong_fairness.lts", "C", "G1", "src/test/java/RATSY2MTSA/t_strong_fairness.xml","src/test/java/RATSY2MTSA/t_strong_fairness.symb",true);
		*/
		
		runRATSY2MTSAExample("src/test/java/RATSY2MTSA/t_strong_fairness.conflicts", "src/test/java/RATSY2MTSA/t_strong_fairness.conflicts.lts");
	}
	
	protected static void runMTSA2RATSYExample(String inputFileLocation, String controllerName, String controllerGoal
			, String outputFileLocation, String simplifiedOutputFileLocation, boolean wholeEnvironment){
		MTSAWrapper wrapper		= new MTSAWrapper(inputFileLocation, controllerName, controllerGoal);
		SymbolicBuilder builder	= new SymbolicSynchronousBuilder(wrapper);
		builder.buildSpecification(outputFileLocation, simplifiedOutputFileLocation);
	}

	protected static void runRATSY2MTSAExample(String inputFileLocation, String outputFileLocation){
		AutomataWriter writer	= new AutomataWriter(inputFileLocation);
		writer.writeAutomata(outputFileLocation);
	}	
	
}
