package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.partialOrderReduction.generalization;

import java.util.function.BiFunction;
import java.util.function.Function;

public class IsomorphicFunctions<State, Action> {
    private final Function<Action, Action> f_a;
    private final BiFunction<Integer, State, State> f_s_k;

    public IsomorphicFunctions(BiFunction<Integer, State, State> f_s_k, Function<Action, Action> f_a) {
        this.f_a = f_a;
        this.f_s_k = f_s_k;
    }

    public Function<Action, Action> getF_a() {
        return f_a;
    }

    public BiFunction<Integer, State, State> getF_s_k() {
        return f_s_k;
    }
}
