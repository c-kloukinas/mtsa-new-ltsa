package ltsa.lts;

public interface StateMap {
	
	int get(byte[] state);
	void add(byte[] state) throws UnsupportedOperationException;
	void add(byte[] state, int depth) throws UnsupportedOperationException;
	void add(byte[] state, int action, byte[] parent) throws UnsupportedOperationException;	// tracing enabled version of add()
	boolean empty();
	byte[] getNextState();
	void markNextState(int stateNumber);
	boolean nextStateIsMarked();
	void removeNextState();
	boolean contains(byte[] state);
	int getNextStateNumber();
}
