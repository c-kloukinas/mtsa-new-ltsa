package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.TranslateToRS;

import MTSSynthesis.ar.dc.uba.model.condition.*;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Status;
import ltsa.lts.MyHashQueue;

import java.util.*;


import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class TranslateToSpectra<State, Action> {

    private FileWriter writerFile;
    private HashSet<FluentPropositionalVariable> fluentsG = new HashSet<FluentPropositionalVariable>();
    private HashSet<String> allUncontrollableLabels  = new HashSet<>();
    private Set<String> processedFluents = new HashSet<>();

    private void extractFluentAndWrite(Formula formula, Set<FluentPropositionalVariable> fluents) throws IOException {
        if (formula instanceof FluentPropositionalVariable) {
            fluents.add((FluentPropositionalVariable) formula);
        }
        writeEnvVarFluent(formula);
    }
    private void processFormulaFluents(List<Formula> formulas, Set<String> environmentActions) throws IOException {
        for (Formula formula : formulas) {
            writeFluentsIn(formula, environmentActions);
        }
        writeLine();
    }

    public void translate(List<MTS<Long, String>> ltss,
                          Set controllable,
                          List<Formula> formulasAss, List<Formula> formulasGar) {
        System.out.print("Translating ..");
        String basePath = System.getProperty("mtsa.spectra.input.base.path",
                Paths.get("maven-root", "mtsa","SpectraEngineResources", "input").toString());
        File specFile = new File(basePath, "filename.spectra");

        // Try-with-resources para manejo automático de streams
        try (FileWriter writer = new FileWriter(specFile)) {
            this.writerFile = writer;
            writeSpecTitle("TranslatedLTS");

            // Usamos una lista de nuestro objeto contenedor en lugar de 6 HashMaps
            List<LTSMetadata> processedLTS = new ArrayList<>();
            Set<String> allEnvironmentActions = new HashSet<>(); // L_e
            Set<String> allControllableActions = new HashSet<>(); // L_c

            for (MTS<Long, String> lts : ltss) {
                if (!lts.getClass().getSimpleName().equals("MTSImpl")) continue;

                LTSMetadata meta = new LTSMetadata(lts);

                // 1. Limpieza y Clasificación de Acciones
                Set<String> cleanActions = lts.getActions().stream()
                        .filter(a -> !a.equals("tau"))
                        .map(this::getCleanStringAction)
                        .collect(Collectors.toSet());

                // 2. Limpieza de las acciones controlables de referencia
                Set<String> cleanControllableReference = (Set<String>) controllable.stream()
                        .map(this::getCleanStringAction)
                        .collect(Collectors.toSet());

                meta.actions = cleanActions;

                // 3. Ahora el filtro funcionará correctamente
                meta.controllable = cleanActions.stream()
                        .filter(cleanControllableReference::contains)
                        .collect(Collectors.toSet());

                meta.uncontrollable = new HashSet<>(cleanActions);
                meta.uncontrollable.removeAll(meta.controllable);

                // 2. Actualización de Sets Globales (L_e y L_c)
                allEnvironmentActions.addAll(cleanActions);
                allControllableActions.addAll(meta.controllable);
                allUncontrollableLabels.addAll(meta.uncontrollable);

                processedLTS.add(meta);
            }

            // --- Extracción de alfabetos globales ---
            Set<String> allEnvActions = processedLTS.stream()
                    .flatMap(m -> m.actions.stream())
                    .collect(Collectors.toSet());

            allControllableActions = processedLTS.stream()
                    .flatMap(m -> m.controllable.stream())
                    .collect(Collectors.toSet());

            // --- Escritura en el archivo .spectra ---
            writer.write("// Environment variables (L_e)\n");
            writer.write(String.format("env { %s } l_e;\n\n", String.join(", ", allEnvActions)));

            // Seteo las variables que representan a los estados de cada LTS
            for (int i = 0; i < processedLTS.size(); i++) {
                LTSMetadata meta = processedLTS.get(i);

                // Generamos la lista de estados s0, s1, ... sN
                String statesList = meta.states.stream()
                        .map(state -> "s" + state)
                        .sorted() // Ordenar estados ayuda a la depuración visual en el archivo
                        .collect(Collectors.joining(", "));

                // Definimos la variable de estado en Spectra
                writerFile.write(String.format("env { %s } states_%d;\n", statesList, i));
            }

            // Imprimo acciones L_c
            writerFile.write("// System variables \n");
            String controllableActions = String.join(", ", allControllableActions);
            writerFile.write(String.format("sys { None, %s } l_c; \n", controllableActions));

            // Imprimo estados iniciales extrayendo de la lista procesada
            for (int i = 0; i < processedLTS.size(); i++) {
                LTSMetadata meta = processedLTS.get(i);
                String stateVar = "states_" + i;
                String startValue = "s" + meta.initialState;

                writerFile.write(String.format("asm ini %s = %s; \n", stateVar, startValue));
            }

            // Imprimo l_e con cualquier valor inicial (evitando errores si el set está vacío)
            allControllableActions.stream().findFirst().ifPresent(firstAction -> {
                try {
                    writerFile.write(String.format("asm ini l_e = %s; \n", firstAction));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });

            // Proceso fórmulas de Asunciones (Assumptions)
            for (Formula formAss : formulasAss) {
                extractFluentAndWrite(formAss, fluentsG);
            }

            // Proceso fórmulas de Garantías (Guarantees)
            for (Formula formGar : formulasGar) {
                extractFluentAndWrite(formGar, fluentsG);
            }

            writerFile.write("// System initial states\n");

            boolean initialWithControllable = false;
            boolean initialWithUncontrollable = false;

            // Iteramos directamente sobre nuestra lista de metadatos
            for (int i = 0; i < processedLTS.size(); i++) {
                LTSMetadata meta = processedLTS.get(i);

                // Obtenemos las transiciones desde el estado inicial de este LTS
                BinaryRelation<String, Long> initialTransitions = meta.transitions.get(meta.initialState);
                if (initialTransitions == null) continue;

                for (Pair<String, Long> transition : initialTransitions) {
                    String rawAction = transition.getFirst();
                    String cleanAction = getCleanStringAction(rawAction);

                    // Verificamos si la transición es válida en la composición de todos los LTS
                    if (isCompositionTransition(i, rawAction, processedLTS)) {
                        if (meta.uncontrollable.contains(cleanAction)) {
                            initialWithUncontrollable = true;
                        } else {
                            initialWithControllable = true;
                        }
                    }
                }
            }

            // Determinamos la restricción inicial para la variable l_c (Garantía de sistema)
            writeInitialLcConstraint(initialWithControllable, initialWithUncontrollable);


            writerFile.write("// Regla 4 -> Evolución de estados (Environment)\n");
            for (int i = 0; i < processedLTS.size(); i++) {
                LTSMetadata meta = processedLTS.get(i);
                String stateVar = "states_" + i;

                for (Map.Entry<Long, BinaryRelation<String, Long>> stateEntry : meta.transitions.entrySet()) {
                    long stateFrom = stateEntry.getKey();
                    BinaryRelation<String, Long> relations = stateEntry.getValue();

                    Set<String> enabledInState = new HashSet<>();

                    // 1. Transiciones Positivas: (Estado actual & Siguiente Acción) -> Siguiente Estado
                    for (Pair<String, Long> rel : relations) {
                        String cleanLabel = getCleanStringAction(rel.getFirst());
                        enabledInState.add(cleanLabel);

                        String targetState = formatTargetState(rel.getSecond());

                        writerFile.write(String.format(
                                "asm always (%s = s%d & next(l_e = %s)) -> next(%s = %s);\n",
                                stateVar, stateFrom, cleanLabel, stateVar, targetState
                        ));
                    }

                    // 2. Transiciones Negativas: Si la acción está en mi alfabeto pero no habilitada, l_e no puede ser esa acción
                    Set<String> disabledInState = new HashSet<>(meta.actions);
                    disabledInState.removeAll(enabledInState);

                    if (!disabledInState.isEmpty()) {
                        String constraints = disabledInState.stream()
                                .map(lbl -> "l_e != " + lbl)
                                .collect(Collectors.joining(" & "));

                        writerFile.write(String.format(
                                "asm always (%s = s%d -> next(%s));\n",
                                stateVar, stateFrom, constraints
                        ));
                    }
                }
            }

            writeLine();
            writerFile.write("// Regla de sincronización: l_e sigue a l_c para acciones controlables\n");
            for (String action : allControllableActions) {
                writerFile.write(String.format(
                        "asm always (next(l_e = %s) -> l_c = %s);\n",
                        action, action
                ));
            }

            writerFile.write("// Regla de stuttering: Estados de LTSs que no cambian si la etiqueta no está en su alfabeto\n");
            for (int i = 0; i < processedLTS.size(); i++) {
                LTSMetadata meta = processedLTS.get(i);
                String stateVar = "states_" + i;

                // Calculamos las acciones que NO pertenecen a este autómata
                Set<String> labelsNotInLts = new HashSet<>(allEnvActions);
                labelsNotInLts.removeAll(meta.actions);

                if (!labelsNotInLts.isEmpty()) {
                    // Creamos la disyunción: (l_e=a | l_e=b | ...)
                    String actionDisjunction = labelsNotInLts.stream()
                            .map(label -> "l_e = " + label)
                            .collect(Collectors.joining(" | "));

                    for (Long state : meta.states) {
                        writerFile.write(String.format(
                                "asm always (%s = s%d & next(%s)) -> next(%s = s%d);\n",
                                stateVar, state, actionDisjunction, stateVar, state
                        ));
                    }
                }
            }

            writeLine();
            writerFile.write("// Inyección de fluents en fórmulas de Asunciones y Garantías\n");
            processFormulaFluents(formulasAss, allEnvActions);
            processFormulaFluents(formulasGar, allEnvActions);


            writerFile.write("// Regla: Restricciones de acciones controlables por estado (Garantías)\n");
            for (int i = 0; i < processedLTS.size(); i++) {
                LTSMetadata meta = processedLTS.get(i);
                String stateVar = "states_" + i;

                for (Long state : meta.states) {
                    // Obtenemos las acciones controlables habilitadas en este estado específico
                    BinaryRelation<String, Long> relations = meta.transitions.get(state);
                    Set<String> enabledControllable = (relations == null) ? Collections.emptySet() :
                            relations.stream()
                                    .filter(rel -> !rel.getSecond().equals(-1L)) // Filtramos estados de error
                                    .map(rel -> getCleanStringAction(rel.getFirst()))
                                    .filter(meta.controllable::contains)
                                    .collect(Collectors.toSet());

                    // Las prohibidas son las controlables totales del LTS menos las habilitadas en este estado
                    Set<String> disabledControllable = new HashSet<>(meta.controllable);
                    disabledControllable.removeAll(enabledControllable);

                    if (!disabledControllable.isEmpty()) {
                        String constraints = disabledControllable.stream()
                                .map(action -> "l_c != " + action)
                                .collect(Collectors.joining(" & "));

                        writerFile.write(String.format(
                                "gar always (%s = s%d -> (%s));\n",
                                stateVar, state, constraints
                        ));
                    }
                }
            }

            writerFile.write("// Regla: l_c no puede ser None si solo hay acciones controlables habilitadas\n");
            // 1. Pre-limpiamos el set de controlables para que coincida con getCleanStringAction
            Set<String> cleanControllable = (Set<String>) controllable.stream()
                    .map(this::getCleanStringAction)
                    .collect(Collectors.toSet());

// 2. Identificamos qué estados de cada LTS NO tienen salidas no controlables POSIBLES
// Ojo: Una acción no controlable en el LTS 'i' puede estar bloqueada por el LTS 'j'
            Map<Integer, Set<Long>> statesSafeFromUncontrollableByLTS = new HashMap<>();

            for (int i = 0; i < processedLTS.size(); i++) {
                LTSMetadata meta = processedLTS.get(i);
                statesSafeFromUncontrollableByLTS.put(i, new HashSet<>());

                for (Long state : meta.states) {
                    BinaryRelation<String, Long> transitions = meta.transitions.get(state);
                    if (transitions == null) {
                        // Si no hay transiciones, técnicamente no hay no controlables
                        statesSafeFromUncontrollableByLTS.get(i).add(state);
                        continue;
                    }

                    // Verificamos si existe alguna acción no controlable que pueda ocurrir en la COMPOSICIÓN
                    // cuando este LTS está en este estado específico.
                    int finalI = i;
                    boolean hasPossibleUncontrollable = transitions.stream()
                            .map(rel -> getCleanStringAction(rel.getFirst()))
                            .filter(action -> !cleanControllable.contains(action)) // Es no controlable
                            .anyMatch(action -> isCompositionTransition(finalI, action, processedLTS));

                    if (!hasPossibleUncontrollable) {
                        statesSafeFromUncontrollableByLTS.get(i).add(state);
                    }
                }
            }

// 3. Generamos la regla: Si CUALQUIER LTS está en un estado donde sus no controlables
// están bloqueadas globalmente, l_c != None
// (O ajusta a '&' si tu semántica requiere que TODOS estén en estados seguros simultáneamente)
            StringBuilder ruleGar = new StringBuilder();
            ruleGar.append("gar always (");
            boolean firstLts = true;

            for (Map.Entry<Integer, Set<Long>> entry : statesSafeFromUncontrollableByLTS.entrySet()) {
                if (entry.getValue().isEmpty()) continue;

                if (!firstLts) ruleGar.append(" & "); // Usamos OR: si algún LTS está bloqueando lo no controlable
                firstLts = false;

                ruleGar.append("(");
                String statesExpr = entry.getValue().stream()
                        .map(s -> "states_" + entry.getKey() + "=s" + s)
                        .collect(Collectors.joining(" | "));
                ruleGar.append(statesExpr).append(")");
            }

            ruleGar.append(" -> l_c != None);");
            writerFile.write(ruleGar.toString());
//            for (int i = 0; i < processedLTS.size(); i++) {
//                LTSMetadata meta = processedLTS.get(i);
//                String stateVar = "states_" + i;
//
//                for (Long state : meta.states) {
//                    BinaryRelation<String, Long> transitions = meta.transitions.get(state);
//                    if (transitions == null) continue;
//
//                    // Verificamos si existe alguna acción  no controlable en este estado
//                    boolean hasUncontrollable = transitions.stream()
//                            .map(rel -> getCleanStringAction(rel.getFirst()))
//                            .anyMatch(meta.uncontrollable::contains);
//
//                    // Si NO hay no controlables, el sistema ESTÁ OBLIGADO a elegir una acción controlable (l_c != None)
//                    if (!hasUncontrollable) {
//                        writerFile.write(String.format(
//                                "gar always (%s = s%d -> l_c != None);\n",
//                                stateVar, state
//                        ));
//                    }
//                }
//            }

            writerFile.write("\n//// *************************\n");
            writerFile.write("//// Reglas de Liveness (Justicia)\n");

            // 1. Escribo Asunciones de Liveness (asm alwEv)
            for (Formula formA : formulasAss) {
                writerFile.write("asm alwEv (");
                writeFormula(formA);
                writerFile.write(");\n");
            }

            // 2. Escribo Garantías de Liveness (gar alwEv)
            for (Formula formG : formulasGar) {
                writerFile.write("gar alwEv (");
                writeFormula(formG);
                writerFile.write(");\n");
            }

            // 3. Cierre y limpieza del archivo
            writerFile.flush();
            writerFile.close();
            System.currentTimeMillis();
        } catch (IOException e) {
            System.err.println("Error al escribir la especificación Spectra: " + e.getMessage());
            e.printStackTrace();
        }

        // 2. Fase de Refactorización (Java 8 compatible)
        try {
            Path path = specFile.toPath();
            // Leemos todos los bytes y convertimos a String (especificando encoding)
            byte[] encoded = Files.readAllBytes(path);
            String content = new String(encoded, StandardCharsets.UTF_8);

            // Ejecutamos las limpiezas sobre la variable 'content'
            String cleanContent = content
                    .replace("-1", "e")
                    .replace("or ;", ";")
                    .replace(". ", " "); // Ajusta según necesites

            // Escribimos de vuelta al archivo
            Files.write(path, cleanContent.getBytes(StandardCharsets.UTF_8));

            System.out.println("Traducción completada y refactorizada.");
        } catch (IOException e) {
            System.err.println("Error al refactorizar el archivo final: " + e.getMessage());
        }



        /*
        try {


            /******************************************/
            // Imprimo acciones L_e
            /*
            writerFile.write("// Environment variables \n");
            writerFile.write("env { " + String.join(", ", l_e_actions) + " } l_e; \n");

            // Seteo las variables que representan a los estados de cada LTS
            for (Map.Entry<Integer, Set<Long>> entry : statesIndexes.entrySet()) {
                String states = entry.getValue().stream()
                        .map(state -> "s" + state)
                        .collect(Collectors.joining(", "));
                writerFile.write("env { " + states + "} states_" + entry.getKey() + ";\n");
            }



            // Imprimo acciones L_c
            writerFile.write("// System variables \n");
            writerFile.write("sys { None, " + String.join(", ", l_c_actions) + " } l_c; \n");



            // Imprimo estados iniciales
            for(Map.Entry<Integer, Long> initState : initialStates.entrySet()) {
                writerFile.write("asm ini states_" + initState.getKey() + " = s" + initState.getValue() + "; \n");
            }

            // Imprimo l_e con cualquier valor inicial
            writerFile.write("asm ini l_e=" + l_e_actions.iterator().next() + "; \n");



            // Agarro fórmulas Assumptions y extraigo todos sus fluents

            for(Formula formG : formulasAss){
                if (formG instanceof FluentPropositionalVariable) {
                    fluentsG.add(((FluentPropositionalVariable) formG));
                }
                writeEnvVarFluent(formG);
            }
            // Agarro fórmulas Guarantees y extraigo todos sus fluents
            for(Formula formG : formulasGar){
                if (formG instanceof FluentPropositionalVariable) {
                    fluentsG.add(((FluentPropositionalVariable) formG));
                }
                writeEnvVarFluent(formG);
            }



            // Estados iniciales del sistema
            boolean initialWithControllable = false;
            boolean initialWithUncontrollable = false;
            writerFile.write("// System initial states");
            for(Map.Entry<Integer, Map<Long, BinaryRelation<String, Long>>> transitionsLTS :
                    transitionsByLts.entrySet()) {
                Integer LTSKey = transitionsLTS.getKey();
                Long initialStateLTS = ltss.get(LTSKey).getInitialState();
                Set<String> uncontrollableLabelsInLts = uncontrollableLabelsByLts.get(LTSKey);

                BinaryRelation<String, Long> transitionsFromInitial = transitionsLTS.getValue().get(initialStateLTS);

                if (transitionsFromInitial != null) {
                    for (Pair<String, Long> transition : transitionsFromInitial) {
                        if(isCompositionTransition(LTSKey, transition.getFirst(), transitionsByLts, labelsByLts)){
                            if (uncontrollableLabelsInLts.contains(transition.getFirst().replace(".",""))) {
                                // Me fijo si es una transición posible en la composición
                                initialWithUncontrollable = true;
                            }else{
                                initialWithControllable = true;
                            }
                        }
                    }
                }
            }

            // Set l_c initial values if it is needed
            if(initialWithControllable && !initialWithUncontrollable){
                writerFile.write("// Controllable initial states\n");
                writerFile.write("gar ini l_c!=None; \n");
            } else if (!initialWithControllable && initialWithUncontrollable) {
                writerFile.write("// Unontrollable initial states\n");
                writerFile.write("gar ini l_c=None; \n");
            }





            // Evolución de los estados una vez que el ambiente eligió la etiqueta a tomar.
            writerFile.write("// Regla 4 -> Env");
            writeLine();
            for (Map.Entry<Integer, Map<Long, BinaryRelation<String, Long>>> transitionsLTS : transitionsByLts.entrySet()) {
                Integer LTSKey = transitionsLTS.getKey();
                Set<String> labelsLTS = labelsByLts.get(LTSKey);
                Map<Long, BinaryRelation<String, Long>> ltsTransitions = transitionsLTS.getValue();

                for (Map.Entry<Long, BinaryRelation<String, Long>> transition : ltsTransitions.entrySet()) {
                    Long stateFrom = transition.getKey();
                    BinaryRelation<String, Long> relations = transition.getValue();

                    // --- Paso 1: calcular etiquetas habilitadas ---
                    Set<String> enabledLabels = new HashSet<>();
                    for (Pair<String, Long> rel : relations) {
                        String label = rel.getFirst().replace(".", "");
                        enabledLabels.add(label);

                        String targetStr = rel.getSecond().toString();
                        if ("-1".equals(targetStr)) {
                            targetStr = "e";  // estado especial
                        } else {
                            targetStr = "s" + targetStr;
                        }

                        // Regla de transición válida
                        writerFile.write(
                                "asm always (states_" + LTSKey + "=s" + stateFrom +
                                        " & next(l_e=" + label + ")) -> next(states_" + LTSKey + "=" + targetStr + ");"
                        );
                        writeLine();
                    }

                    // --- Paso 2: calcular etiquetas prohibidas ---
                    Set<String> disabledLabels = new HashSet<>(labelsLTS);
                    disabledLabels.remove("tau");
                    disabledLabels.removeAll(enabledLabels);

                    if (!disabledLabels.isEmpty()) {
                        // Construyo la conjunción l_e!=a & l_e!=b & ...
                        StringJoiner joiner = new StringJoiner(" & ");
                        for (String lbl : disabledLabels) {
                            joiner.add("l_e!=" + lbl);
                        }

                        writerFile.write(
                                "asm always (states_" + LTSKey + "=s" + stateFrom +
                                        " -> next(" + joiner.toString() + "));"
                        );
                        writeLine();
                    }
                }
            }




            // La decisi´on que toma el ambiente es una transici´on no contro-
            //lable o una transici´on controlable que haya propuesto el sistema
            writeLine();
            for(String contActions : l_c_actions){
                writerFile.write("asm always (next(l_e=" + contActions +") -> l_c=" + contActions + ");");
                writeLine();
            }



           // Si un aut´omata no contiene en su alfabeto la etiqueta que se
           // decide tomar, entonces no cambia de estado
            writeLine();
            for (Map.Entry<Integer, Map<Long, BinaryRelation<String, Long>>> transitionsLTS : transitionsByLts.entrySet()) {
                Integer LTSKey = transitionsLTS.getKey();
                Set<Long> statesLTS = statesIndexes.get(LTSKey);
                Set<String> labelsNotInLTS = new HashSet<>(l_e_actions);
                labelsNotInLTS.removeAll(labelsByLts.get(LTSKey));

                if (!labelsNotInLTS.isEmpty()) {
                    // Construyo la disyunción de acciones
                    StringJoiner joiner = new StringJoiner(" | ");
                    for (String label : labelsNotInLTS) {
                        joiner.add("l_e=" + label);
                    }

                    for (Long stateToCheck : statesLTS) {
                        writerFile.write(
                                "asm always (states_" + LTSKey + "=s" + stateToCheck +
                                        " & next(" + joiner.toString() + ")) -> next(states_" + LTSKey + "=s" + stateToCheck + ");"
                        );
                        writeLine();
                    }
                }
            }



            writeLine();
            for (Formula formulaG : formulasAss ){
                writeFluentsIn(formulaG, l_e_actions);
            }
            writeLine();
            for (Formula formulaG : formulasGar ){
                writeFluentsIn(formulaG, l_e_actions);
            }


            // Regla de garantÃ­as del sistema
            // Regla 1
            writeLine();
            for (Map.Entry<Integer, Map<Long, BinaryRelation<String, Long>>> transitionsLTS : transitionsByLts.entrySet()) {
                Integer LTSKey = transitionsLTS.getKey();
                Set<Long> statesLTS = new HashSet<>(statesIndexes.get(LTSKey));
                Set<String> controllableLabelsInLts = controllableLabelsByLts.get(LTSKey);

                for (Long stateToCheck : statesLTS) {
                    Set<String> disabled = new HashSet<>();

                    // calcular acciones controlables que no tienen transición en este estado
                    for (String controllableAction : controllableLabelsInLts) {
                        boolean hasTransition = false;
                        for (Pair<String, Long> transitionInState : transitionsLTS.getValue().get(stateToCheck)) {
                            if (!transitionInState.getSecond().toString().equals("-1")
                                    && controllableAction.equals(transitionInState.getFirst().replace(".", ""))) {
                                hasTransition = true;
                                break;
                            }
                        }
                        if (!hasTransition) {
                            disabled.add(controllableAction);
                        }
                    }

                    // escribir una sola regla con conjunción
                    if (!disabled.isEmpty()) {
                        StringJoiner joiner = new StringJoiner(" & ");
                        for (String lbl : disabled) {
                            joiner.add("l_c!=" + lbl);
                        }

                        writerFile.write(
                                "gar always (states_" + LTSKey + "=s" + stateToCheck +
                                        " -> (" + joiner.toString() + "));"
                        );
                        writeLine();
                    }
                }
            }


            // SÃ³lo puede proponer None cuando hay una no controlable en ese estado.
            Map<Integer, Set<Long>> statesWithOnlyControllableByLTS = new HashMap<>();
            for(Map.Entry<Integer, Map<Long, BinaryRelation<String, Long>>> transitionsLTS :
                    transitionsByLts.entrySet()){
                statesWithOnlyControllableByLTS.put(transitionsLTS.getKey(), new HashSet<>());
                for(Map.Entry<Long, BinaryRelation<String, Long>> entry : transitionsLTS.getValue().entrySet()){
                    Long stateNumber = entry.getKey();
                    BinaryRelation<String, Long> transitionsFromState = entry.getValue();
                    Iterator<Pair<String, Long>> transitionsFromStateIt = transitionsFromState.iterator();
                    Boolean stateHasUncontrollable = false;
                    Set<String> controllableActions = controllable;

                    while(transitionsFromStateIt.hasNext()){
                        if(!controllableActions.contains(transitionsFromStateIt.next().getFirst().replace(".", ""))){
                            stateHasUncontrollable = true;
                            break;
                        }
                    }
                    if(!stateHasUncontrollable){
                        statesWithOnlyControllableByLTS.get(transitionsLTS.getKey()).add(stateNumber);
//                        writerFile.write("gar always states_" + transitionsLTS.getKey() + "=s" + stateNumber + " -> l_c!=None;");
//                        writeLine();
                    }
                }
            }


            StringBuilder rule2Gar = new StringBuilder();
            boolean firstClause = true;

            rule2Gar.append("gar always (");

            for (Map.Entry<Integer, Set<Long>> mapStates : statesWithOnlyControllableByLTS.entrySet()) {
                Integer ltsKey = mapStates.getKey();
                Set<Long> statesWithOnlyCont = mapStates.getValue();

                if (!statesWithOnlyCont.isEmpty()) {
                    if (!firstClause) {
                        rule2Gar.append(" & ");
                    } else {
                        firstClause = false;
                    }

                    rule2Gar.append("(");
                    Iterator<Long> itStatesWithOnlyCont = statesWithOnlyCont.iterator();
                    while (itStatesWithOnlyCont.hasNext()) {
                        rule2Gar.append("(states_").append(ltsKey).append("=s").append(itStatesWithOnlyCont.next()).append(")");
                        if (itStatesWithOnlyCont.hasNext()) {
                            rule2Gar.append(" | ");
                        }
                    }
                    rule2Gar.append(")");
                }
            }

            rule2Gar.append(" -> (l_c!=None));");
            writerFile.write(rule2Gar.toString());
            writeLine();



                        // Regla LIVENESS
            writerFile.write("//// *************************\n" +
                    "//// Regla Liveness");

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

            replaceAll(myObj.getAbsolutePath(), ".", "");
            replaceAll(myObj.getAbsolutePath(), "-1", "e");
            replaceAll(myObj.getAbsolutePath(), "or ;", ";");
            System.currentTimeMillis();

        } catch (IOException e) {
            throw new RuntimeException(e);
        }

             */
    }


    private String formatTargetState(Long target) {
        return (target == -1) ? "e" : "s" + target;
    }

    private void writeInitialLcConstraint(boolean hasControllable, boolean hasUncontrollable) throws IOException {
        if (hasControllable && !hasUncontrollable) {
            writerFile.write("// Only controllable actions possible from initial state\n");
            writerFile.write("gar ini l_c != None; \n");
        } else if (!hasControllable && hasUncontrollable) {
            writerFile.write("// Only uncontrollable actions possible from initial state\n");
            writerFile.write("gar ini l_c = None; \n");
        }
    }

    /** * Verifica si una transición es posible en la composición global.
     * Una acción compartida solo puede ocurrir si todos los LTS que la tienen en su
     * alfabeto pueden ejecutarla desde su estado actual.
     **/
    private boolean isCompositionTransition(int currentLtsIdx,
                                            String transitionLabel,
                                            List<LTSMetadata> allLts) {

        String cleanLabel = getCleanStringAction(transitionLabel);

        for (int i = 0; i < allLts.size(); i++) {
            if (i == currentLtsIdx) continue; // No nos comparamos con nosotros mismos

            LTSMetadata otherLts = allLts.get(i);

            // Si la acción pertenece al alfabeto del otro LTS, debe estar disponible
            if (otherLts.actions.contains(cleanLabel)) {
                // Buscamos si existe alguna transición con esa etiqueta desde el estado actual
                // Nota: Aquí usamos el estado inicial como referencia, asumiendo
                // que el chequeo es para el paso inicial (ini).
                boolean hasTransition = otherLts.transitions.get(otherLts.initialState)
                        .contains(transitionLabel);

                if (!hasTransition) {
                    return false;
                }
            }
        }
        return true;
    }

    private String getCleanStringAction(Object cAction) {
        return cAction.toString().replace(".", "");
    }


    private void writeEnvVarFluent(Formula formG) throws IOException{
        if (formG instanceof FluentPropositionalVariable) {
            // 👇 chequeo si ya procesé este formG
            String fluentName = ((FluentPropositionalVariable) formG).getName();
            if (processedFluents.contains(fluentName)) {
                return; // no lo vuelvo a escribir
            }
            processedFluents.add(fluentName);

            writerFile.write("env boolean " + fluentName + ";");
            writerFile.write("asm ini !" + fluentName + ";");
            writeLine();

            // Initiating Actions
            Iterator<Symbol> initiatingActionsIt = ((FluentPropositionalVariable) formG).getFluent().getInitiatingActions().iterator();
            writerFile.write("asm always !" + fluentName + " & " );
            writerFile.write("next(l_e!=" + getCleanStringAction(initiatingActionsIt.next().toString()));

            while(initiatingActionsIt.hasNext()){
                writerFile.write(" & l_e!=" + getCleanStringAction(initiatingActionsIt.next().toString()));
            }

            writerFile.write(") -> next(!"+ fluentName +");");
            writeLine();

            // TErminating Actions
            Iterator<Symbol> terminatingActionsIt = ((FluentPropositionalVariable) formG).getFluent().getTerminatingActions().iterator();
            writerFile.write("asm always " + ((FluentPropositionalVariable) formG).getName() + " & " );
            writerFile.write("next(l_e!=" + getCleanStringAction(terminatingActionsIt.next().toString()));

            while(terminatingActionsIt.hasNext()){
                writerFile.write(" & l_e!=" + getCleanStringAction(terminatingActionsIt.next().toString()));
            }

            writerFile.write(") -> next("+ ((FluentPropositionalVariable) formG).getName() +");");
            writeLine();

        }else if(formG instanceof AndFormula){
            writeEnvVarFluent(((AndFormula) formG).getLeftFormula());
            writeEnvVarFluent(((AndFormula) formG).getRightFormula());
        }else if(formG instanceof OrFormula){
            writeEnvVarFluent(((OrFormula) formG).getLeftFormula());
            writeEnvVarFluent(((OrFormula) formG).getRightFormula());
        }else if(formG instanceof NotFormula){
            Formula form = ((NotFormula) formG).getFormula();
            // idem para evitar repetir
            writeEnvVarFluent(form);
        }

    }

    private void writeFluentsIn(Formula formG, Set<String> l_e_actions) throws IOException{
        if (formG instanceof FluentPropositionalVariable) {

            FluentPropositionalVariable var = (FluentPropositionalVariable) formG;
            String fluentName = var.getFluent().getName();

            // 1. Iniciadores
            List<String> initiators = var.getFluent().getInitiatingActions()
                    .stream()
                    .map(Object::toString)
                    .map(this::getCleanStringAction)
                    .collect(Collectors.toList());

            if (!initiators.isEmpty()) {
                String cond = initiators.stream()
                        .map(a -> "next(l_e=" + a + ")")
                        .collect(Collectors.joining(" | "));
                writerFile.write("asm always (" + cond + ") -> next(" + fluentName + ");");
                writeLine();
            }

            // 2. Terminadores
            List<String> terminators = var.getFluent().getTerminatingActions()
                    .stream()
                    .map(Object::toString)
                    .map(this::getCleanStringAction)
                    .collect(Collectors.toList());

            if (!terminators.isEmpty()) {
                String cond = terminators.stream()
                        .map(a -> "next(l_e=" + a + ")")
                        .collect(Collectors.joining(" | "));
                writerFile.write("asm always (" + cond + ") -> next(!" + fluentName + ");");
                writeLine();
            }

            // 3. Acciones neutras
            HashSet<String> actionsNofluent = new HashSet<>(l_e_actions);
            actionsNofluent.removeAll(initiators);
            actionsNofluent.removeAll(terminators);

            if (!actionsNofluent.isEmpty()) {
                String cond = actionsNofluent.stream()
                        .map(a -> "next(l_e=" + a + ")")
                        .collect(Collectors.joining(" | "));

                writerFile.write("asm always ((" + cond + ") & " + fluentName + ") -> next(" + fluentName + ");");
                writeLine();
                writerFile.write("asm always ((" + cond + ") & !" + fluentName + ") -> next(!" + fluentName + ");");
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
        }else{
            writerFile.write(formG.toString().toLowerCase());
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
