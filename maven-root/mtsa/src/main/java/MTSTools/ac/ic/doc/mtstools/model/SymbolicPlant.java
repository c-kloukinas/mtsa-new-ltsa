package MTSTools.ac.ic.doc.mtstools.model;

import net.sf.javabdd.BDD;
import net.sf.javabdd.BDDFactory;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface SymbolicPlant {
    BDDFactory getFactory();

    BDD encodeInitialState(List<Long> initialStatesOfLTSs);
    BDD getComposedTransitions();
    Set<String> getAllActions();

    // Quiero borrar estas tres
    int[] getStateVars();
    int[] getNextStateVars();
    int[] getLblVars();

    BDD sourceToTarget(BDD sourceStates);
    BDD sourceStates(BDD transitions);
    BDD getLabelEncoding(String label);
    String decodeLabel(BDD label);

    List<BDD> getJi_sys();
    List<BDD> getJi_env();

    BDD pipelinePreImage(BDD and);
}
