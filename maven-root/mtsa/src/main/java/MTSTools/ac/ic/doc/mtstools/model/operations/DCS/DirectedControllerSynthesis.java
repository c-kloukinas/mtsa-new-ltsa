package MTSTools.ac.ic.doc.mtstools.model.operations.DCS;

import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.HashMap;
import java.util.List;
import java.util.Set;

public abstract class DirectedControllerSynthesis<State, Action> {
    @SuppressWarnings("unchecked")
    public abstract LTS<Long, Action> synthesize(
        List<String> names,
        List<LTS<State, Action>> ltss,
        Set<Action> controllable,
        boolean reachability,
        List<LTS<State,Action>> LTSformulas);

    public abstract Statistics getStatistics();

    List<HashMap<State, String>> ltssStateNames;
    public void setLTSStateNames(List<HashMap<State, String>> ltssStateNames){
        this.ltssStateNames = ltssStateNames;
    }
}
