package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser;

import java.util.List;
import java.util.Map;

public class DPA {
    public String formula;
    public int numStates;
    public int numEdges;
    public String acceptanceCondition;
    public boolean isDeterministic;
    public List<String> aps;                    // ORDEN IMPORTANTE: índices en BoolExpr.AP referencian esta lista
    public Map<Integer, DPAState> states;
    public List<DPATransition> transitions;
    public int[] priorityByState;               // c(q) para cada estado q  (state-based parity)
    public    int maxPriority;

    public int numStates() {
        return numStates;
    }
}

