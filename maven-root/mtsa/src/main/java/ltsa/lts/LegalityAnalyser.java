package ltsa.lts;

import java.util.List;

public class LegalityAnalyser extends Analyser {

    private int targetMachineIndex;
	private int sourceMachineIndex;
	private List<String> actionSet;
	private DFSLegalCompositionEngine engine;

	public LegalityAnalyser(CompositeState cs, LTSOutput output, int source, int target, List<String> actionSet) {
        super(cs, output, null);
        this.sourceMachineIndex = source;
        this.targetMachineIndex = target;
        this.actionSet = actionSet;
        this.engine = new DFSLegalCompositionEngine(coder, sourceMachineIndex, targetMachineIndex, actionSet); 
    }

    public CompositionEngine getCompositionEngine() {
		return this.engine;
	}

	public boolean isLegal() {
		// TODO Auto-generated method stub
		return this.engine.isLegal();
	}
    
}
