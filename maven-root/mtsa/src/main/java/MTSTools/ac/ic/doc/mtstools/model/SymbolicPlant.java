package MTSTools.ac.ic.doc.mtstools.model;

import net.sf.javabdd.BDD;
import net.sf.javabdd.BDDFactory;

import java.util.List;
import java.util.Set;

public interface SymbolicPlant {
    BDDFactory getFactory();
    BDD getComposedTransitions();

    int[] getStateVars();
    int[] getNextStateVars();
    int[] getLblVars();
    List<BDD> getJi_sys();
    List<BDD> getJi_env();
    BDD encodeInitialState(List<Long> initialStatesOfLTSs);
    List<SymbolicPlantMonolithic.SymbolicComponent> getComponents();
    Set<String> getAllActions();

}
