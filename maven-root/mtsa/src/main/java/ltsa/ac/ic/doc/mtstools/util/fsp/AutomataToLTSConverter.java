package ltsa.ac.ic.doc.mtstools.util.fsp;

import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import ltsa.lts.CompactState;

public class AutomataToLTSConverter {

    private static AutomataToLTSConverter instance;
    private LTSImpl<Long, String> lts;

    private AutomataToLTSConverter() {}

    public static AutomataToLTSConverter getInstance() {
        if (instance == null) {
            instance = new AutomataToLTSConverter();
        }
        return instance;
    }

    public LTSImpl<Long, String> convert(CompactState automata)
    {
        this.lts = new LTSImpl<>(0L);
        for(int i = 1; i < (automata.states.length -1); i++)
            this.lts.addState((long) i);
        this.addActions(automata.getAlphabet());

        //TODO add transitions
        return this.lts;
    }

    public void addActions(String[] alphabet)
    {
        for (String action: alphabet) {
            this.lts.addAction(action);
        }
    }
}
