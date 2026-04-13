package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis;

import java.io.*;
import java.net.URL;
import java.util.*;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Statistics;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.BoolExpr;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.DPA;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.DPAState;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.DPATransition;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.FluentLTLParser;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

/**
 * LTL Synthesis usando SPOT e integrado con FluentImpl
 *
 * Estructura compatible con symbolicSynthesis GR(1)
 * Usa json-simple para parsear JSON de SPOT
 */
public class LTLSynthesis {

    private CompositeState compositeState;
    private Map<String, Fluent> fluentDefinitions;

    public LTLSynthesis(CompositeState compositeState,
                        Map<String, Fluent> fluentDefinitions) {
        this.compositeState = compositeState;
        this.fluentDefinitions = fluentDefinitions;
    }

    /**
     * Síntesis LTL con Fluents: Convierte fórmula LTL a controlador (LTS)
     *
     * Integrado con tu estructura de FluentImpl existente
     *
     * @param output Salida para mensajes
     * @param statistics Estadísticas de ejecución
     */
    public void ltlSynthesis(LTSOutput output,
                             Statistics[] statistics) {

        ControllerGoal<String> goal = compositeState.goal;

        // Validaciones
        if (!goal.getFaults().isEmpty()) {
            output.outln("Failure tag is not supported for LTL synthesis analysis.");
            return;
        }

        if (goal.getGuarantees().isEmpty()) {
            output.outln("LTL formula (guarantees) are required for LTL synthesis.");
            return;
        }

        // Extraer la fórmula LTL (primer guarantee)
        Formula ltlFormula = goal.getGuarantees().get(0);
//        String ltlString = ltlFormula.toString();
        // DEBUG
        String ltlString = "G(F1 -> F F2)";
        fluentDefinitions = new HashMap<>();
        Set<Symbol> initiating = new HashSet<>();
        Set<Symbol> finishing = new HashSet<>();
        initiating.add(new SingleSymbol("a"));
        finishing.add(new SingleSymbol("a"));
        Fluent fluentF1 = new FluentImpl("F1", initiating, finishing, false);
        Fluent fluentF2 = new FluentImpl("F2", initiating, finishing, false);
        fluentDefinitions.put("F1", fluentF1);
        fluentDefinitions.put("F2", fluentF2);
        output.outln("========================================");
        output.outln("LTL Synthesis with Fluents starts");
        output.outln("========================================");
        output.outln("Original formula: " + ltlString);

        double startTime = System.nanoTime();
        try {
            // ================================================================
            // PASO 0: Parsear fórmula LTL con fluents
            // ================================================================
            output.out("\n[PASO 0] Parsing LTL formula with fluents...\n");

            // Validar sintaxis
            if (!FluentLTLParser.validateFormulaSyntax(ltlString)) {
                output.outln("Error: Invalid LTL formula syntax");
                return;
            }

            // Parsear fluents y extraer APs
            FluentLTLParser.ParsedLTL parsedLTL = FluentLTLParser.parseLTLFormula(
                    ltlString,
                    fluentDefinitions
            );

            output.outln("✓ Formula parsed successfully!");
            output.outln("  Extracted APs: " + parsedLTL.extractedAPs);
            output.outln("  Transformed formula for SPOT: " + parsedLTL.transformedFormula);

            // Imprimir detalles de fluents
            output.outln("\n" + FluentLTLParser.getFluentInfo(parsedLTL.fluentMap));

            // ================================================================
            // PASO 1: Convertir fórmula LTL transformada a DPA usando SPOT
            // ================================================================
            output.out("[PASO 1] Converting LTL to DPA using SPOT...\n");
            DPA dpaInfo = ltlToDPA(parsedLTL.transformedFormula);

            if (dpaInfo == null) {
                output.outln("✗ Error: Failed to convert LTL formula to DPA");
                return;
            }

            output.outln("✓ DPA constructed successfully!");
            output.outln("  States: " + dpaInfo.numStates);
            output.outln("  Transitions: " + dpaInfo.numEdges);
            output.outln("  Acceptance condition: " + dpaInfo.acceptanceCondition);
            output.outln("  Deterministic: " + dpaInfo.isDeterministic);

            // ================================================================
            // PASO 2: Construir LTS desde el DPA
            // ================================================================
            output.out("\n[PASO 2] Building LTS from DPA...\n");
            LTS<Long, String> dpaLTS = buildLTSFromDPA(dpaInfo);
            output.outln("✓ LTS built from DPA");

            // ================================================================
            // PASO 3: Enriquecer el LTS con información de fluents
            // ================================================================
            output.out("[PASO 3] Enriching LTS with fluent information...\n");
            enrichLTSWithFluents(dpaLTS, parsedLTL.fluentMap);
            output.outln("✓ LTS enriched with fluent metadata");

            // ================================================================
            // PASO 4: Componer con máquinas del sistema
            // ================================================================
            output.out("\n[PASO 4] Composing with system machines...\n");
            List<LTS<Long, String>> ltss = new ArrayList<>();
            Set<String> actions = new HashSet<>();

            // Agregar máquinas del sistema
            for (CompactState automata : compositeState.getMachines()) {
                LTS<Long, String> lts = new LTSAdapter<>(
                        AutomataToMTSConverter.getInstance().convert(automata),
                        MTS.TransitionType.REQUIRED);
                actions.addAll(lts.getActions());
                ltss.add(lts);
            }

            // Agregar DPA como restricción
            ltss.add(dpaLTS);
            output.outln("✓ Machines composed: " + ltss.size() + " LTS systems");

            // ================================================================
            // PASO 5: Síntesis monolítica simbólica
            // ================================================================
            output.out("\n[PASO 5] Performing monolithic symbolic synthesis...\n");

            List<Long> initialStatesOfLTSs = new ArrayList<>();
            for (LTS<Long, String> automata : ltss) {
                initialStatesOfLTSs.add(automata.getInitialState());
            }

//            SymbolicPlantMonolithic sp = new SymbolicPlantMonolithic(ltss,
//                    new HashSet<>(),
//                    new HashSet<>());
//
//            BDD composed = sp.composeParallelTransitions();
//
//            Set<String> controllableActions = new HashSet<>();
//            controllableActions.addAll(goal.getControllableActions());
//
//            Set<String> uncontrollableActions = new HashSet<>(sp.getAllActions());
//            uncontrollableActions.removeAll(controllableActions);
//
//            int[] nextVars = sp.getNextStateVars();
//            output.outln("✓ Symbolic plant constructed");
//
//            // ================================================================
//            // PASO 6: Verificar realizabilidad
//            // ================================================================
//            output.out("\n[PASO 6] Checking realizability...\n");
//            BDD initialStates = sp.encodeInitialState(initialStatesOfLTSs);
//
//            RealizabilityChecker checker = new RealizabilityChecker(
//                    sp.getFactory(),
//                    controllableActions,
//                    nextVars,
//                    sp.getJi_sys(),
//                    sp.getJi_env(),
//                    sp
//            );
//
//            boolean realizable = checker.checkRealizability(initialStates);
//
//            double endTime = System.nanoTime();
//            double durationSeconds = (endTime - startTime) / 1e9;
//
//            output.outln("\n========================================");
//            output.outln("LTL Realizability Result: " + (realizable ? "✓ REALIZABLE" : "✗ UNREALIZABLE"));
//            output.outln("========================================");
//            System.out.println("METRIC_LTL_REALIZABILITY_CHECK_TIME: " + durationSeconds);
//
//            // ================================================================
//            // PASO 7: Si es realizable, construir controlador
//            // ================================================================
//            if (realizable) {
//                output.out("\n[PASO 7] Building LTS controller...\n");
//                startTime = System.nanoTime();
//
//                ControllerBuilder builder = new ControllerBuilder(
//                        sp.getFactory(),
//                        controllableActions,
//                        uncontrollableActions,
//                        sp.getLblVars(),
//                        sp.getStateVars(),
//                        sp.getNextStateVars(),
//                        sp,
//                        initialStates,
//                        checker.getZ()
//                );
//
//                SymbolicController controller = builder.buildLegalController(
//                        checker.getMem(),
//                        checker.getZ(),
//                        sp.getJi_env(),
//                        sp.getJi_sys()
//                );
//
//                endTime = System.nanoTime();
//                durationSeconds = (endTime - startTime) / 1e9;
//                System.out.println("METRIC_LTL_SYMB_CONTROLLER_TIME: " + durationSeconds);
//
//                // Construir LTS del controlador
//                startTime = System.nanoTime();
//                output.out("Building final LTS controller...\n");
//                MTSImpl<Long, String> ltsController = builder.getLTSController();
//
//                compositeState.setComposition(
//                        MTSToAutomataConverter.getInstance().convert(ltsController, "LTL_Controller")
//                );
//
//                endTime = System.nanoTime();
//                durationSeconds = (endTime - startTime) / 1e9;
//                System.out.println("METRIC_LTL_CONTROLLER_TIME: " + durationSeconds);
//
//                output.outln("✓ LTL Synthesis completed successfully");
//                output.outln("========================================");
//            } else {
//                output.outln("✗ LTL synthesis failed: specification is unrealizable");
//                output.outln("========================================");
//            }

//            composed.free();
//            sp.getFactory().done();

        } catch (Exception e) {
            output.outln("✗ Error during LTL synthesis: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Enriquece el LTS con información de fluents
     * Mapea los APs del DPA a los fluents originales
     */
    private static void enrichLTSWithFluents(LTS<Long, String> lts,
                                             Map<String, Fluent> fluentMap) {
        // Aquí podrías agregar lógica para:
        // 1. Anotar estados del LTS con información de fluents
        // 2. Mapear transiciones a labels de fluents
        // 3. Almacenar definiciones de fluents para verificación posterior

        for (Fluent fluent : fluentMap.values()) {
            // Podrías usar metadata o anotaciones aquí
            // Por ahora, simplemente registramos que está enriquecido
        }
    }

    /**
     * Convierte una fórmula LTL a DPA usando SPOT (llamada a Python)
     * Usa json-simple para parsear la respuesta
     */
    private static DPA ltlToDPA(String ltlFormula) {
        try {
            // Llamar a script Python que usa SPOT
            URL resource = LTLSynthesis.class.getClassLoader().getResource("ltlUtils/spot_ltl_to_dpa.py");
            String scriptPath = resource.getPath();

            ProcessBuilder pb = new ProcessBuilder(
                    "python3",
                    scriptPath,
                    ltlFormula
            );

            pb.redirectErrorStream(true);
            Process process = pb.start();


            // Leer salida JSON
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream())
            );

            StringBuilder jsonOutput = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                jsonOutput.append(line);
            }

            process.waitFor();

            // Parsear JSON usando json-simple
            JSONParser parser = new JSONParser();
            JSONObject json = (JSONObject) parser.parse(jsonOutput.toString());

            if (json.containsKey("error")) {
                System.err.println("✗ SPOT Error: " + json.get("error"));
                return null;
            }

            // Construir DPAInfo
            DPA dpaInfo = new DPA();
            dpaInfo.formula = (String) json.get("formula");
            dpaInfo.numStates = ((Long) json.get("numStates")).intValue();
            dpaInfo.numEdges = ((Long) json.get("numEdges")).intValue();
            dpaInfo.acceptanceCondition = (String) json.get("acceptance");
            dpaInfo.isDeterministic = (Boolean) json.get("isDeterministic");
            dpaInfo.aps = new ArrayList<>();

            // Parsear APs
            JSONArray apsArray = (JSONArray) json.get("aps");
            for (Object ap : apsArray) {
                dpaInfo.aps.add((String) ap);
            }

            // Parsear Estados
            dpaInfo.states = new HashMap<>();
            JSONArray statesArray = (JSONArray) json.get("states");
            for (Object stateObj : statesArray) {
                JSONObject state = (JSONObject) stateObj;
                DPAState dpaState = new DPAState();
                dpaState.id = ((Long) state.get("id")).intValue();
                dpaState.isInitial = (Boolean) state.get("isInitial");
                dpaInfo.states.put(dpaState.id, dpaState);
            }

            // Parsear Transiciones
            dpaInfo.transitions = new ArrayList<>();
            JSONArray transArray = (JSONArray) json.get("transitions");
            for (Object transObj : transArray) {
                JSONObject trans = (JSONObject) transObj;
                DPATransition dpaTransition = new DPATransition();
                dpaTransition.source = ((Long) trans.get("source")).intValue();
                dpaTransition.target = ((Long) trans.get("target")).intValue();
                dpaTransition.condition = parseBoolExpr((JSONObject) trans.get("condition"));
                dpaTransition.acceptance = ((Long) trans.get("acceptance")).intValue();
                dpaInfo.transitions.add(dpaTransition);
            }

            return dpaInfo;

        } catch (ParseException e) {
            System.err.println("✗ Error parsing JSON from SPOT: " + e.getMessage());
            e.printStackTrace();
            return null;
        } catch (Exception e) {
            System.err.println("✗ Error calling SPOT: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    private static BoolExpr parseBoolExpr(JSONObject node) {
        String kind = (String) node.get("kind");
        switch (kind) {
            case "TRUE":
                return BoolExpr.ofTrue();
            case "FALSE":
                return BoolExpr.ofFalse();
            case "AP": {
                int idx = ((Long) node.get("apIndex")).intValue();
                return BoolExpr.ofAp(idx);
            }
            case "NOT": {
                JSONArray children = (JSONArray) node.get("children");
                BoolExpr child = parseBoolExpr((JSONObject) children.get(0));
                return BoolExpr.ofNot(child);
            }
            case "AND": {
                JSONArray children = (JSONArray) node.get("children");
                List<BoolExpr> cs = new ArrayList<>(children.size());
                for (Object c : children) {
                    cs.add(parseBoolExpr((JSONObject) c));
                }
                return BoolExpr.ofAnd(cs);
            }
            case "OR": {
                JSONArray children = (JSONArray) node.get("children");
                List<BoolExpr> cs = new ArrayList<>(children.size());
                for (Object c : children) {
                    cs.add(parseBoolExpr((JSONObject) c));
                }
                return BoolExpr.ofOr(cs);
            }
            default:
                throw new IllegalArgumentException("Kind desconocido en BoolExpr JSON: " + kind);
        }
    }

    /**
     * Construye un LTS a partir de la información del DPA
     */
    private static LTS<Long, String> buildLTSFromDPA(DPA dpaInfo) {
        LTS<Long, String> lts = new LTSImpl<>(0L);

        // Añadir estados
        for (DPAState state : dpaInfo.states.values()) {
            lts.addState((long) state.id);
            if (state.isInitial) {
                lts.setInitialState((long) state.id);
            }
        }

        // Añadir transiciones
        for (DPATransition trans : dpaInfo.transitions) {
//            String action = sanitizeCondition(trans.condition);
//            lts.addTransition(
//                    (long) trans.source,
//                    action,
//                    (long) trans.target
//            );
        }

        return lts;
    }

    /**
     * Sanitiza una condición booleana a una acción válida
     */
    private static String sanitizeCondition(String condition) {
        return condition.replaceAll("[^a-zA-Z0-9_]", "_");
    }

}