package ltsa.lts;

public class LegalityAnalyser extends Analyser {

    private int targetMachineIndex;
	private int sourceMachineIndex;
	private LabelSet actionSet;

	public LegalityAnalyser(CompositeState cs, LTSOutput output, int source, int target, LabelSet actionSet) {
        super(cs, output, null);
        this.sourceMachineIndex = source;
        this.targetMachineIndex = target;
        this.actionSet = actionSet;
    }

    public CompositionEngine getCompositionEngine() {
		return new DFSLegalCompositionEngine(coder, sourceMachineIndex, targetMachineIndex, actionSet);
	}
    
}
