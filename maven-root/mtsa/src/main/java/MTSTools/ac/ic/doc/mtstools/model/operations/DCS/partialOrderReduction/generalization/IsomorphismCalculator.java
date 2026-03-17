package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.partialOrderReduction.generalization;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MarkedWithIllegalLTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedWithIllegalLTSImpl;

import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class IsomorphismCalculator {

    public static <State, Action> Optional<Function<Action, Action>> areIsomorphicWithoutContext(MarkedWithIllegalLTS<State, Action> E_i, MarkedWithIllegalLTS<State, Action> E_j, Set<Action> controllableActions) {

        //Chequeo condiciones básicas para ver si son isomorfos
        if (!canBeIsomorphs(E_i, E_j))
            return Optional.empty();


        //Si una Acción l pertenece tanto a E_j como a E_i => f_a(l) = f_a_inversa(l) = l
        //Ya inicializo f_a con estos valores para descartar casos donde no son isomorfos en este paso y ahorrarme verlo más adelante
        var f_a = new HashMap<Action,Action>();

        for(Action l :  E_i.getActions()){
            if(E_j.getActions().contains(l))
                f_a.put(l, l);
        }

        //Esta parte de la función se aprovecha de que ltss isomorfos tienen las mismas acciones pero con distintos índices por así decirlo. Entonces si las ordenas lexicográficamente, ya te da f_a automáticamente
        //Es mucho más rápido que calcular todas las posibilidades
        //Si no anda esto entonces sí pruebo todas.
        //Seteo f_a usando la trampa del orden lexicográfico
        var E_i_actions_in_order = new TreeSet<>(E_i.getActions());
        var E_j_actions_in_order = new TreeSet<>(E_j.getActions());

        Iterator<Action> it_i = E_i_actions_in_order.iterator();
        Iterator<Action> it_j = E_j_actions_in_order.iterator();

        //Acá es innecesario chequear los dos, la precondición me dice que tienen que tener el mismo tamaño
        while (it_i.hasNext() && it_j.hasNext()) {
            Action action_i = it_i.next();
            Action action_j = it_j.next();

            //Si ya estaba definida y no coincide con lo que debería entonces no son isomorfos
            if (f_a.containsKey(action_i) && !f_a.get(action_i).equals(action_j))
                return Optional.empty();
            //Si una es controlable y la otra no, entonces no son isomorfos
            if(controllableActions.contains(action_i) != controllableActions.contains(action_j))
                return Optional.empty();

            f_a.put(action_i, action_j);
            f_a.put(action_j, action_i);
        }

        if (faIsValid(E_i, E_j, f_a))
            return Optional.of(f_a::get);

        //Sino reinicio f_a y pruebo todas las opciones posibles
        f_a = new HashMap<>();
        var unmapped_i = new ArrayList<Action>();
        var unmapped_j = new ArrayList<Action>();

        // Las acciones compartidas deben mapearse a sí mismas
        for (Action l : E_i.getActions()) {
            if (E_j.getActions().contains(l)) {
                f_a.put(l, l);
            } else {
                unmapped_i.add(l);
            }
        }
        for (Action l : E_j.getActions()) {
            if (!E_i.getActions().contains(l))
                unmapped_j.add(l);
        }

        if (unmapped_i.size() != unmapped_j.size()) return Optional.empty();

        return tryAllActionBijections(E_i, E_j, controllableActions, f_a, unmapped_i, unmapped_j, 0);
    }

    // Prueba recursivamente todas las asignaciones posibles de acciones exclusivas de E_i a acciones exclusivas de E_j
    private static <State, Action> Optional<Function<Action, Action>> tryAllActionBijections(
            MarkedWithIllegalLTS<State, Action> E_i, MarkedWithIllegalLTS<State, Action> E_j,
            Set<Action> controllableActions,
            HashMap<Action, Action> f_a,
            List<Action> unmapped_i, List<Action> unmapped_j, int idx) {



        if (idx == unmapped_i.size()) {
            return faIsValid(E_i, E_j, f_a)
                    ? Optional.of(f_a::get)
                    : Optional.empty();
        }

        Action l_i = unmapped_i.get(idx);
        for (Action l_j : new ArrayList<>(unmapped_j)) {
            if(f_a.containsKey(l_j)) continue;

            if (controllableActions.contains(l_i) != controllableActions.contains(l_j)) continue;

            f_a.put(l_i, l_j);
            f_a.put(l_j, l_i);

            var result = tryAllActionBijections(E_i, E_j, controllableActions, f_a, unmapped_i, unmapped_j, idx + 1);
            if (result.isPresent()) return result;

            f_a.remove(l_i);
            f_a.remove(l_j);
        }


        return Optional.empty();
    }


    private static <State, Action> boolean faIsValid(MarkedWithIllegalLTS<State, Action> E_i, MarkedWithIllegalLTS<State, Action> E_j, HashMap<Action, Action> f_a) {
        //Calculo f_s a partir de esta f_a
        var f_s = new HashMap<State, State>();
        f_s.put(E_i.getInitialState(), E_j.getInitialState());

        var toProcess = new ArrayDeque<State>();
        toProcess.add(E_i.getInitialState());

        while(!toProcess.isEmpty()){
            State ei = toProcess.poll();
            State ej = f_s.get(ei);

            BinaryRelation<Action, State> eiTransition = E_i.getTransitions(ei);
            BinaryRelation<Action, State> ejTransitions = E_j.getTransitions(ej);

            for (Pair<Action, State> transition : eiTransition){
                Action l = transition.getFirst();
                State eip = transition.getSecond();

                Action fl = f_a.get(l);

                //Podría tener más de uno, braier no hace nada al respecto así que yo tampoco xd
                Optional<State> ejpOpt = ejTransitions.getImage(fl).stream().findFirst();
                if (!ejpOpt.isPresent())
                    return false;
                var ejp = ejpOpt.get();

                //Si no tiene definido f_s entonces se lo defino y lo mando a procesar
                if(!f_s.containsKey(eip)){
                    toProcess.add(eip);
                    f_s.put(eip, ejp);
                }

                //Si tiene definido y no coincide con ejp entonces no son isomorfos
                else if (!f_s.get(eip).equals(ejp))
                    return false;

                //Si tiene definido y coincide con ejp no hago nada
            }
        }
        return true;
    }

    //En esta función reviso si cumplen las cosas básicas para ser isomorfos
    private static <State, Action> boolean canBeIsomorphs(MarkedWithIllegalLTS<State, Action> E_i, MarkedWithIllegalLTS<State, Action> E_j){

        //Tienen que tener la misma cantidad de estados
        if(E_i.getStates().size() != E_j.getStates().size())
            return false;

        //Tienen que tener la misma cantidad de estados ilegales
        if(E_i.getIllegalStates().size()  != E_j.getIllegalStates().size())
            return false;

        //Tienen que tener la misma cantidad de estados marcados
        if(E_i.getMarkedStates().size() != E_j.getMarkedStates().size())
            return false;

        //Tienen que tener la misma cantidad de acciones
        if(E_i.getActions().size() != E_j.getActions().size())
            return false;

        //Tienen que tener la misma cantidad de transiciones
        if(E_i.getTransitions().size() != E_j.getTransitions().size())
            return false;

        //Chequeo algunas cosas más que me da paja chequear más adelante
        //Tienen el mismo estado inicial
        if(E_i.getInitialState() !=  E_j.getInitialState())
            return false;

        for(State s :  E_i.getStates()){
            if(!E_j.getStates().contains(s))
                return false;
            if(E_i.isIllegal(s) != E_j.isIllegal(s))
                return false;
            if(E_i.isMarked(s) != E_j.isMarked(s))
                return false;
            if(E_i.getTransitions(s).size() != E_j.getTransitions(s).size())
                return false;
        }

        return true;
    }

    public static <State, Action> Optional<Function<State, State>> cantDifferBetween(MarkedWithIllegalLTS<State, Action> E_k, MarkedWithIllegalLTS<State, Action> E_i, MarkedWithIllegalLTS<State, Action>  E_j, Function<Action, Action> f_a) {

        Map<Action, Action> f_a_k = new HashMap<>();

        boolean sharesActionsWithIOrJ = false;
        for(Action l :   E_k.getActions()){
            if(E_i.getActions().contains(l) ||  E_j.getActions().contains(l)){
                f_a_k.put(l, f_a.apply(l));
                sharesActionsWithIOrJ = true;
            }
            else
                f_a_k.put(l,l);
        }

        //Si pasa esto entonces E_k "no conoce" ni a E_i ni a E_j, por ende la función f_s_k(i->j) es la identidad
        if (!sharesActionsWithIOrJ)
            return Optional.of(state -> state);

        Map<State, State> f_s_k = new HashMap<>();

        Set<State> visited = new HashSet<>();
        Deque<State> toVisit = new ArrayDeque<>();
        toVisit.push(E_k.getInitialState());
        f_s_k.put(E_k.getInitialState(), E_k.getInitialState());

        while(!toVisit.isEmpty()){
            State current =  toVisit.pop();

            BinaryRelation<Action, State> currentTransitions = E_k.getTransitions(current);
            BinaryRelation<Action, State> f_s_currentTransitions = E_k.getTransitions(f_s_k.get(current));

            for (var trans : currentTransitions) {

                Action action = trans.getFirst();
                State nextState = trans.getSecond();

                var possible = f_s_currentTransitions.stream()
                        .filter(pair -> f_a_k.get(action).equals(pair.getFirst()) && E_k.isMarked(pair.getSecond()) == E_k.isMarked(nextState) && E_k.isIllegal(nextState) == E_k.isIllegal(pair.getSecond()))
                        .map(Pair::getSecond)
                        .findAny();

                if(!possible.isPresent())
                    return Optional.empty();

                State possibleValue = possible.get();

                if(f_s_k.containsKey(nextState) && f_s_k.get(nextState) != possibleValue)
                    return Optional.empty();

                f_s_k.put(nextState, possibleValue);

                if (!visited.contains(trans.getSecond())) {
                    visited.add(trans.getSecond());
                    toVisit.push(trans.getSecond());
                }
            }
        }

        return Optional.of(f_s_k::get);
    }

    //Esto me devuelve la función que me dice que estado de k corresponde si swapeo i por j de alguna manera f_s_k_(i -> j)
    public static <State, Action> Optional<IsomorphicFunctions<State, Action>> areIsomorphic(ArrayList<MarkedWithIllegalLTS<State, Action>> ltss, int i, int  j, Set<Action> controllableActions) {

        MarkedWithIllegalLTS<State, Action> E_i = ltss.get(i);
        MarkedWithIllegalLTS<State, Action> E_j = ltss.get(j);

        Optional<Function<Action, Action>> possible_f_a = areIsomorphicWithoutContext(E_i, E_j, controllableActions);
        if(!possible_f_a.isPresent())
            return Optional.empty();

        Function<Action, Action> f_a = possible_f_a.get();

        //Renombro E_j para que coincida con E_i
        State initial = E_i.getInitialState();
        MarkedWithIllegalLTS<State, Action> Ep = new MarkedWithIllegalLTSImpl<>(initial);
        Ep.addStates(E_i.getStates());
        for(State s : E_i.getMarkedStates()) Ep.mark(s);
        for(State s : E_i.getIllegalStates()) Ep.makeIllegal(s);
        Ep.addActions(E_j.getActions());
        for(State s1 : E_i.getStates()){
            for(Pair<Action,State> trans : E_i.getTransitions(s1)){
                Action l = trans.getFirst();
                State s2 = trans.getSecond();
                Ep.addTransition(s1,f_a.apply(l),s2);
            }
        }

        ltss.set(j, Ep);
        E_j = Ep;


        List<Function<State, State>> listOfFunctions = new ArrayList<>();

        for(int k = 0; k < ltss.size(); k++){
            //Agrego esto solo para poder acceder al elemento k sin hacer nada raro
            if(k == i || k == j)
                listOfFunctions.add(null);

            else {
                var possible_f_s_k = cantDifferBetween(ltss.get(k),  E_i, E_j, f_a);
                if(!possible_f_s_k.isPresent())
                    return Optional.empty();
                listOfFunctions.add(possible_f_s_k.get());
            }
        }

        BiFunction<Integer, State, State> fsk_i_j = (k, e) -> {
            var f = listOfFunctions.get(k);
            //Si f es null quiere decir que k = i o a j
            if (f == null)
                return e;

            return f.apply(e);
        };

        return Optional.of(new IsomorphicFunctions<>(fsk_i_j, f_a));
    }

    public static <State, Action> List<IsomorphicGroup<State, Action>> computeIsomorphisms(ArrayList<MarkedWithIllegalLTS<State, Action>> ltss, Set<Action> controllableActions){

        List<IsomorphicGroup<State, Action>> isomorphismGroups = new ArrayList<>();

        LinkedList<Integer> toProcess = IntStream.rangeClosed(0, ltss.size()-1)
                .boxed()
                .collect(Collectors.toCollection(LinkedList::new));

        while(!toProcess.isEmpty()){
            var current = toProcess.poll();

            //En este Map voy a guardar todas las funciones f_s_k_(current -> j)
            HashMap<Integer, IsomorphicFunctions<State, Action>> functions = new HashMap<>();
            ArrayList<Integer> members = new ArrayList<>(List.of(current));

            //Agrego la función de current a current
            functions.put(current, new IsomorphicFunctions<>(((E_k, s) -> s), (l -> l)));

            Iterator<Integer> it =  toProcess.iterator();
            while(it.hasNext()){
                var j = it.next();
                var optionalFunction = areIsomorphic(ltss,current,j,controllableActions);
                if (optionalFunction.isPresent()) {
                    functions.put(j, optionalFunction.get());
                    members.add(j);
                    it.remove();
                }
            }

            //Creo el grupo de isomorfismo si tiene más de un miembro, sino no tiene sentido
            if(members.size() > 1){
                var group = new IsomorphicGroup<>(functions, members, current);
                isomorphismGroups.add(group);
            }
        }
        return isomorphismGroups;
    }
}
