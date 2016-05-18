package ltsa.lts;

public interface CompositionEngine {
	void initialize();
	void teardown();
	
	StateMap getExploredStates();
	StackCheck getStackChecker();
	void add(byte[] state);
	void add(byte[] state, int depth);
	
	byte[] getNextState();
	void removeNextState();
	boolean nextStateIsMarked();
	
	void processNextState();
	
	String getExplorationStatistics();
	
	void setModelExplorerContext(ModelExplorerContext ctx);
	ModelExplorerContext getModelExplorerContext();
	
	boolean deadlockDetected();
	void setMaxStateGeneration(long maxStates);
	long getMaxStateGeneration();
	
	void pruneUnfinishedStates();
	
	void setOutput(LTSOutput output);
}
