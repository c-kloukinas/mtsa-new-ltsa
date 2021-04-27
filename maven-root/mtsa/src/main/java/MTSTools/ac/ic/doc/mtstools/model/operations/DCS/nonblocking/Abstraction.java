package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

/** Abstract class for abstractions. */
abstract class Abstraction<State, Action> {
    public abstract void eval(Compostate<State, Action> compostate);
}