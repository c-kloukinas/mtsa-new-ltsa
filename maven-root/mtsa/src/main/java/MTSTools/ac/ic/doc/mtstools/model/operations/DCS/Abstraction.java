package MTSTools.ac.ic.doc.mtstools.model.operations.DCS;

/**
 * Abstract class for abstractions.
 */
interface Abstraction<State, Action> {
    void eval(Compostate<State, Action> compostate);
}
