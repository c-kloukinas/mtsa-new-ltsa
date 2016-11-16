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
		
		adapter.runMTSA2RATSYExample(inputFileName, CONTROLLER_NAME, GOAL_NAME
				, outputFileName, outputFileName + ".simpl", true, false, false, false);

	
	}
	
}
