package ltsa.lts;

public interface LTSInput {
      char nextChar();
	char backChar();
	int getMarker();

	// >>> AMES: Enhanced Modularity
	void resetMarker();
	// <<< AMES
}