package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.partialOrderReduction.generalization;

import java.util.*;

public class IsomorphicGroup<State, Action> {

    //Estas son todas las funciones f_s_K_(representative -> j)
    private final Map<Integer,IsomorphicFunctions<State, Action>> functionsMap;
    private final ArrayList<Integer> members;
    private final Integer representative;


    public IsomorphicGroup(Map<Integer, IsomorphicFunctions<State, Action>> functionsMap,  ArrayList<Integer> members, Integer representative) {
        this.functionsMap = functionsMap;
        this.members = members;
        this.representative = representative;
    }

    ///Esta función toma un componente E_i, un componente E_j, un componente E_k y un estado s de K y devuelve f_s_k_(i->j)(s)
    /// Hay 4 casos posibles, o s de alguna manera "pertenece" a E_i, o "pertenece" a E_j, o "pertenece" al representante o "no pertenece" a ninguno
    /// Qué quiere decir pertenecer? que si le aplico f entonces cambia el valor. También quire decir que s está relacionado con el estado de alguno.
    /// Depende a quién pertenezca s tengo que hacer el orden de las funciones, si s pertenece a E_j y primero le aplico functions.get(E_i).getF_s_k().apply(E_k, s) (es decir de E_i al representante), entonces s no va a cambiar
    /// y después cuando aplique functions.get(E_j).getF_s_k().apply(E_k, equivalent_to_s_in_representative) me va a devolver el equivalente en el representante y no en j
    /// Si pertence al representante entonces tengo que hacer otra cosa
    /// Por eso es que este código es así de raro
    public State getEquivalentState(Integer E_i, Integer E_j, Integer E_k, State s){

        //Si "no pertenece" a ninguno de los dos devuelvo el mismo estado
        if (functionsMap.get(E_i).getF_s_k().apply(E_k, s) == functionsMap.get(E_j).getF_s_k().apply(E_k, s))
            return s;

        //Si los dos son distintos entonces "pertenece" al representante y voy a mandarme una macana
        if (functionsMap.get(E_i).getF_s_k().apply(E_k, s) != s && functionsMap.get(E_j).getF_s_k().apply(E_k, s) != s)
            return s;

        //Si pertenece a E_i, entonces primero lo paso de E_i al representante y después del representante a E_j
        if(functionsMap.get(E_i).getF_s_k().apply(E_k, s) != s){
            var s_in_representative = functionsMap.get(E_i).getF_s_k().apply(E_k, s);
            return functionsMap.get(E_j).getF_s_k().apply(E_k, s_in_representative);
        }

        //Si no entonces pertenece a E_j, hago lo mismo pero al revés
        var s_in_representative = functionsMap.get(E_j).getF_s_k().apply(E_k, s);
        return functionsMap.get(E_i).getF_s_k().apply(E_k, s_in_representative);
    }

    public ArrayList<Integer> getMembers() {
        return members;
    }

    //Dada una acción de E_i o de E_j te da la equivalente en el otro, pasa lo mismo que con getEquivalentState
    public Action getEquivalentAction(Integer E_i, Integer E_j, Action l){

        //Si E_i es el representante entonces devuelvo el equivalente para E_j
        if (E_i.equals(representative))
            return applyF_aOrLIfNull(E_j,l);

        //Si E_j es el representante entonces devuelvo el equivalente para E_i
        if (E_j.equals(representative))
            return applyF_aOrLIfNull(E_j,l);

        //En este caso la acción es del representante, entonces tengo que devolver esa misma, devolver otra sería un error
        if (applyF_a(E_i, l) != null && applyF_a(E_j, l) != null)
            return l;

        //Si no pertenece a ninguno de los dos entonces ni al representante devuelvo l
        if (applyF_a(E_i, l) == null && applyF_a(E_j, l) == null)
            return l;

        var equivalentInRepresentative = applyF_a(E_i, l);
        //Quiere decir que l pertenece a E_i, devuelvo la equivalente en E_j
        if (equivalentInRepresentative != null)
            return applyF_a(E_j, equivalentInRepresentative);

        //Si no entro en ninguno de los casos anteriores entonces sí o sí tiene que pertenecer a E_j
        equivalentInRepresentative = applyF_a(E_j, l);
        return applyF_a(E_i, equivalentInRepresentative);

    }

    private Action applyF_a(Integer k, Action l){
        return functionsMap.get(k).getF_a().apply(l);
    }

    private Action applyF_aOrLIfNull(Integer k, Action l){
        return Optional.ofNullable(applyF_a(k,l)).orElse(l);
    }

    //Precondición, que E_i y E_j pertenecen a los miembros
    public ArrayList<State> swap(ArrayList<State> componentStates, Integer E_i, Integer E_j) {
        var swapped = new ArrayList<State>(componentStates.size());
        for(int k = 0; k < componentStates.size(); k++){
            State ep;
            if(k == E_i)
                ep = componentStates.get(E_j);
            else if(k == E_j)
                ep = componentStates.get(E_i);
            else {
                ep = getEquivalentState(E_i, E_j, k, componentStates.get(k));
            }
            swapped.add(ep);
        }
        return swapped;
    }

}
