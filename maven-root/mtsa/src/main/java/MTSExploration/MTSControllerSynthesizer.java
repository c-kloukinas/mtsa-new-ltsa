package MTSExploration;

import MTSSynthesis.controller.ControllerSynthesisFacade;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.utils.GenericMTSToLongStringMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;
import ltsa.lts.LTSOutput;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public class MTSControllerSynthesizer {


    public MTS<Long, String> generatePlant(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output )
    {
        MTS<Pair<Long, Set<String>>, String> envStar = ControllerUtils.generateStarredEnvModel(mts);

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, Set<String>>, String>().transform(envStar);

        return ControllerUtils.embedFluents(plant, goal, output);
    }

    public static String synthesizeGR(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output, ArrayList<String> currentTrace) {
        //Solving the MTS control problem

        MTS<Pair<Long, Set<String>>, String> envStar = ControllerUtils.generateStarredEnvModel(mts);

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, Set<String>>, String>().transform(envStar);

        plant = ControllerUtils.embedFluents(plant, goal, output);


        Long fromState = plant.getInitialState();
        //Current state synthesis
        for(Iterator<String> traceIterator = currentTrace.iterator(); traceIterator.hasNext();)
        {
            //El primer paso es ver la transicion con corchetes. Deberia ser [] porque ya no hay acciones maybe
            BinaryRelation<String, Long> implementingTransitions = plant.getTransitions(fromState, MTS.TransitionType.REQUIRED);
            Set<Long> implementingStates = implementingTransitions.getImage("[]");


            //Tiene que ser un solo estado porque la maquina es deterministica
            for(Iterator<Long> implementingStateIterator = implementingStates.iterator(); implementingStateIterator.hasNext();)
            {
                //Ahora este estado tiene transiciones con etiquetas normales
                //Busco la transicion que corresponde a la traza
                BinaryRelation<String, Long> transitions = plant.getTransitions(implementingStateIterator.next(), MTS.TransitionType.REQUIRED);
                Set<Long> states = transitions.getImage(traceIterator.next());

                //De nuevo, es un solo estado
                for(Iterator<Long> stateIterator = states.iterator(); stateIterator.hasNext(); )
                    fromState = stateIterator.next();
            }
        }


//		Is it true that for all implementations of mts there exists an LTS controller?
        boolean existsControllerInBestCase = new ControllerSynthesisFacade<Long, String, Integer>().existsControllerFrom(plant, goal, fromState );

        if(existsControllerInBestCase)
            return "ALL";


//			Is it true that there is no implementation of mts for which there exists an LTS controller?
        Set<String> newActions = new HashSet<String>();
        for (String action : envStar.getActions()) {
            if(!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        assert plant.getActions().equals(envStar.getActions());
        goal.addAllControllableActions(newActions);
        boolean existsControllerInWorstCase = new ControllerSynthesisFacade<Long, String, Integer>().existsControllerFrom(plant, goal, fromState );

        if(existsControllerInWorstCase)
            return "SOME";
        else
            return "NONE";
    }

    public HashSet<String> getControllerActions(MTS<Long, String> mts, GRControllerGoal<String> goal,  LTSOutput output, ArrayList<String> currentTrace)
    {
        MTS<Pair<Long, Set<String>>, String> envStar = ControllerUtils.generateStarredEnvModel(mts);
        System.out.println("ENVSTAR " );
        System.out.println(envStar.toString());
        System.out.println("INITIAL STATE " + envStar.getInitialState());

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, Set<String>>, String>().transform(envStar);

        System.out.println("PLANT");
        System.out.println(plant.toString());
        System.out.println("INITIAL STATE " + plant.getInitialState());

        plant = ControllerUtils.embedFluents(plant, goal, output);

        System.out.println("PLANT WITHOUT TOP STATES ");
        System.out.println(plant.toString());
        System.out.println("INITIAL STATE " + plant.getInitialState());

        System.out.println(currentTrace);

        Set<String> newActions = new HashSet<String>();
        for (String action : envStar.getActions()) {
            if(!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        goal.addAllControllableActions(newActions);
        MTS<StrategyState<Long, Integer>, String> synthesized = new ControllerSynthesisFacade<Long, String, Integer>().synthesiseController(plant, goal);

        System.out.println("SYNTHESIZED");
        System.out.println(synthesized.toString());
        System.out.println("INITIAL STATE " + synthesized.getInitialState());
        StrategyState<Long, Integer> state = synthesized.getInitialState();
        //Recorro hasta llegar al estado actual
        //

        //FIXME: CREO QUE EL PROBLEMA ES QUE QUIZAS EL CAMINO QUE RECORRI HASTA AHORA NO FORMA PARTE DEL CONTROLADOR QUE GANA AHORA
        //FIXME: COMO LO RESUELVO?? ME SIRVE ESTA ESTRATEGIA AHORA?? PROBAR CON LA NEWACTION A VER SI NO FALLA
        //Current state synthesis
        for(Iterator<String> traceIterator = currentTrace.iterator(); traceIterator.hasNext();)
        {
            //El primer paso es ver la transicion con corchetes. Deberia ser [] porque ya no hay acciones maybe
            BinaryRelation<String, StrategyState<Long, Integer>> implementingTransitions = synthesized.getTransitions(state, MTS.TransitionType.REQUIRED);
            Set<StrategyState<Long, Integer>> implementingStates = implementingTransitions.getImage("[]");

            //Tiene que ser un solo estado porque la maquina es deterministica
            for(Iterator<StrategyState<Long, Integer>> implementingStateIterator = implementingStates.iterator(); implementingStateIterator.hasNext();)
            {
                //Ahora este estado tiene transiciones con etiquetas normales
                //Busco la transicion que corresponde a la traza
                //FIXME: HAY UN PROBLEMA ACA, CUANDO EJECUTO UNA ACCION QUE VUELVE HACIA UN ESTADO ANTERIOR, NO APARECE COMO ESPERO EN PLANT
                BinaryRelation<String, StrategyState<Long, Integer>> transitions = synthesized.getTransitions(implementingStateIterator.next(), MTS.TransitionType.REQUIRED);
                Set<StrategyState<Long, Integer>> states = transitions.getImage(traceIterator.next());

                //De nuevo, es un solo estado
                for(Iterator<StrategyState<Long, Integer>> stateIterator = states.iterator(); stateIterator.hasNext(); )
                    state = stateIterator.next();
            }
        }

        //En este punto estoy en el estado deseado
        HashSet<String> actions = new HashSet<>();

        BinaryRelation<String, StrategyState<Long, Integer>> bracketTransitions = synthesized.getTransitions(state, MTS.TransitionType.REQUIRED);
        for(Iterator<Pair<String, StrategyState<Long, Integer>>> itTransitions = bracketTransitions.iterator(); itTransitions.hasNext();)
        {
            Pair<String, StrategyState<Long, Integer>> pair = itTransitions.next();
            StrategyState<Long, Integer> intermediateState = pair.getSecond();
            BinaryRelation<String, StrategyState<Long, Integer>> transitions = synthesized.getTransitions(intermediateState, MTS.TransitionType.REQUIRED);

            for(Iterator<Pair<String, StrategyState<Long, Integer>>> iterator = transitions.iterator(); iterator.hasNext();)
                actions.add(iterator.next().getFirst());
        }

        return actions;
    }


    //FIXME: problema con la copia de plant probablemente. debe modificarse y entonces falla. Chequear
    public String solveMTSControlProblemFromInitialState(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output)
    {
        //I assume that the mts has been created by generatePlant method
        boolean existsControllerInWorstCase = new ControllerSynthesisFacade<Long, String, Integer>().existsControllerFrom(mts, goal, mts.getInitialState());

        if(existsControllerInWorstCase)
            return "ALL";

        // Is it true that there is no implementation of mts for which there exists an LTS controller?
        //TODO: CHEQUEAR SI ENVSTAR TIENE LAS MISMAS ACCIONES QUE PLANT

        Set<String> newActions = new HashSet<String>();
        for (String action : mts.getActions()) {
            if(!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        goal.addAllControllableActions(newActions);
        boolean existsControllerInBestCase = new ControllerSynthesisFacade<Long, String, Integer>().existsControllerFrom(mts, goal, mts.getInitialState());

        if(!existsControllerInBestCase)
            return "NONE";
        else
            return "SOME";

    }

    public String solveMTSControlProblemFromCurrentState(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output, ArrayList<String> currentTrace)
    {
        //I assume that the mts has been created by generatePlant method

        //First, get current state
        Long fromState = mts.getInitialState();

        for(Iterator<String> traceIterator = currentTrace.iterator(); traceIterator.hasNext();)
        {
            //El primer paso es ver la transicion con corchetes. Deberia ser [] porque ya no hay acciones maybe
            BinaryRelation<String, Long> implementingTransitions = mts.getTransitions(fromState, MTS.TransitionType.REQUIRED);
            Set<Long> implementingStates = implementingTransitions.getImage("[]");


            //Tiene que ser un solo estado porque la maquina es deterministica
            for(Iterator<Long> implementingStateIterator = implementingStates.iterator(); implementingStateIterator.hasNext();)
            {
                //Ahora este estado tiene transiciones con etiquetas normales
                //Busco la transicion que corresponde a la traza
                BinaryRelation<String, Long> transitions = mts.getTransitions(implementingStateIterator.next(), MTS.TransitionType.REQUIRED);
                Set<Long> states = transitions.getImage(traceIterator.next());

                //De nuevo, es un solo estado
                for(Iterator<Long> stateIterator = states.iterator(); stateIterator.hasNext(); )
                    fromState = stateIterator.next();
            }
        }
        boolean existsControllerInBestCase = new ControllerSynthesisFacade<Long, String, Integer>().existsControllerFrom(mts, goal, fromState);

        if(existsControllerInBestCase)
            return "ALL";

        // Is it true that there is no implementation of mts for which there exists an LTS controller?

        Set<String> newActions = new HashSet<String>();
        for (String action : mts.getActions()) {
            if(!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        goal.addAllControllableActions(newActions);
        boolean existsControllerFromInitialStateInWorstCase = new ControllerSynthesisFacade<Long, String, Integer>().existsControllerFrom(mts, goal, fromState);

        if(!existsControllerFromInitialStateInWorstCase)
            return "NONE";
        else
            return "SOME";


    }

}