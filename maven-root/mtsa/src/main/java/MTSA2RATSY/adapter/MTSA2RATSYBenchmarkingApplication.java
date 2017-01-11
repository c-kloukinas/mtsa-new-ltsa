package MTSA2RATSY.adapter;


public class MTSA2RATSYBenchmarkingApplication {
	
	public static String CONTROLLER_NAME	= "Controller";
	
	public static String GOAL_NAME			= "Goal";
	
	protected static MTSA2RATSYAdapter adapter;
	
	
	public static void main(String[] args) {
		if(args.length != 2){
			System.out.println("You should provide input file name, output file name");
			return;
		}
		
		adapter = new MTSA2RATSYAdapter();
		
		String inputFileName	= args[0];
		String outputFileName	= args[1];
		
		MTSAAdapterConfiguration plainConfiguration = new MTSAAdapterConfiguration();
		plainConfiguration.runCount = 10;
		plainConfiguration.useKApproximation = false;
		plainConfiguration.useStripsOptimization = false;
		
		MTSAAdapterConfiguration stripsConfiguration = new MTSAAdapterConfiguration();
		stripsConfiguration.runCount = 10;
		stripsConfiguration.useKApproximation = false;
		stripsConfiguration.useStripsOptimization = true;
		
		MTSAAdapterConfiguration kConfiguration = new MTSAAdapterConfiguration();
		kConfiguration.runCount = 10;
		kConfiguration.useKApproximation = true;
		kConfiguration.useStripsOptimization = false;		
		
		MTSAAdapterConfiguration fullConfiguration = new MTSAAdapterConfiguration();
		fullConfiguration.runCount = 10;
		fullConfiguration.useKApproximation = true;
		fullConfiguration.useStripsOptimization = true;				
		
		adapter.runMTSA2RATSYExample(inputFileName, CONTROLLER_NAME, GOAL_NAME
				, outputFileName, outputFileName + ".simpl", plainConfiguration);
		adapter.runMTSA2RATSYExample(inputFileName, CONTROLLER_NAME, GOAL_NAME
				, outputFileName, outputFileName + ".simpl", stripsConfiguration);
		adapter.runMTSA2RATSYExample(inputFileName, CONTROLLER_NAME, GOAL_NAME
				, outputFileName, outputFileName + ".simpl", kConfiguration);
		adapter.runMTSA2RATSYExample(inputFileName, CONTROLLER_NAME, GOAL_NAME
				, outputFileName, outputFileName + ".simpl", fullConfiguration);		
	
	}
	
}
