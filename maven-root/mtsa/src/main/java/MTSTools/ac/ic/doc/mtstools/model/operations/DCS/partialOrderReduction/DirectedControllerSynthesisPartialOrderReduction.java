package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.partialOrderReduction;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedWithIllegalLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Statistics;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class DirectedControllerSynthesisPartialOrderReduction<State, Action> {
    List<MarkedWithIllegalLTSImpl<State, Action>> ltss;
    Set<Action> controllables;
    //result
    MarkedWithIllegalLTSImpl<Long,Action> director;
    //For each j: min i such that E_i and E_j are isomorphic
    List<Integer> isomorphismGroup;
    //For each j: if j != isomorphismGroup[j] = i: f_a[j] contains a biyective function that shows that E_i and E_j are isomorphic
    List<Map<Action,Action>> f_a;
    List<Map<Action,Action>> f_a_inverse;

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

    //Decides if components E_i and E_j are isomorphic
    //In case they are it computes the renaming function for the actions and renames the states of E_j to satisfy that equivalent states are represented with the same number in both components
    private boolean areIsomorphic(int i, int j){
        if(!satisfyEasyToCheckNecessaryConditionsForIsomorphism(i,j)) return false;

        //iterar sobre biyecciones de (A_E_i - A_E_j) en (A_E_j - A_E_i) a ver si alguna sirve

        return false;
    }

    private boolean satisfyEasyToCheckNecessaryConditionsForIsomorphism(int i, int j){
        MarkedWithIllegalLTSImpl<State, Action> E_i = ltss.get(i), E_j= ltss.get(j);

        if(E_i.getStates().size() != E_j.getStates().size()) return false;
        if(E_i.getIllegalStates().size() != E_j.getIllegalStates().size()) return false;
        if(E_i.getMarkedStates().size() != E_j.getMarkedStates().size()) return false;
        if(E_i.getTransitionsNumber() != E_j.getTransitionsNumber()) return false;
        //tmb chequear que los grados de los estados sean iguales?
        if(E_i.getActions().size() != E_j.getActions().size()) return false;
        Set<Action> leftControllable = E_i.getActions();
        leftControllable.removeAll(E_j.getActions()); //chequear si no modifica las acciones de E_i
        leftControllable.retainAll(controllables);
        Set<Action> rightControllable = E_j.getActions();
        rightControllable.removeAll(E_i.getActions()); //chequear si no modifica las acciones de E_j
        rightControllable.retainAll(controllables);
        if(leftControllable.size() != rightControllable.size()) return false;

        return true;
    }

    public Statistics getStatistics() {
        return statistics;
    }
}
