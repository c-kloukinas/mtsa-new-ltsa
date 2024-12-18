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

    private HashSet<Action> allUncontrollableLabels  = new HashSet<>();

    public void translate(List<LTS<State,Action>> ltss, Set<Action> controllable, HashSet<Formula> formulasAss, HashSet<Formula> formulasGar) {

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

            // Get input variables
            String inputVariables = "--ins=";
            for(Map.Entry<Integer, Set<State>> indexState : statesIndexes.entrySet()){
                Integer lts_number = indexState.getKey();
                Iterator<State> stateIt = indexState.getValue().iterator();
                inputVariables += "s" + lts_number + "" + stateIt.next()+",";
                while(stateIt.hasNext()){
                    inputVariables += "s" + lts_number + "" + stateIt.next()+",";
                }
            }
            Iterator<Action> actionsIt = l_e_actions.iterator();
            inputVariables += "l" + actionsIt.next().toString().toLowerCase()+",";
            while(actionsIt.hasNext()){
                inputVariables += "l" + actionsIt.next().toString().toLowerCase()+",";
            }

            if(!formulasAss.isEmpty()) {
                Iterator<Formula> formIt = formulasAss.iterator();
                inputVariables += formIt.next().toString().toLowerCase().replace("_","").replace("F","").replace(".","") +",";
                while(formIt.hasNext()){
                    inputVariables += formIt.next().toString().toLowerCase().replace("_","").replace("F","").replace(".","")+",";
                }
            }
            if(!formulasGar.isEmpty()) {
                Iterator<Formula> formIt = formulasGar.iterator();
                inputVariables += formIt.next().toString().toLowerCase().replace("_","").replace("F","").replace(".","") +",";
                while(formIt.hasNext()){
                    inputVariables += formIt.next().toString().toLowerCase().replace("_","").replace("F","").replace(".","")+",";
                }
            }

            // Get output variables
            String outputVariables = "--outs=";
            Iterator<Action> actionsContIt = l_c_actions.iterator();
            outputVariables += "lc" + actionsContIt.next().toString().toLowerCase()+",";
            while(actionsContIt.hasNext()){
                outputVariables += "lc" + actionsContIt.next().toString().toLowerCase()+",";
            }
            outputVariables += "none";

            /**
             *
             * Assumptions
             *
             **/

            // Mutual Exclusion between variables
            String envMutualExclusion = envMutualExclusionBuilder(formulasAss, formulasGar, statesIndexes, l_e_actions);

            // Variables Initialization
            String envVariableInit = envVariableInit(formulasAss, formulasGar, statesIndexes);

            // Env Rule 4
            String envRule4 = envRule4Builder(transitionsByLts, statesIndexes, labelsByLts);

            // Env Rule 5
            String envRule5 = envRule5Builder(l_c_actions);

            // Env Rule 6
            String envRule6 = envRule6Builder(transitionsByLts, statesIndexes, l_e_actions, labelsByLts);

            // Env Rule 7
            // TODO: only supports conjunctions of FluentPropositionalVariable and requires a guarantee
            String envRule7 = envRule7Builder(formulasAss, formulasGar, l_e_actions);

            String assumptions
                    = "( " + envVariableInit
                    + "&" + envMutualExclusion
                    //+ " & " + envVariableInit
                    + " & (" + envRule4 + ")"
                    + " & (" + envRule5 + ")"
                    + " & (" + envRule6 + ")"
                    + " & (" + envRule7 + "))";


            /**
             *
             * Guarantees
             *
             **/

            // Rule G1
            String sysRule1 = "";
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
                            sysRule1 += "G (s"+LTSKey+stateToCheck+" -> (!lc" + controllableAction+ ")) & ";
                        }
                    }
                }
            }
            sysRule1 = sysRule1.substring(0, sysRule1.length() - 2);


            // Rule G2
            // Regla 2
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
            String sysRule2 = "";
            if(!rule_info.isEmpty()) {
                sysRule2 += "G (none -> (" ;
                //writerFile.write(("gar always l_c=None -> "));
                Integer cantLabels = 0;
                for (Map.Entry<Action, Map<Integer, Set<State>>> eachRule : rule_info.entrySet()) {
                    Action uncontrollableActionRule = eachRule.getKey();
                    if(!eachRule.getValue().isEmpty() && !uncontrollableActionRule.equals("tau")){
                        sysRule2 += "(";
                        Integer cantAuto = 0;
                        for (Map.Entry<Integer, Set<State>> eachTransition : eachRule.getValue().entrySet()) {
                            Integer LTSKey = eachTransition.getKey();
                            if (!eachTransition.getValue().isEmpty()) {
                                sysRule2 += "(";
                                Integer k = 0;
                                for (State stateFrom : eachTransition.getValue()) {
                                    sysRule2 += "s"+ LTSKey + stateFrom;
                                    k++;
                                    if (k < eachTransition.getValue().size()) {
                                        sysRule2 += " | ";
                                    }
                                }
                                sysRule2 +=")";
                                cantAuto++;
                                if (cantAuto < eachRule.getValue().size()) {
                                    sysRule2 += " & ";
                                }
                            }
                        }
                        sysRule2 +=")";
                        cantLabels++;
                        if (cantLabels < rule_info.keySet().size()) {
                            sysRule2 += " | ";
                        }


                    }else{ cantLabels++; }
                }
                sysRule2 +="))";

            }

            String guarantees = "(" + sysRule1 + ") & (" + sysRule2 + ")";


            // Regla LIVENESS
            String asmLiveness = "";
            for (Formula formA : formulasAss){
                asmLiveness += "(GF (" + getFluentsVariableFromFormula(formA) + ")) & ";
            }
            if(!formulasAss.isEmpty()){
                asmLiveness = asmLiveness.substring(0, asmLiveness.length() - 2);
                assumptions += " & ("+asmLiveness+")";
            }

            String garLiveness = "";
            for (Formula formG : formulasGar){
                garLiveness += "(GF (" + getFluentsVariableFromFormula(formG) + ")) & ";
            }
            if(!formulasGar.isEmpty()){
                garLiveness = garLiveness.substring(0, garLiveness.length() - 2);
                guarantees += " & ("+garLiveness+")";
            }


            String formula = "(" + assumptions + ") -> (" + guarantees + ")";

            System.currentTimeMillis();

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


        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void binaryTranslate(List<LTS<State,Action>> ltss, Set<Action> controllable, HashSet<Formula> formulasAss, HashSet<Formula> formulasGar) {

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

            HashMap<Integer, Integer> statesByLTS = new HashMap<Integer, Integer>();

            HashMap<Integer, Map<State, BinaryRelation<Action, State>>> transitionsByLts = new HashMap<>();
            Set<Action> uncontrollable = null;

            // Itero entre los LTS de la composición.
            Integer idLTS=0;
            while (it.hasNext()){

                lts = it.next();
                statesByLTS.put(idLTS, lts.getStates().size());
                idLTS++;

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

                }
                ltsNumber++;
            }

            /**
             *
             * STRIX
             */

            // States of each LTS will be represented with log(#states) variables.
            // For example: LTS 0 with 8 states (S00, .., S07) will be represented with 3 variables
            // S00 will be (!S00 && !S01 && !S02)
            // S06 will be (!S00 && S01 && S02)

            // Get input variables
            String inputVariables = "--ins=";
            for(Map.Entry<Integer, Set<State>> indexState : statesIndexes.entrySet()){
                Integer lts_number = indexState.getKey();
                int statesSum = indexState.getValue().size();
                int binarySumVariables = (int) Math.ceil(Math.log(statesSum) / Math.log(2));

                for(int k=0; k<binarySumVariables; k++){
                    inputVariables += "s" + lts_number + "" + k + ",";
                }
            }
            Iterator<Action> actionsIt = l_e_actions.iterator();
            inputVariables += "l" + actionsIt.next().toString().toLowerCase()+",";
            while(actionsIt.hasNext()){
                inputVariables += "l" + actionsIt.next().toString().toLowerCase()+",";
            }

            if(!formulasAss.isEmpty()) {
                Iterator<Formula> formIt = formulasAss.iterator();
                inputVariables += formIt.next().toString().toLowerCase().replace("_","").replace("F","").replace(".","") +",";
                while(formIt.hasNext()){
                    inputVariables += formIt.next().toString().toLowerCase().replace("_","").replace("F","").replace(".","")+",";
                }
            }
            if(!formulasGar.isEmpty()) {
                Iterator<Formula> formIt = formulasGar.iterator();
                inputVariables += formIt.next().toString().toLowerCase().replace("_","").replace("F","").replace(".","") +",";
                while(formIt.hasNext()){
                    inputVariables += formIt.next().toString().toLowerCase().replace("_","").replace("F","").replace(".","")+",";
                }
            }

            // Get output variables
            String outputVariables = "--outs=";
            Iterator<Action> actionsContIt = l_c_actions.iterator();
            outputVariables += "lc" + actionsContIt.next()+",";
            while(actionsContIt.hasNext()){
                outputVariables += "lc" + actionsContIt.next()+",";
            }
            outputVariables += "none";

            String variablesOfStrix = inputVariables + " " + outputVariables;
            /**
             *
             * Assumptions
             *
             **/

            // Mutual Exclusion between variables
            String envMutualExclusion = envMutualExclusionBuilder(formulasAss, formulasGar, statesIndexes, l_e_actions);

            // Variables Initialization
            String envVariableInit = envVariableInitBinary(formulasAss, formulasGar, statesIndexes);

            // Env Rule 4
            String envRule4 = envRule4BuilderBinary(transitionsByLts, statesIndexes, labelsByLts);

            // Env Rule 5
            String envRule5 = envRule5Builder(l_c_actions);

            // Env Rule 6
            String envRule6 = envRule6BuilderBinary(transitionsByLts, statesIndexes, l_e_actions, labelsByLts);

            // Env Rule 7
            // TODO: only supports conjunctions of FluentPropositionalVariable and requires a guarantee
            String envRule7 = envRule7Builder(formulasAss, formulasGar, l_e_actions);

            String assumptions
                    = "( " + envVariableInit
                    // + "&" + envMutualExclusion
                    //+ " & " + envVariableInit
                    + " & (" + envRule4 + ")"
                    + " & (" + envRule5 + ")"
                    + " & (" + envRule6 + ")"
                    + " & (" + envRule7 + "))";


            /**
             *
             * Guarantees
             *
             **/

            // Rule G1
            String sysRule1 = "";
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
                            String binaryRep = getBinaryRepresentationFrom(LTSKey, stateToCheck, statesIndexes);
                            sysRule1 += "G ("+ binaryRep +" -> ! lc" + controllableAction+ ") & ";
                        }
                    }
                }
            }
            sysRule1 = sysRule1.substring(0, sysRule1.length() - 2);


            // Rule G2
            // Regla 2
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
            String sysRule2 = "";
            if(!rule_info.isEmpty()) {
                sysRule2 += "G ((none) -> ((" ;
                Integer cantLabels = 0;
                for (Map.Entry<Action, Map<Integer, Set<State>>> eachRule : rule_info.entrySet()) {
                    Action uncontrollableActionRule = eachRule.getKey();
                    if(!eachRule.getValue().isEmpty() && !uncontrollableActionRule.equals("tau")){
                        sysRule2 += "(";
                        Integer cantAuto = 0;
                        for (Map.Entry<Integer, Set<State>> eachTransition : eachRule.getValue().entrySet()) {
                            Integer LTSKey = eachTransition.getKey();
                            if (!eachTransition.getValue().isEmpty()) {
                                sysRule2 += "(";
                                Integer k = 0;
                                for (State stateFrom : eachTransition.getValue()) {
                                    String binaryRep = getBinaryRepresentationFrom(LTSKey, stateFrom, statesIndexes);
                                    // sysRule2 += "s"+ LTSKey + stateFrom;
                                    sysRule2 += binaryRep;
                                    k++;
                                    if (k < eachTransition.getValue().size()) {
                                        sysRule2 += " | ";
                                    }
                                }
                                sysRule2 +=")";
                                cantAuto++;
                                if (cantAuto < eachRule.getValue().size()) {
                                    sysRule2 += " & ";
                                }
                            }
                        }
                        sysRule2 +=")";
                        cantLabels++;
                        if (cantLabels < rule_info.keySet().size()) {
                            sysRule2 += " | ";
                        }


                    }else{ cantLabels++; }
                }
                sysRule2 +=")))";

            }

            String guarantees = "(" + sysRule1 + ") & (" + sysRule2 + ")";


            // Regla LIVENESS
            String asmLiveness = "";
            for (Formula formA : formulasAss){
                asmLiveness += "(G (F(" + getFluentsVariableFromFormula(formA) + "))) & ";
            }
            if(!formulasAss.isEmpty()){
                asmLiveness = asmLiveness.substring(0, asmLiveness.length() - 2);
                assumptions += " & ("+asmLiveness+")";
            }

            String garLiveness = "";
            for (Formula formG : formulasGar){
                garLiveness += "(G(F (" + getFluentsVariableFromFormula(formG) + "))) & ";
            }
            if(!formulasGar.isEmpty()){
                garLiveness = garLiveness.substring(0, garLiveness.length() - 2);
                guarantees += " & ("+garLiveness+")";
            }


            String formula = "(" + assumptions + ") -> (" + guarantees + ")";

            System.currentTimeMillis();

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


        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }





    // Non-binary
    private String envRule7Builder(HashSet<Formula> formulasAss, HashSet<Formula> formulasGar, HashSet<Action> l_e_actions) throws IOException {
        String assRule = "";
        if(!formulasAss.isEmpty()){
            assRule += "(";
            for (Formula formulaG : formulasAss){
                assRule += envformulasFluentRule7(formulaG, l_e_actions);
            }
            assRule += ") & ";
        }

        String garRule="";
        if(!formulasGar.isEmpty()){
            garRule += "(";
            for (Formula formulaG : formulasGar){
                garRule += envformulasFluentRule7(formulaG, l_e_actions) + " & ";
            }
            garRule = garRule.substring(0, garRule.length() - 2);
            garRule += ")";
        }

        return "G(" + assRule + garRule + ")";
    }

    private String envformulasFluentRule7(Formula formG, HashSet<Action> l_e_actions) throws IOException {
        String result = "";
        if (formG instanceof FluentPropositionalVariable) {

            for (Symbol initAction : ((FluentPropositionalVariable) formG).getFluent().getInitiatingActions()){
                result += "G( X(l" +initAction.toString().toLowerCase().replace(".","").replace("_","") + ") -> X("
                        + ((FluentPropositionalVariable) formG).getFluent().getName().toLowerCase().replace("_","").replace("F","").replace(".","")
                        + ")" + ") & ";
            }
            for (Symbol terminatingAction : ((FluentPropositionalVariable) formG).getFluent().getTerminatingActions()){
                if(terminatingAction.toString().equals("*")){
                    for (Symbol initAction : ((FluentPropositionalVariable) formG).getFluent().getInitiatingActions()){
                        result += "G ( X(! l" +initAction.toString().toLowerCase().replace("_","").replace("F","").replace(".","")  + ") -> X(! " + ((FluentPropositionalVariable) formG).getFluent().getName().toLowerCase().replace("_","").replace("F","").replace(".","") + ")" + ") & ";
                    }
                }else{
                    result += "G (X(l" +terminatingAction.toString().toLowerCase().replace("_","").replace("F","").replace(".","")  + ") -> X(! " + ((FluentPropositionalVariable) formG).getFluent().getName().toLowerCase().replace("_","").replace("F","").replace(".","") + ")" + ") & ";
                }
            }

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
                result += "( G X(l" +actionWithoutFluent.toString().toLowerCase().replace(".","") + ") & (" + ((FluentPropositionalVariable) formG).getName().replace(".","").toLowerCase().replace("_","").replace("F","").replace(".","") + ") -> X(" + ((FluentPropositionalVariable) formG).getFluent().getName().toLowerCase().replace("_","").replace("F","").replace(".","") + ")" + ") & ";
                result += "( G X(l" +actionWithoutFluent.toString().toLowerCase().replace(".","") + ") & (! " + ((FluentPropositionalVariable) formG).getName().replace(".","").toLowerCase().replace("_","").replace("F","").replace(".","") + ") -> X(!" + ((FluentPropositionalVariable) formG).getFluent().getName().toLowerCase().replace("_","").replace("F","").replace(".","") + ")" + ") & ";
            }
        }
        result = result.substring(0, result.length() - 2);
        return result;
    }

    private static <State, Action> String envRule6Builder(HashMap<Integer, Map<State, BinaryRelation<Action, State>>> transitionsByLts, HashMap<Integer, Set<State>> statesIndexes, HashSet<Action> l_e_actions, HashMap<Integer, Set<Action>> labelsByLts) {
        String envRule6 = "";
        for(Map.Entry<Integer, Map<State, BinaryRelation<Action, State>>> transitionsLTS : transitionsByLts.entrySet()){
            Integer LTSKey = transitionsLTS.getKey();
            Set<State> statesLTS = statesIndexes.get(LTSKey);
            Set<Action> labelsNotInLTS = new HashSet<>(l_e_actions);
            labelsNotInLTS.removeAll(labelsByLts.get(LTSKey));

            for(State stateToCheck : statesLTS){
                for(Action labelNotInLTS : labelsNotInLTS){
                    envRule6 += "G (s" + LTSKey + stateToCheck + " & X(l" + labelNotInLTS + ") -> X(s" + LTSKey  + stateToCheck + ")) & ";
                }
            }
        }
        envRule6 = envRule6.substring(0, envRule6.length() - 2);
        return envRule6;
    }

    private static <State, Action> String envRule6BuilderBinary(HashMap<Integer, Map<State, BinaryRelation<Action, State>>> transitionsByLts, HashMap<Integer, Set<State>> statesIndexes, HashSet<Action> l_e_actions, HashMap<Integer, Set<Action>> labelsByLts) {
        String envRule6 = "";
        for(Map.Entry<Integer, Map<State, BinaryRelation<Action, State>>> transitionsLTS : transitionsByLts.entrySet()){
            Integer LTSKey = transitionsLTS.getKey();
            Set<State> statesLTS = statesIndexes.get(LTSKey);
            Set<Action> labelsNotInLTS = new HashSet<>(l_e_actions);
            labelsNotInLTS.removeAll(labelsByLts.get(LTSKey));

            for(State stateToCheck : statesLTS){
                for(Action labelNotInLTS : labelsNotInLTS){
                    String binaryRep = getBinaryRepresentationFrom(LTSKey, stateToCheck, statesIndexes);
                    envRule6 += "G ((" + binaryRep + " & X(l" + labelNotInLTS.toString().toLowerCase() + ")) -> (X(" + binaryRep + "))) & ";
                }
            }
        }
        if(!envRule6.isEmpty())
            envRule6 = envRule6.substring(0, envRule6.length() - 2);
        return envRule6;
    }

    private static <Action> String envRule5Builder(HashSet<Action> l_c_actions) {
        String envRule5 = "G( ";
        for(Action contAction : l_c_actions){
            envRule5 += "((X(l" + contAction.toString().toLowerCase() + ")) -> (lc" + contAction.toString().toLowerCase() + ")) & ";
        }
        envRule5 = envRule5.substring(0, envRule5.length() - 2);
        envRule5 += " ) ";
        return envRule5;
    }

    private static <State, Action> String envRule4Builder(HashMap<Integer, Map<State, BinaryRelation<Action, State>>> transitionsByLts, HashMap<Integer, Set<State>> statesIndexes, HashMap<Integer, Set<Action>> labelsByLts) {
        String envRule4 = "";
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
                                envRule4 += "G (s"+LTSKey+stateToCheck + " & " + "X(l"+ labelToCheck +") -> X(s"+LTSKey + transitionRelation.getSecond() + ")) & ";
                            }
                        }
                        if(!enabledLabel){
                            // Regla de False
                            envRule4 += "(s"+LTSKey+stateToCheck + " & " + "X(l"+ labelToCheck +") -> false) & ";
                        }
                    }
                }
            }
        }
        envRule4 = envRule4.substring(0, envRule4.length() - 2);
        return envRule4;
    }

    private static <State, Action> String
    getBinaryRepresentationFrom(Integer ltsNumber,
                                State stateToCheck,
                                HashMap<Integer, Set<State>> statesIndexes){

        // it must return an string with binary representation of stateToCheck for the ltsNumber
        // for example, for an LTS (with number 2) with 12 states we will have 4 variables (S20, S21, S22, S23)
        // also, state 4 will be represented as "!S20 & !S21 & S22 & S23" (0100)
        long number = (long) stateToCheck;
        StringBuilder binary = new StringBuilder();
        int indexOfVariable = 0;
        int binarySumVariables = (int) Math.ceil(Math.log(statesIndexes.get(ltsNumber).size()) / Math.log(2));

        while (number > 0) {
            String variableToInsert = (number % 2)==0 ? "!s"+ltsNumber+indexOfVariable : "s"+ltsNumber+indexOfVariable;
            binary.append(variableToInsert);
            number /= 2;
            if(number >0){
                binary.append( " & ");
            }
            indexOfVariable++;
        }
        while(indexOfVariable < (binarySumVariables)){
            if(!(binary.length() ==0))
                binary.append(" & ");
            binary.append("!s"+ltsNumber+indexOfVariable);
            indexOfVariable++;
        }

        return binary.toString();
    }

    private static <State, Action> String
        envRule4BuilderBinary(HashMap<Integer, Map<State, BinaryRelation<Action, State>>> transitionsByLts,
                              HashMap<Integer, Set<State>> statesIndexes,
                              HashMap<Integer, Set<Action>> labelsByLts) {
        String envRule4 = "";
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
                                    && labelToCheck.equals(transitionRelation.getFirst().toString().toLowerCase().replace(".",""))){
                                // Agrego etiqueta de transición
                                enabledLabel = true;
                                String binaryRep = getBinaryRepresentationFrom(LTSKey, stateToCheck, statesIndexes);
                                String binaryRepDst = getBinaryRepresentationFrom(LTSKey, transitionRelation.getSecond(), statesIndexes);
                                envRule4 += "G (("+ binaryRep + " & " + "X(l"+ labelToCheck.toString().toLowerCase() +")) -> (X(" + binaryRepDst + "))) & ";
                            }
                        }
                        if(!enabledLabel){
                            // Regla de False
                            String binaryRep = getBinaryRepresentationFrom(LTSKey, stateToCheck, statesIndexes);
                            envRule4 += "G (("+ binaryRep + " & " + "X(l"+ labelToCheck.toString().toLowerCase() +")) -> (false)) & ";
                        }
                    }
                }
            }
        }
        envRule4 = envRule4.substring(0, envRule4.length() - 2);
        return envRule4;
    }



    private static <State> String envVariableInit(HashSet<Formula> formulasAss, HashSet<Formula> formulasGar, HashMap<Integer, Set<State>> statesIndexes) {
        // 1) S_{x}_{i} (x: automaton, i: number of state)
        String variable_init_lts = "(";
        for(Map.Entry<Integer, Set<State>> indexState : statesIndexes.entrySet()){
            Integer lts_number = indexState.getKey();
            Iterator<State> stateIt = indexState.getValue().iterator();
            variable_init_lts += "s" + lts_number + "0 & ";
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

    private static <State> String envVariableInitBinary(HashSet<Formula> formulasAss, HashSet<Formula> formulasGar, HashMap<Integer, Set<State>> statesIndexes) {
        // 1) S_{x}_{i} (x: automaton, i: number of state)
        String variable_init_lts = "(";
        for(Map.Entry<Integer, Set<State>> indexState : statesIndexes.entrySet()){ // for each LTS
            Integer lts_number = indexState.getKey();
            int binarySumVariables = (int) Math.ceil(Math.log(indexState.getValue().size()) / Math.log(2));
            for(int binaryVar=0; binaryVar<binarySumVariables; binaryVar++){
                variable_init_lts += "! s" + lts_number + binaryVar + " & ";
            }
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
            variable_init_ass = "(! " + formIt.next().toString().toLowerCase().replace("_","").replace("F","");
            while(formIt.hasNext()){
                variable_init_ass += " && ! " + formIt.next().toString().toLowerCase().replace("_","").replace("F","");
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
            mutual_exclusion_lts += "(s" + lts_number + stateIt.next();
            while(stateIt.hasNext()){
                mutual_exclusion_lts += " XOR s" + lts_number + stateIt.next();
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
        mutual_exclusion_labels += "l" + actionsIt.next();
        while(actionsIt.hasNext()){
            mutual_exclusion_labels += " XOR " + "l" + actionsIt.next();
        }
        mutual_exclusion_labels += ")";

        mutual_exclusion += mutual_exclusion_labels;
        if(formulasGar.size()>1)
            mutual_exclusion += " & ";

        // 3) Fl_{i}
        // Agarro fórmulas Assumptions y extraigo todos sus fluents
        // TODO: only supports conjunctions of FluentPropositionalVariable and requires a guarantee
        String mutual_exclusion_fluents_assumptions="";
        String mutual_exclusion_fluents_guarantees="";
        if(formulasAss.size() > 1) {
            mutual_exclusion_fluents_assumptions = mutualExclusionFluents(formulasAss);
            mutual_exclusion += mutual_exclusion_fluents_assumptions + " & ";

        }
        if(formulasGar.size() > 1) {
            mutual_exclusion_fluents_guarantees = mutualExclusionFluents(formulasGar);
            mutual_exclusion += mutual_exclusion_fluents_guarantees;
        }

        mutual_exclusion += ")";
        return mutual_exclusion;
    }

    private String mutualExclusionFluents(HashSet<Formula> formulas) {
        assert(!formulas.isEmpty());
        Iterator<Formula> formIt = formulas.iterator();
        String mutual_exclusion_fluents = "G (" + formIt.next().toString().toLowerCase().replace("_","").replace("F","").replace(".","");
        while(formIt.hasNext()){
            mutual_exclusion_fluents += " XOR " + formIt.next().toString().toLowerCase().replace("_","").replace("F","").replace(".","");
        }
        mutual_exclusion_fluents += ")";
        return mutual_exclusion_fluents;
    }

    private String getFluentsVariableFromFormula(Formula formG) throws IOException {
        if (formG instanceof FluentPropositionalVariable) {
            return ((FluentPropositionalVariable) formG).getName().toString().toLowerCase().replace("_","").replace("F","").replace(".","");
        }else if(formG instanceof AndFormula){
            String left = getFluentsVariableFromFormula(((AndFormula) formG).getLeftFormula());
            String right = getFluentsVariableFromFormula(((AndFormula) formG).getRightFormula());
            return "("+left+" & "+right+")";
        }else if(formG instanceof OrFormula){
            String left = getFluentsVariableFromFormula(((OrFormula) formG).getLeftFormula());
            String right = getFluentsVariableFromFormula(((OrFormula) formG).getRightFormula());
            return "("+left+" | "+right+")";
        }
        return "";
    }




}