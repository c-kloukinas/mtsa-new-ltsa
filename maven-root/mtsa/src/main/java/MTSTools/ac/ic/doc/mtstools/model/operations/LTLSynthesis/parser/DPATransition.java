package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser;

public class DPATransition {
    public int source;
    public int target;
    public BoolExpr condition;                  // árbol estructurado, no string
    public int acceptance;                      // redundante si parity es state-based, pero útil para debug
}
