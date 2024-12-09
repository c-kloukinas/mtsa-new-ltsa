package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.translate2Spectra;

import MTSSynthesis.ar.dc.uba.model.condition.*;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Status;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class TranslateToStrix<State, Action> {


    private FileWriter writerFile;
    private HashSet<FluentPropositionalVariable> fluentsG = new HashSet<FluentPropositionalVariable>();
    private HashSet<Action> allUncontrollableLabels  = new HashSet<>();

    public void translate(List<LTS<State,Action>> ltss, Set<Action> controllable, HashSet<Formula> formulasAss, HashSet<Formula> formulasGar) {
        System.out.print("Translating ..");

        String problem = "CM";
        HashSet<String> filenames = new HashSet<>();
        for (int i = 1; i < 6; i++) {
            for (int k = 1; k < 6; k++) {
                filenames.add(problem+"-"+i+"-"+k);
            }
        }
        
        
        File myObj = new File("/tmp/"+"filename"+".txt");

        try {
            if (myObj.createNewFile()) {}
            FileWriter myWriter = new FileWriter(myObj);
            this.writerFile = myWriter;


        }catch (IOException e) {
            System.out.println("An error occurred.");
            e.printStackTrace();
        }

        try {

            Iterator<LTS<State, Action>> it = ltss.iterator();
            LTS<State, Action> lts;
            Integer ltsNumber = 0;

            HashSet<Action> l_e_actions = new HashSet<>();
            HashSet<Action> l_c_actions = new HashSet<>();

            HashMap<Integer, State> initialStates = new HashMap<>();
            HashMap<Integer, Set<State>> statesIndexes = new HashMap<>();
            HashMap<Integer, Set<Action>> labelsByLts = new HashMap<>();
            HashMap<Integer, Set<Action>> controllableLabelsByLts = new HashMap<>();
            HashMap<Integer, Set<Action>> uncontrollableLabelsByLts = new HashMap<>();

            HashMap<Integer, Map<State, BinaryRelation<Action, State>>> transitionsByLts = new HashMap<>();
            Set<Action> uncontrollable = null;

            // Itero entre los LTS de la composición.
            while (it.hasNext()){
                lts = it.next();
                uncontrollable = new HashSet<>(lts.getActions());
                Set<Action> finalControllable = controllable;
                uncontrollable.removeIf(a -> finalControllable.contains(a));

                Set<Action> cleanUncontrollable = new HashSet<>();
                Set<Action> cleanControllable = new HashSet<>();

                for (Action uAction : uncontrollable){
                    cleanUncontrollable.add((Action) uAction.toString().replace(".", ""));
                }
                for (Action cAction : controllable){
                    cleanControllable.add((Action) cAction.toString().replace(".", ""));
                }

                uncontrollable = cleanUncontrollable;
                controllable = cleanControllable;

                // VARIABLE L_e
                l_e_actions.addAll(controllable);
                l_e_actions.addAll(uncontrollable);
                l_e_actions.removeIf(a -> a.equals("tau"));
                // VARIABLE L_c
                l_c_actions.addAll(controllable);

                String classN = lts.getClass().getSimpleName();
                if(classN.equals("LTSAdapter")){

                    // Agrego estado inicial de los LTS que representan la planta y safety.
                    initialStates.put(ltsNumber, lts.getInitialState());

                    // Escribo las variables de estado del autómata
                    statesIndexes.put(ltsNumber, lts.getStates());

                    // Para cada estado
                    // Map<State, BinaryRelation<Action, State>> transitionsLTS = lts.getTransitions();
                    transitionsByLts.put(ltsNumber, lts.getTransitions());

                    Set<Action> ltsActions = new HashSet<>();
                    for(Action actionOfLts : lts.getActions()){
                        if(actionOfLts!="tau"){
                            ltsActions.add((Action) actionOfLts.toString().replace(".", ""));
                        }
                    }
                    labelsByLts.put(ltsNumber, ltsActions);

                    Set<Action> controllableLabels = new HashSet<>();
                    Set<Action> uncontrollableLabels = new HashSet<>();

                    for(Action actionCheck : lts.getActions()){
                        if(controllable.contains(actionCheck.toString().replace(".", ""))){
                            controllableLabels.add((Action) actionCheck.toString().replace(".", ""));
                        }else if(uncontrollable.contains(actionCheck.toString().replace(".", ""))){
                            uncontrollableLabels.add((Action) actionCheck.toString().replace(".", ""));
                        }
                    }

                    allUncontrollableLabels.addAll(uncontrollableLabels);
                    controllableLabelsByLts.put(ltsNumber, controllableLabels);
                    uncontrollableLabelsByLts.put(ltsNumber, uncontrollableLabels);

                    //transitionsLTS.isEmpty();
/*
                    Iterator<BinaryRelation<Action, State>> itTransitions = transitionsLTS.values().iterator();
                     */
                }
                /* else if (classN.equals("MarkedLTSImpl")) {
                    // Caso de LTS que representan los Fluents con estructura de estados marcados
                    ltsNumber=3;
                } */


                ltsNumber++;
            }

            /**
             *
             * STRIX
             */
            String assumptions = "";
            /**
             *
             * Assumptions
             */

            // Mutual Exclusion between variables
            String envMutualExclusion = envMutualExclusionBuilder(formulasAss, formulasGar, statesIndexes, l_e_actions);

            // Variables Initialization
            String envVariableInit = envVariableInit(formulasAss, formulasGar, statesIndexes);

            // Env Rule 4
            String envRule4 = envRule4Builder(transitionsByLts, statesIndexes, labelsByLts);

            // Regla 5
            String envRule5 = envRule5Builder(l_c_actions);


            // Estados iniciales del sistema
            /* writerFile.write("//// *************************\n" +
                    "//// Estados iniciales del Controlador");
            Set<Action> possibleInitalSystemActions = new HashSet<>();

            for(Map.Entry<Integer, Map<State, BinaryRelation<Action, State>>> transitionsLTS : transitionsByLts.entrySet()){
                Integer LTSKey = transitionsLTS.getKey();
                State initialStateLTS = ltss.get(LTSKey).getInitialState();
                Set<Action> controllableLabelsInLts = controllableLabelsByLts.get(LTSKey);

                // Agrego todas las transiciones controlables del LTS que estoy chequeando
                for(Pair<Action, State> transitionInState : transitionsLTS.getValue().get(initialStateLTS)){
                    if(controllable.contains(transitionInState.getFirst().toString().replace(".",""))){
                        possibleInitalSystemActions.add((Action) transitionInState.getFirst().toString().replace(".",""));
                    }
                }
                Set<Action> removeInitialActions = new HashSet<>();
                for(Integer otherLTS : transitionsByLts.keySet()){
                    if(!LTSKey.equals(otherLTS)){
                        // Chequeo para cada 'otro' LTS si

                        for(Action possibleInit : possibleInitalSystemActions){
                            State initialStateOtherLTS = ltss.get(otherLTS).getInitialState();
                            Set<Action> controllableLabelsInOtherLts = controllableLabelsByLts.get(otherLTS);
                            boolean possibleInitInOtherInitialState = false;
                            for(Pair<Action, State> transitionInState : transitionsByLts.get(otherLTS).get(initialStateOtherLTS)){
                                if(possibleInit.equals(transitionInState.getFirst().toString().replace(".",""))) {
                                    possibleInitInOtherInitialState=true;
                                }
                            }
                            // remuevo la posible acción si el otro estado tiene la etiqueta entre sus controlables pero no en su estado inicial
                            if(controllableLabelsInOtherLts.contains(possibleInit) && !possibleInitInOtherInitialState){
                                removeInitialActions.add(possibleInit);
                            }
                        }


                    }
                }

                possibleInitalSystemActions.removeAll(removeInitialActions);

            }
            writeLine();

             */

            /*
            if(!possibleInitalSystemActions.isEmpty()){
                writerFile.write("gar ini ");
                int k=1;
                for(Action possibleInitAction : possibleInitalSystemActions){
                    if(k== possibleInitalSystemActions.size()){
                        writerFile.write("l_c=" + possibleInitAction+";");
                    }else{
                        writerFile.write("l_c=" + possibleInitAction + " or ");
                    }
                    k++;
                }
            }
            writeLine();


            boolean initialHasUncontrollable = false;
            for(Map.Entry<Integer, State> initState : initialStates.entrySet()) {
                BinaryRelation<Action, State> transitionsInitial = transitionsByLts.get(initState.getKey()).get(initState.getValue());
                for(Pair<Action, State> transitionFromInitial : transitionsInitial) {
                    if (uncontrollableLabelsByLts.get(initState.getKey()).contains(transitionFromInitial.getFirst())) {
                        initialHasUncontrollable = true;
                    }
                }
            }
            if(!initialHasUncontrollable){
                writerFile.write("gar ini l_c=None;\n");
                writeLine();
            }*/






            // Regla 6
            writerFile.write("//// *************************\n" +
                    "//// Regla 6 -> Env");
            writeLine();
            for(Map.Entry<Integer, Map<State, BinaryRelation<Action, State>>> transitionsLTS : transitionsByLts.entrySet()){
                Integer LTSKey = transitionsLTS.getKey();
                Set<State> statesLTS = statesIndexes.get(LTSKey);
                Set<Action> labelsNotInLTS = new HashSet<>(l_e_actions);
                labelsNotInLTS.removeAll(labelsByLts.get(LTSKey));

                for(State stateToCheck : statesLTS){
                    for(Action labelNotInLTS : labelsNotInLTS){
                        writerFile.write("asm always states_" + LTSKey + "=s" + stateToCheck + " & next(l_e=" + labelNotInLTS +") -> next(states_" + LTSKey +"=s"+stateToCheck+");");
                        writeLine();
                    }
                }
            }

            // Regla 7
            writerFile.write("//// *************************\n" +
                    "//// Regla 7 -> Env");
            writeLine();
            for (Formula formulaG : formulasAss ){
                writeFluentsIn(formulaG, l_e_actions);
            }
            writeLine();
            for (Formula formulaG : formulasGar ){
                writeFluentsIn(formulaG, l_e_actions);
            }

            // Regla de garantías del sistema
            // Regla 1
            writerFile.write("//// *************************\n" +
                    "//// Regla 1 -> Controlador");
            writeLine();
            for(Map.Entry<Integer, Map<State, BinaryRelation<Action, State>>> transitionsLTS : transitionsByLts.entrySet()){
                Integer LTSKey = transitionsLTS.getKey();
                Set<State> statesLTS = new HashSet<>(statesIndexes.get(LTSKey));

                Set<Action> controllableLabelsInLts = controllableLabelsByLts.get(LTSKey);
                for(State stateToCheck : statesLTS){
                    for(Action controllableAction : controllableLabelsInLts){
                        boolean hasTransition = false;
                        for(Pair<Action, State> transitionInState : transitionsLTS.getValue().get(stateToCheck)){

                            if(!transitionInState.getSecond().toString().equals("-1") && controllableAction.equals(transitionInState.getFirst().toString().replace(".",""))){ hasTransition=true; }
                        }

                        if(!hasTransition){
                            writerFile.write("gar always states_" + LTSKey + "=s" + stateToCheck + " -> l_c!=" + controllableAction + ";");
                            writeLine();
                        }
                    }
                }
            }

            // Regla 2
            writerFile.write("//// *************************\n" +
                    "//// Regla 2 -> Controlador");
            writeLine();

            // Sólo puede proponer None cuando hay una no controlable en ese estado.
            /*
            for(Map.Entry<Long, BinaryRelation<String, Long>> entry : transitionsByState.entrySet()){
                Long stateNumber = entry.getKey();
                BinaryRelation<String, Long> transitionsFromState = entry.getValue();
                Iterator<Pair<String, Long>> transitionsFromStateIt = transitionsFromState.iterator();
                Set controllableActions = new HashSet(goal.getControllableActions());
                Boolean stateHasUncontrollable = false;

                while(transitionsFromStateIt.hasNext()){
                    if(!controllableActions.contains(transitionsFromStateIt.next().getFirst())){
                        stateHasUncontrollable = true;
                        break;
                    }
                }

                if(!stateHasUncontrollable){
                    writerFile.write("gar always state=s"+stateNumber+" -> l_c!=None;");
                    writeLine();
                }
            }
            */




            Map<Action, Map<Integer, Set<State>>> rule_info = new HashMap<>();

            for(Action uncontrollableAction : allUncontrollableLabels){ // Para toda l \in Sigma_u
                rule_info.put(uncontrollableAction, new HashMap<>());

                for(Map.Entry<Integer, Map<State, BinaryRelation<Action, State>>> transitionsLTS : transitionsByLts.entrySet()) { // Para todo x \in Aut
                    Integer LTSKey = transitionsLTS.getKey();
                    Map<Integer, Set<State>> LTS_StatesFromUnc = rule_info.get(uncontrollableAction);

                    if(uncontrollableLabelsByLts.get(LTSKey).contains(uncontrollableAction)){
                        LTS_StatesFromUnc.put(LTSKey, new HashSet<>());
                        Map<State, BinaryRelation<Action, State>> transitionOfLTS = transitionsLTS.getValue();
                        for(Map.Entry<State, BinaryRelation<Action, State>> transition : transitionOfLTS.entrySet()){
                            for(Pair<Action, State> transitionDest : transition.getValue()){
                                if(transitionDest.getFirst().toString().replace(".","").equals(uncontrollableAction)){
                                    Set<State> conjStates = LTS_StatesFromUnc.get(LTSKey);
                                    conjStates.add(transition.getKey());
                                }
                            }
                        }



                    }

                }
            }

            rule_info.remove("tau");
            if(!rule_info.isEmpty()) {
                writerFile.write(("gar always l_c=None -> "));
                Integer cantLabels = 0;
                for (Map.Entry<Action, Map<Integer, Set<State>>> eachRule : rule_info.entrySet()) {
                    Action uncontrollableActionRule = eachRule.getKey();
                    if(!eachRule.getValue().isEmpty() && !uncontrollableActionRule.equals("tau")){
                        writerFile.write(" (");
                        Integer cantAuto = 0;
                        for (Map.Entry<Integer, Set<State>> eachTransition : eachRule.getValue().entrySet()) {
                            Integer LTSKey = eachTransition.getKey();
                            if (!eachTransition.getValue().isEmpty()) {
                                writerFile.write("(");
                                Integer k = 0;
                                for (State stateFrom : eachTransition.getValue()) {
                                    writerFile.write("states_" + LTSKey + "=s" + stateFrom);
                                    k++;
                                    if (k < eachTransition.getValue().size()) {
                                        writerFile.write(" or ");
                                    }
                                }
                                writerFile.write(")");
                                cantAuto++;
                                if (cantAuto < eachRule.getValue().size()) {
                                    writerFile.write(" and ");
                                }
                            }
                        }
                        writerFile.write(")");
                        cantLabels++;
                        if (cantLabels < rule_info.keySet().size()) {
                            writerFile.write(" or ");
                        }
                    }else{ cantLabels++; }
                }
            }

            writerFile.write(";");
            writeLine();





            // Regla LIVENESS
            writerFile.write("//// *************************\n" +
                    "//// Regla Liveness -> Controlador");

            writeLine();

            for (Formula formA : formulasAss){
                writerFile.write("asm alwEv (");
                writeFormula(formA);
                writerFile.write(");");
                writeLine();
            }

            for (Formula formG : formulasGar){
                writerFile.write("gar alwEv (");
                writeFormula(formG);
                writerFile.write(");");
                writeLine();
            }

            writerFile.close();
            replaceAll("/tmp/"+"filename"+".txt", ".", "");
            replaceAll("/tmp/"+"filename"+".txt", "-1", "e");

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static <Action> String envRule5Builder(HashSet<Action> l_c_actions) {
        String envRule5 = "G( ";
        for(Action contAction : l_c_actions){
            envRule5 += "(X(L_" + contAction + ") -> (Lc_" + contAction + ")) & ";
        }
        envRule5 = envRule5.substring(0, envRule5.length() - 2);
        envRule5 += " ) ";
        return envRule5;
    }

    private static <State, Action> String envRule4Builder(HashMap<Integer, Map<State, BinaryRelation<Action, State>>> transitionsByLts, HashMap<Integer, Set<State>> statesIndexes, HashMap<Integer, Set<Action>> labelsByLts) {
        String envRule4 = "G (";
        for(Map.Entry<Integer, Map<State, BinaryRelation<Action, State>>> transitionsLTS : transitionsByLts.entrySet()){
            Integer LTSKey = transitionsLTS.getKey();
            Set<State> statesLTS = statesIndexes.get(LTSKey);
            Set<Action> labelsLTS = labelsByLts.get(LTSKey);
            for(Map.Entry<State, BinaryRelation<Action, State>> transition : transitionsLTS.getValue().entrySet()){
                State stateToCheck = transition.getKey();
                for(Action labelToCheck : labelsLTS){
                    if(labelToCheck!="tau"){
                        boolean enabledLabel = false;
                        for(Pair<Action, State> transitionRelation : transition.getValue()){
                            if(!transitionRelation.getSecond().toString().equals("-1")
                                    && labelToCheck.equals(transitionRelation.getFirst().toString().replace(".",""))){
                                // Agrego etiqueta de transición
                                enabledLabel = true;
                                envRule4 += "(S_"+LTSKey+"_"+stateToCheck + " & " + "X(L_"+ labelToCheck +") -> X(S_"+LTSKey+"_"+ transitionRelation.getSecond() + ") & ";
                            }
                        }
                        if(!enabledLabel){
                            // Regla de False
                            envRule4 += "(S_"+LTSKey+"_"+stateToCheck + " & " + "X(L_"+ labelToCheck +") -> false) & ";
                        }
                    }
                }
            }
        }
        envRule4 = envRule4.substring(0, envRule4.length() - 2);

        envRule4 += ") ";
        return envRule4;
    }

    private static <State> String envVariableInit(HashSet<Formula> formulasAss, HashSet<Formula> formulasGar, HashMap<Integer, Set<State>> statesIndexes) {
        // 1) S_{x}_{i} (x: automaton, i: number of state)
        String variable_init_lts = "(";
        for(Map.Entry<Integer, Set<State>> indexState : statesIndexes.entrySet()){
            Integer lts_number = indexState.getKey();
            Iterator<State> stateIt = indexState.getValue().iterator();
            variable_init_lts += "S_" + lts_number + "_0 & ";
        }
        variable_init_lts = variable_init_lts.substring(0, variable_init_lts.length() - 3);
        variable_init_lts += ")";

        // 3) Fl_{i}
        String variable_init_ass="";
        String variable_init_gar="";

        if(!formulasAss.isEmpty()){
            variable_init_ass = initFluentsOf(formulasAss) + " & ";
        }
        if(!formulasGar.isEmpty()){
            variable_init_gar = initFluentsOf(formulasGar);
        }
        return "(" + variable_init_lts + " & " + variable_init_ass + variable_init_gar + ")";
    }

    private static String initFluentsOf(HashSet<Formula> formulasAss) {
        String variable_init_ass = "";
        if(!formulasAss.isEmpty()) {
            Iterator<Formula> formIt = formulasAss.iterator();
            variable_init_ass = "(!" + formIt.next().toString();
            while(formIt.hasNext()){
                variable_init_ass += " && !" + formIt.next().toString();
            }
            variable_init_ass += ")";
        }
        return variable_init_ass;
    }

    private String envMutualExclusionBuilder(HashSet<Formula> formulasAss, HashSet<Formula> formulasGar, HashMap<Integer, Set<State>> statesIndexes, HashSet<Action> l_e_actions) {
        String mutual_exclusion = "( ";
        Iterator<Action> actionsIt;
        // 1) S_{x}_{i} (x: automaton, i: number of state)
        String mutual_exclusion_lts = "G (";
        for(Map.Entry<Integer, Set<State>> indexState : statesIndexes.entrySet()){
            Integer lts_number = indexState.getKey();
            Iterator<State> stateIt = indexState.getValue().iterator();
            mutual_exclusion_lts += "(S_" + lts_number + "_" + stateIt.next();
            while(stateIt.hasNext()){
                mutual_exclusion_lts += " XOR S_" + lts_number + "_" + stateIt.next();
            }
            mutual_exclusion_lts += ") & ";
        }
        mutual_exclusion_lts = mutual_exclusion_lts.substring(0, mutual_exclusion_lts.length() - 2);
        mutual_exclusion_lts += ")";
        mutual_exclusion += mutual_exclusion_lts + " & ";

        // 2) L_{l} (l: labels in sigma)
        // Imprimo acciones L_e
        actionsIt = l_e_actions.iterator();
        String mutual_exclusion_labels = "G (";
        mutual_exclusion_labels += "L_" + actionsIt.next();
        while(actionsIt.hasNext()){
            mutual_exclusion_labels += " XOR " + "L_" + actionsIt.next();
        }
        mutual_exclusion_labels += ")";

        mutual_exclusion += mutual_exclusion_labels + " & ";

        // 3) Fl_{i}
        // Agarro fórmulas Assumptions y extraigo todos sus fluents
        // TODO: only supports conjunctions of FluentPropositionalVariable and requires a guarantee
        String mutual_exclusion_fluents_assumptions="";
        String mutual_exclusion_fluents_guarantees="";
        if(!formulasAss.isEmpty()) {
            mutual_exclusion_fluents_assumptions = mutualExclusionFluents(formulasAss);
            mutual_exclusion += mutual_exclusion_fluents_assumptions + " & ";

        }
        if(!formulasGar.isEmpty()) {
            mutual_exclusion_fluents_guarantees = mutualExclusionFluents(formulasGar);
            mutual_exclusion += mutual_exclusion_fluents_guarantees;
        }

        mutual_exclusion += ")";
        return mutual_exclusion;
    }

    private String mutualExclusionFluents(HashSet<Formula> formulas) {
        assert(!formulas.isEmpty());
        Iterator<Formula> formIt = formulas.iterator();
        String mutual_exclusion_fluents = "G (" + formIt.next().toString();
        while(formIt.hasNext()){
            mutual_exclusion_fluents += " XOR " + formIt.next().toString();
        }
        mutual_exclusion_fluents += ")";
        return mutual_exclusion_fluents;
    }

    public void translateComposedPlant(MTS<Long, String> plant, ControllerGoal goal){

        String filename = "/tmp/composed_plant_translated.spectra";
        System.out.print("Translating composed plant ..");
        File myObj = new File(filename);

        try {
            if (myObj.createNewFile()) {}
            FileWriter myWriter = new FileWriter(myObj);
            this.writerFile = myWriter;
        } catch (IOException e) {
            System.out.println("An error occurred.");
            e.printStackTrace();
        }

        try {
            // Imprimo acciones L_e
            Iterator<String> actionsIt = plant.getActions().iterator();
            writerFile.write("env { " + actionsIt.next());

            while(actionsIt.hasNext()){
                writerFile.write(", " + actionsIt.next());
            }
            writerFile.write(" } l_e; \n");
            writeLine();

            /******************************************/
            // Imprimo acciones L_c
            Iterator<Action> controllableActionsIt = goal.getControllableActions().iterator();
            writerFile.write("sys { None, " + controllableActionsIt.next());
            while(controllableActionsIt.hasNext()){
                writerFile.write(", " + controllableActionsIt.next());
            }
            writerFile.write(" } l_c; \n");
            writeLine();

            /******************************************/
            // Imprimo variable que representa al estado de la planta compuesta
            Iterator<Long> allStates = plant.getStates().iterator();
            writerFile.write("env { s" + allStates.next());
            while(allStates.hasNext()){
                writerFile.write(", s" + allStates.next());
            }
            writerFile.write(" } state; \n");
            writeLine();

            /******************************************/
            // Agarro fórmulas Assumptions y extraigo todos sus fluents
            for(Object formG : goal.getGuarantees()){
                if (formG instanceof FluentPropositionalVariable) {
                    fluentsG.add(((FluentPropositionalVariable) formG));
                }
                writeEnvVarFluent((Formula) formG);
            }
            writeLine();

            /******************************************/
            // Imprimo estados iniciales
            writerFile.write("asm ini state = s" + plant.getInitialState() + "; \n");
            writeLine();

            /******************************************/
            // Regla de avance.
            Map<Long, BinaryRelation<String, Long>> transitionsByState = plant.getTransitions(MTS.TransitionType.valueOf("REQUIRED"));
            for(Map.Entry<Long, BinaryRelation<String, Long>> entry : transitionsByState.entrySet()){
                Long stateNumber = entry.getKey();
                BinaryRelation<String, Long> transitionsFromState = entry.getValue();
                Iterator<Pair<String, Long>> transitionsFromStateIt = transitionsFromState.iterator();

                Set<String> allLabels = plant.getActions();
                Iterator<String> allLabelsIt = allLabels.iterator();

                Set<String> usedLabels = new HashSet<>();

                while(transitionsFromStateIt.hasNext()){
                    Pair<String, Long> transition = transitionsFromStateIt.next();
                    writerFile.write("asm always (state=s" + stateNumber + " & next(l_e=" + transition.getFirst() +")) -> next(state=s"+transition.getSecond()+");");
                    writeLine();
                    usedLabels.add(transition.getFirst());
                }

                Set<String> unusedLabels = new HashSet<>();
                unusedLabels.addAll(allLabels);
                unusedLabels.removeAll(usedLabels);
                writerFile.write("asm always state=s" + stateNumber + " -> ");
                int k = 1;
                for(String unUsedLabel : unusedLabels){

                    writerFile.write("next(l_e!=" + unUsedLabel +")");
                    if(k< unusedLabels.size()){ writerFile.write(" & "); };
                    k++;

                    //writerFile.write("asm always (state=s" + stateNumber + " & next(l_e=" + unUsedLabel +")) -> false;");
                    //writeLine();
                }
                writerFile.write(";");
                writeLine();

            }

            /******************************************/
            // Regla de elección de etiqueta controlable.
            controllableActionsIt = goal.getControllableActions().iterator();
            while(controllableActionsIt.hasNext()){
                Action nextContAction = controllableActionsIt.next();
                writerFile.write("asm always (next(l_e=" + nextContAction +") -> l_c=" + nextContAction + ");");
                writeLine();

            }

            for (Object formulaG : goal.getGuarantees() ){
                writeFluentsIn((Formula) formulaG, allUncontrollableLabels);
            }




            /******************************************/
            // Reglas del controlador
            /******************************************/
            // Sólo puede proponer una transición que salga del estado actual.
            transitionsByState = plant.getTransitions(MTS.TransitionType.valueOf("REQUIRED"));
            for(Map.Entry<Long, BinaryRelation<String, Long>> entry : transitionsByState.entrySet()){
                Long stateNumber = entry.getKey();
                BinaryRelation<String, Long> transitionsFromState = entry.getValue();
                Iterator<Pair<String, Long>> transitionsFromStateIt = transitionsFromState.iterator();
                Set controllableActions = new HashSet(goal.getControllableActions());

                while(transitionsFromStateIt.hasNext()){
                    controllableActions.remove(transitionsFromStateIt.next().getFirst());
                }

                if(controllableActions.size()>0){
                    writerFile.write("gar always state=s" + stateNumber + " -> ");
                    int k = 1;
                    for(Object contAction : controllableActions){

                        writerFile.write("l_c!=" + contAction +"");
                        if(k< controllableActions.size()){ writerFile.write(" & "); };
                        k++;
                        //writerFile.write("gar always state=s"+ stateNumber +" -> l_c!=" + contAction +";");
                        //writeLine();
                    }
                    writerFile.write(";");
                    writeLine();
                }

            }

            /******************************************/
            // Sólo puede proponer None cuando hay una no controlable en ese estado.
            for(Map.Entry<Long, BinaryRelation<String, Long>> entry : transitionsByState.entrySet()){
                Long stateNumber = entry.getKey();
                BinaryRelation<String, Long> transitionsFromState = entry.getValue();
                Iterator<Pair<String, Long>> transitionsFromStateIt = transitionsFromState.iterator();
                Set controllableActions = new HashSet(goal.getControllableActions());
                Boolean stateHasUncontrollable = false;

                while(transitionsFromStateIt.hasNext()){
                    if(!controllableActions.contains(transitionsFromStateIt.next().getFirst())){
                        stateHasUncontrollable = true;
                        break;
                    }
                }

                if(!stateHasUncontrollable){
                    writerFile.write("gar always state=s"+stateNumber+" -> l_c!=None;");
                    writeLine();
                }
            }


            /******************************************/
            for (Object formG : goal.getGuarantees()){
                writerFile.write("gar alwEv (");
                writeFormula((Formula) formG);
                writerFile.write(");");
                writeLine();
            }


            writerFile.close();
            replaceAll(filename, ".", "");
            replaceAll(filename, "-1", "e");


        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }


    public void translateWinningLoop(Set<Action> controllableActions, Set<Compostate<State, Action>> toCheckLoop){

        String filename = "/tmp/composed_loop_translated.spectra";
        System.out.print("Translating composed loop ..");
        File myObj = new File(filename);

        try {
            if (myObj.createNewFile()) {}
            FileWriter myWriter = new FileWriter(myObj);
            this.writerFile = myWriter;
        } catch (IOException e) {
            System.out.println("An error occurred.");
            e.printStackTrace();
        }

        try {
            writeSpecTitle("pruebaLTS");
            /******************************************/
            writeLine();

            /******************************************/
            // Imprimo acciones L_e
            HashSet<HAction<Action>> envLabels = new HashSet<>();
            for(Compostate<State, Action> state : toCheckLoop){
                for(HAction<Action> stateLabel : state.getTransitions()){
                    envLabels.add(stateLabel);
                }
            }
            Iterator<HAction<Action>> envLabelsIt = envLabels.iterator();
            writerFile.write("env { " + envLabelsIt.next());

            while (envLabelsIt.hasNext()) {
                writerFile.write(", " + envLabelsIt.next());
            }
            writerFile.write(" } l_e; \n");
            writeLine();

            /******************************************/
            // Imprimo acciones L_c
            Iterator<Action> controllableActionsIt = controllableActions.iterator();
            writerFile.write("sys { None, " + controllableActionsIt.next());
            while(controllableActionsIt.hasNext()){
                writerFile.write(", " + controllableActionsIt.next());
            }
            writerFile.write(" } l_c; \n");
            writeLine();

            /******************************************/
            // Imprimo variable que representa al estado de la planta compuesta
            int allStates = toCheckLoop.size();
            writerFile.write("env { ");
            for(int i=0; i<allStates; i++){
                writerFile.write("s"+i);
                if(i<allStates-1){ writerFile.write(", "); }
            }
            writerFile.write(" } state; \n");
            writeLine();

            /*** Represento estado de error que indica que tomo una acción a algo fuera del ciclo ***/
            writerFile.write("env boolean se;");
            writeLine();
            writerFile.write("asm ini !se;");
            writeLine();


            /******************************************/
            // Estado inicial es uno marcado
            Integer initialState = 0;
            for(Compostate<State, Action> state : toCheckLoop){
                if(state.markedByGuarantee.size()>0 || state.markedByAssumption.size()>0){
                    writerFile.write("asm ini state=s" + initialState+";");
                    writeLine();
                    break;
                }
                initialState++;
            }

            /******************************************/
            // Regla de avance.
            envLabelsIt = envLabels.iterator();

            // Chequeo que el estado no tenga transiciones no controlables y no exploradas por fuera del loop
            Integer checkNumberState = 0;
            for(Compostate<State, Action> state : toCheckLoop){
                Set<HAction<Action>> notExploredActions = new HashSet<>(state.transitions);
                notExploredActions.removeAll(state.getExploredActions());

                if(!notExploredActions.isEmpty()){
                    for(HAction<Action> notExploredAction : notExploredActions){
                        if(!controllableActions.contains(notExploredAction.getAction())){
                            // Transición no controlable fuera del loop
                            writerFile.write("gar alw state!=s" + checkNumberState + ";");
                            writeLine();
                        }
                    }
                }
                checkNumberState++;
            }

            while(envLabelsIt.hasNext()){
                HAction<Action> label = envLabelsIt.next();
                Integer numberState = 0;
                for(Compostate<State, Action> state : toCheckLoop){
                    boolean stateHasTransition = false;
                    Set<Pair<Action, Set<Compostate<State, Action>>>> exploredChildrenActions = new HashSet<>();
                    for(Pair<Action, Set<Compostate<State, Action>>> exploredChildren : exploredChildrenActions){
                        if(exploredChildren.getFirst().equals(label)){
                            // Tiene transición
                            stateHasTransition = true;
                            Integer childrenState;
                            for(Compostate<State, Action> transitionChildrens : exploredChildren.getSecond()){
                                childrenState = 0;
                                for(Compostate<State, Action> stateTestNumber : toCheckLoop){ if(transitionChildrens.equals(stateTestNumber)){ break; } childrenState++; }
                                if(childrenState.equals(toCheckLoop.size())){
                                    // Es una transición hacia un estado fuera del loop.

                                    if(!transitionChildrens.isStatus(Status.GOAL) && !controllableActions.contains(label.getAction())){
                                        writerFile.write("gar alw state!=s" + numberState + ";");
                                        writeLine();
                                    }

                                }else if(childrenState < toCheckLoop.size()){
                                    writerFile.write("asm alw (state=s" + numberState + " and next(l_e=" + label + ")) -> next(state=s"+childrenState+");");
                                    writeLine();
                                }

                            }
                        }
                    }
                    if(!stateHasTransition){
                        // La transición no la tiene el estado
                        writerFile.write("asm alw (state=s" + numberState + " and next(l_e=" + label + ")) -> false;");
                        writeLine();
                    }
                    numberState++;
                }
            }

            /******************************************/
            // R3 del ambiente.
            // Para cada transición controlable, tiene que ser producto de la sugerencia del controlador
            for(Action controllableAction : controllableActions){
                writerFile.write("asm alw next(l_e=" + controllableAction + ") -> l_c="+ controllableAction + ";");
                writeLine();
            }

            /******************************************/
            // R1 del sistema.
            for(Action controllableAction : controllableActions) {
                Integer numberState = 0;
                for(Compostate<State, Action> states : toCheckLoop){

                    boolean stateHasControllableTransition = false;
                    for(Pair<Action, Set<Compostate<State, Action>>> stateTransition : states.getExploredChildrenActions()){

                        if(stateTransition.getFirst().toString().equals(controllableAction)){
                            stateHasControllableTransition=true;
                        }
                    }

                    if(!stateHasControllableTransition){
                        writerFile.write("gar alw state=s" + numberState + " and l_c=" + controllableAction + " -> false;");
                        writeLine();
                    }
                    numberState++;
                }
            }

            /******************************************/
            // R2 del sistema.
            Integer numberState = 0;
            for(Compostate<State, Action> states : toCheckLoop){
                if(states.isControlled()){
                    writerFile.write("gar alw state=s" + numberState + " and l_c=None -> false;");
                    writeLine();
                }
                numberState++;
            }


            /******************************************/
            // Reglas de Liveness del sistema
            numberState = 0;
            for(Compostate<State, Action> state : toCheckLoop){
                if(state.markedByGuarantee.size()>0 || state.markedByAssumption.size()>0){
                    writerFile.write("gar alwEv state=s" + numberState + ";");
                    writeLine();
                }
                numberState++;
            }

            writerFile.close();
            replaceAll(filename, ".", "");
            replaceAll(filename, "-1", "e");

        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

    private void writeEnvVarFluent(Formula formG) throws IOException{
        if (formG instanceof FluentPropositionalVariable) {
            writerFile.write("env boolean " + ((FluentPropositionalVariable) formG).getName() + ";");
            writerFile.write("asm ini !" + ((FluentPropositionalVariable) formG).getName() + ";");
            writeLine();


            // Initiating Actions
            Iterator<Symbol> initiatingActionsIt = ((FluentPropositionalVariable) formG).getFluent().getInitiatingActions().iterator();
            writerFile.write("asm always !" + ((FluentPropositionalVariable) formG).getName() + " & " );
            writerFile.write("next(l_e!=" + initiatingActionsIt.next());

            while(initiatingActionsIt.hasNext()){
                writerFile.write(" & l_e!=" + initiatingActionsIt.next());
            }

            writerFile.write(") -> next(!"+ ((FluentPropositionalVariable) formG).getName() +");");
            writeLine();

            /*
            // TErminating Actions
            Iterator<Symbol> terminatingActionsIt = ((FluentPropositionalVariable) formG).getFluent().getTerminatingActions().iterator();
            writerFile.write("asm always " + ((FluentPropositionalVariable) formG).getName() + " & " );
            writerFile.write("next(l_e!=" + terminatingActionsIt.next());

            while(terminatingActionsIt.hasNext()){
                writerFile.write(" & l_e!=" + terminatingActionsIt.next());
            }

            writerFile.write(") -> next("+ ((FluentPropositionalVariable) formG).getName() +");");
            writeLine();

             */


        }else if(formG instanceof AndFormula){
            writeEnvVarFluent(((AndFormula) formG).getLeftFormula());
            writeEnvVarFluent(((AndFormula) formG).getRightFormula());
        }else if(formG instanceof OrFormula){
            writeEnvVarFluent(((OrFormula) formG).getLeftFormula());
            writeEnvVarFluent(((OrFormula) formG).getRightFormula());
        }else if(formG instanceof NotFormula){
            Formula form = ((NotFormula) formG).getFormula();
            writerFile.write("env boolean " + ((FluentPropositionalVariable) form).getName() + ";");
            writerFile.write("asm ini !" + ((FluentPropositionalVariable) form).getName() + ";");
            writeLine();
        }

    }

    private void writeFluentsIn(Formula formG, HashSet<Action> l_e_actions) throws IOException{
        if (formG instanceof FluentPropositionalVariable) {

            for (Symbol initAction : ((FluentPropositionalVariable) formG).getFluent().getInitiatingActions()){
                writerFile.write("asm always next(l_e=" + initAction + ") -> next(" + ((FluentPropositionalVariable) formG).getFluent().getName()+");");
                writeLine();
            }
            for (Symbol terminatingAction : ((FluentPropositionalVariable) formG).getFluent().getTerminatingActions()){
                if(terminatingAction.toString().equals("*")){
                    for (Symbol initAction : ((FluentPropositionalVariable) formG).getFluent().getInitiatingActions()){
                        writerFile.write("asm always next(l_e!="+initAction+") -> next(!" + ((FluentPropositionalVariable) formG).getFluent().getName()+");");
                        writeLine();
                    }
                }else{
                    writerFile.write("asm always next(l_e=" + terminatingAction + ") -> next(!" + ((FluentPropositionalVariable) formG).getFluent().getName()+");");
                }
                writeLine();
            }
            writeLine();

            HashSet<Action> actionsNofluent = new HashSet<>(l_e_actions);
            HashSet<Action> actionsToRemove = new HashSet<>();
            for(Symbol initActions : ((FluentPropositionalVariable) formG).getFluent().getInitiatingActions()){
                actionsToRemove.add((Action) initActions.toString().replace(".", ""));
            }
            for(Symbol initActions : ((FluentPropositionalVariable) formG).getFluent().getTerminatingActions()){
                actionsToRemove.add((Action) initActions.toString().replace(".", ""));
            }
            actionsNofluent.removeAll(actionsToRemove);

            for( Action actionWithoutFluent : actionsNofluent ){
                writerFile.write("asm always next(l_e=" + actionWithoutFluent + ") & " + ((FluentPropositionalVariable) formG).getName() + " -> next(" + ((FluentPropositionalVariable) formG).getFluent().getName()+");");
                writeLine();
                writerFile.write("asm always next(l_e=" + actionWithoutFluent + ") & !" + ((FluentPropositionalVariable) formG).getName() + " -> next(!" + ((FluentPropositionalVariable) formG).getFluent().getName()+");");
                writeLine();
            }

            //writerFile.write(((FluentPropositionalVariable) formG).getName());
        }else if(formG instanceof AndFormula){
            writeFluentsIn(((AndFormula) formG).getLeftFormula(), l_e_actions);
            writeLine();
            writeFluentsIn(((AndFormula) formG).getRightFormula(), l_e_actions);
            writeLine();
        }else if(formG instanceof OrFormula){
            writeFluentsIn(((OrFormula) formG).getLeftFormula(), l_e_actions);
            writeLine();
            writeFluentsIn(((OrFormula) formG).getRightFormula(), l_e_actions);
            writeLine();
        }else if(formG instanceof NotFormula){
            writeFluentsIn(((NotFormula) formG).getFormula(), l_e_actions);
            writeLine();
        }

    }

    private void writeFormula(Formula formG) throws IOException {
        if (formG instanceof FluentPropositionalVariable) {
            writerFile.write(((FluentPropositionalVariable) formG).getName());
        }else if(formG instanceof AndFormula){
            writerFile.write("(");
            writeFormula(((AndFormula) formG).getLeftFormula());
            writerFile.write(" & ");
            writeFormula(((AndFormula) formG).getRightFormula());
            writerFile.write(")");
        }else if(formG instanceof OrFormula){
            writerFile.write("(");
            writeFormula(((OrFormula) formG).getLeftFormula());
            writerFile.write(" | ");
            writeFormula(((OrFormula) formG).getRightFormula());
            writerFile.write(")");
        }
    }


    public void writeLine() throws IOException{
        try{
            writerFile.write("\n");
        }catch (IOException e){
            e.printStackTrace();
        }
    }
    public void writeSpecTitle(String title) throws IOException{

        try {
            writerFile.write("spec " + title);
            writeLine();
            writeLine();
        } catch (IOException e){
            e.printStackTrace();
        }

    }

    public void closeWriter(){
        try {
            writerFile.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void addLivenessPropertyFromFormula(Formula formula){
        if (formula instanceof FluentPropositionalVariable) {
            fluentsG.add(((FluentPropositionalVariable) formula));
        }
        /* else if (formula instanceof NotFormula) {
            result = not(((NotFormula) formula).getFormula());
        } else if (formula instanceof AndFormula) {
            AndFormula andFormula = (AndFormula) formula;
            result = binary(FormulaToMarkedLTS.BinaryOperation.AND, andFormula.getLeftFormula(), andFormula.getRightFormula());
        } else if (formula instanceof OrFormula) {
            OrFormula orFormula = (OrFormula) formula;
            result = binary(FormulaToMarkedLTS.BinaryOperation.OR, orFormula.getLeftFormula(), orFormula.getRightFormula());
        } else if (formula == Formula.FALSE_FORMULA) {
            result = new MarkedLTSImpl<>(0L);
        } else if (formula == Formula.TRUE_FORMULA) {
            result = new MarkedLTSImpl<>(0L);
            result.mark(0L);
        } else {
            throw new RuntimeException("Invalid formula " + formula);
        } */
    }

    private static void replaceAll(String filePath, String text, String replacement) {

        Path path = Paths.get(filePath);
        // Get all the lines
        try (Stream<String> stream = Files.lines(path, StandardCharsets.UTF_8)) {
            // Do the replace operation
            List<String> list = stream.map(line -> line.replace(text, replacement)).collect(Collectors.toList());
            // Write the content back
            Files.write(path, list, StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}