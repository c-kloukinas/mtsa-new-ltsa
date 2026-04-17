package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis;

import java.io.*;
import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.condition.FluentPropositionalVariable;
import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSSynthesis.ar.dc.uba.util.FormulaToMarkedLTS;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MarkedLTS;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlantMonolithic;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Statistics;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.algorithms.SymbolicZielonka;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.*;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.utils.LTLSpecificationBuilder;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.utils.LTLToDPAConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import net.sf.javabdd.BDD;
import net.sf.javabdd.JFactory;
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

    public LTLSynthesis(CompositeState compositeState) {
        this.compositeState = compositeState;
        this.fluentDefinitions = new LinkedHashMap<>();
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

        // ---------- Fórmula LTL + fluent definitions ----------
        // TODO: reemplazar por extracción real desde compositeState/goal cuando esté listo.
        LTLSpecification spec = buildDebugSpec(compositeState.goal);   // DEBUG

        String ltlString = spec.getFormula();
        this.fluentDefinitions = spec.getFluentDefinitions();

        output.outln("Formula: " + ltlString);
        output.outln("Used fluents:  " + spec.getUsedFluents());
        output.outln("Unused fluents: " + spec.getUnusedFluents());

        // Solo traducí a MarkedLTS los fluents EFECTIVAMENTE USADOS — los no usados
        // son ruido en el plant.
        FormulaToMarkedLTS ftm = new FormulaToMarkedLTS();
        List<LTS<Long, String>> ltss = new ArrayList<>();
        Map<MarkedLTS<Long, String>, String> fluentNames = new IdentityHashMap<>();

        for (String name : spec.getUsedFluents()) {
            Fluent fluent = spec.getFluentDefinitions().get(name);
            LTS<Long, String> fluentLts = ftm.translate(encodeFluentAsFormula(fluent));
            ltss.add(fluentLts);
            fluentNames.put((MarkedLTS<Long, String>) fluentLts, name);
        }

        // ---------- 2) Agregar componentes de la planta ----------
        for (LTS<Long, String> plantComp : extractPlantComponents(compositeState)) {
            ltss.add(plantComp);
        }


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
            output.out("[STEP 1] Converting LTL to DPA using SPOT...\n");
            LTLToDPAConverter.DPAInfo dpaInfo = LTLToDPAConverter.ltlToDPAWithLogging(
                    "G(F1 -> F F2)",
                    true  // verbose mode
            );

            if (dpaInfo.error != null) {
                System.err.println("ERROR: " + dpaInfo.error);
                return;
            }

            output.outln("✓ DPA constructed successfully!");
            output.outln("  States: " + dpaInfo.numStates);
            output.outln("  Transitions: " + dpaInfo.numEdges);
            output.outln("  Acceptance condition: " + dpaInfo.acceptanceCondition);
            output.outln("  Deterministic: " + dpaInfo.isDeterministic);

            // ================================================================
            // PASO 2: Construir LTS con fluents
            // ================================================================
            output.out("\n[STEP 2] Building symbolic plant w/Fluents...\n");
            SymbolicPlantMonolithic plant = new SymbolicPlantMonolithic(
                    ltss, new HashSet<>(), new HashSet<>(), fluentNames);
            plant.composeParallelTransitions();
            output.outln("✓ LTS with Fluents built Plant specification");

            // ================================================================
            // PASO 3: Construir Composición paralela especial entre DPA y LTS con Fluent
            // ================================================================
            output.out("\n[STEP 3] Building paralell composition between DPA and LTS w/Fluents...\n");
            SymbolicPlantDPAProduct product = new SymbolicPlantDPAProduct(plant, dpaInfo);
            output.outln("✓ LTS with priorities built");

            // ================================================================
            // PASO 4: Llamar al solver de Parity Game
            // ================================================================
            output.out("[STEP 4] Solving Parity Game ...\n");
            Set<String> controllable = goal.getControllableActions();   // del goal
            Set<String> uncontrollable = plant.getAllActions().stream()
                    .filter(a -> !controllable.contains(a))
                    .collect(Collectors.toSet()); // allActions \ controllable
            SymbolicZielonka solver = new SymbolicZielonka(
                    plant, product, controllable, uncontrollable);

            // Resolver sobre los estados alcanzables (o factory.one() para todos)
            BDD reachable = product.getFactory().one(); // o factory.one()
            solver.solve(reachable);
            boolean realizable = solver.isWinning();
            BDD sysWins = solver.getWinningSys();
            if(realizable){
                output.outln("✓ The problem is realizable");
            }else{
                output.outln("x The problem is unrealizable");
            }
        } catch (Exception e) {
            output.outln("✗ Error during LTL synthesis: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Formula encodeFluentAsFormula(Fluent fluent) {
        return new FluentPropositionalVariable(fluent);
    }

    // ======================================================================
    //   Helpers privados
    // ======================================================================

    private LTLSpecification buildDebugSpec(ControllerGoal<String> goal) {

        LTLSpecificationBuilder specBuilder = new LTLSpecificationBuilder();
        for(Fluent fluent : goal.getFluents()) {
            specBuilder.fluent(fluent);
        }
        return specBuilder.formula("G(F1 -> F F2)").build();
    }

    /**
     * Envuelve un Fluent como Formula "el fluent vale ahora".
     * Dependiente de tu API — probablemente exista un FluentFormula o
     * PredicateFormula. Ajustar cuando confirmes la clase.
     */
    private Formula fluentAsFormula(Fluent fluent) {
        // return new FluentFormula(fluent);   // <-- forma típica
        throw new UnsupportedOperationException(
                "Completar: envolver Fluent en la Formula que entienda FormulaToMarkedLTS");
    }

    /** Stub — reemplazar por el extractor real de componentes de planta. */
    private List<LTS<Long, String>> extractPlantComponents(CompositeState cs) {
        List<LTS<Long,String>> plantComponents = new ArrayList<>();
        for(CompactState component : cs.getMachines()){
            LTS<Long, String> lts = new LTSAdapter<>(
                    AutomataToMTSConverter.getInstance().convert(component), MTS.TransitionType.REQUIRED);
            plantComponents.add(lts);
        }
        return plantComponents;
    }

    /** Corre el script Python y parsea el JSON a DPA. */
    private DPA runSpotAndParse(String ltlString, LTSOutput output) {
        // Invocás tu wrapper Python existente y el parser JSON→DPA ya adaptado
        // (el que construye BoolExpr estructurado en lugar de string).
        // Ejemplo:
        //   String json = SpotBridge.translate(ltlString);
        //   return DPAJsonParser.parse(json);
        throw new UnsupportedOperationException("Conectar con el wrapper SPOT + parser JSON");
    }

    /** Verifica que cada AP del DPA tenga un fluent correspondiente. */
    private void checkApFluentCoverage(DPA dpa, Set<String> fluentNames, LTSOutput output) {
        for (String ap : dpa.aps) {
            if (!fluentNames.contains(ap)) {
                output.outln("WARNING: AP '" + ap + "' del DPA no tiene fluent definido.");
            }
        }
        for (String fn : fluentNames) {
            if (!dpa.aps.contains(fn)) {
                output.outln("INFO: fluent '" + fn + "' definido pero no usado en la fórmula.");
            }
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

            // Construir DPA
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