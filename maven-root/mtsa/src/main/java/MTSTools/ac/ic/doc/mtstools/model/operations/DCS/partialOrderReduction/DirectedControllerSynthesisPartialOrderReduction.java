package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.partialOrderReduction;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedWithIllegalLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Statistics;

import java.util.List;
import java.util.Set;

public class DirectedControllerSynthesisPartialOrderReduction<State, Action> {
    List<MarkedWithIllegalLTSImpl<State, Action>> ltss;

    Set<Action> controllables;

    //result
    MarkedWithIllegalLTSImpl<Long,Action> director;

    private Statistics statistics = new Statistics();

    public LTS<Long,Action> synthesize(
            List<MarkedWithIllegalLTSImpl<State, Action>> inputLTSs,
            Set<Action> inputControllable){
        ltss = inputLTSs;
        controllables = inputControllable;

        //armar MarkedWithIllegalLTSImpl planta compacta

        //resolver en la compacta

        //expandir la compacta para obtener el director posta (usando isomorfismos encontrados al principio)

        return director;
    }

    public Statistics getStatistics() {
        return statistics;
    }
}
