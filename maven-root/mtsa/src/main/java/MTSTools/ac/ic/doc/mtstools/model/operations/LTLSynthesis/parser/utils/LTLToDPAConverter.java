package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.utils;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

/**
 * Utilidad mejorada para convertir LTL a DPA con mejor manejo de errores
 */
public class LTLToDPAConverter {

    /**
     * Estructura para retornar información del DPA
     */
    public static class DPAInfo {
        public String formula;
        public int numStates;
        public int numEdges;
        public String acceptanceCondition;
        public boolean isDeterministic;
        public Set<String> aps;
        public Map<Integer, DPAState> states;
        public List<DPATransition> transitions;
        public String error;  // Si hay error

        public DPAInfo() {
            this.states = new HashMap<>();
            this.transitions = new ArrayList<>();
            this.aps = new HashSet<>();
        }

        @Override
        public String toString() {
            if (error != null) {
                return "ERROR: " + error;
            }
            return String.format(
                    "DPA{formula='%s', states=%d, edges=%d, acceptance=%s}",
                    formula, numStates, numEdges, acceptanceCondition
            );
        }
    }

    public static class DPAState {
        public int id;
        public boolean isInitial;
        public int acceptance;  //color/prioridad del estado

        public DPAState(int id, boolean isInitial, int acceptance) {
            this.id = id;
            this.isInitial = isInitial;
            this.acceptance = acceptance;
        }
    }

    public static class DPATransition {
        public int source;
        public int target;
        public String condition;
        public String conditionRaw;
        public int acceptance;

        public DPATransition(int source, int target, String condition, String conditionRaw, int acceptance) {
            this.source = source;
            this.target = target;
            this.condition = condition;
            this.conditionRaw = conditionRaw;
            this.acceptance = acceptance;
        }

        @Override
        public String toString() {
            return String.format("%d -[%s]-> %d (acc=%d)", source, condition, target, acceptance);
        }
    }

    /**
     * Convierte una fórmula LTL a DPA usando SPOT
     * Versión mejorada con mejor manejo de errores
     */
    public static DPAInfo ltlToDPA(String ltlFormula) {
        DPAInfo dpaInfo = new DPAInfo();
        dpaInfo.formula = ltlFormula;

        try {
            System.err.println("[DEBUG] Starting LTL to DPA conversion");
            System.err.println("[DEBUG] Formula: " + ltlFormula);

            // 1. Usar el Class Loader desde el contexto estático
            ClassLoader classLoader = LTLToDPAConverter.class.getClassLoader();

        // 2. Obtener el input stream del recurso
            InputStream is = classLoader.getResourceAsStream("ltlUtils/spot_ltl_to_dpa.py");

            if (is == null) {
                throw new RuntimeException("No se encontró el script .py en resources");
            }

        // 3. Crear archivo temporal (la forma más segura en Maven/JAR)
            Path tempScript = Files.createTempFile("spot_ltl_to_dpa_temp", ".py");
            Files.copy(is, tempScript, StandardCopyOption.REPLACE_EXISTING);

            // 4. Configurar el ProcessBuilder

            ProcessBuilder pb = new ProcessBuilder(
                    "/home/hernan/anaconda3/bin/python3",
                    tempScript.toString(),
                    ltlFormula
            );

            // Redirigir stderr a stdout para capturar todo
            pb.redirectErrorStream(false);
            Process process = pb.start();

            // Leer stdout
            BufferedReader stdoutReader = new BufferedReader(
                    new InputStreamReader(process.getInputStream())
            );

            // Leer stderr
            BufferedReader stderrReader = new BufferedReader(
                    new InputStreamReader(process.getErrorStream())
            );

            // Capturar stderr para debugging
            StringBuilder stderrOutput = new StringBuilder();
            String stderrLine;
            Thread stderrThread = new Thread(() -> {
                try {
                    String line;
                    while ((line = stderrReader.readLine()) != null) {
                        System.err.println("[PYTHON] " + line);
                        stderrOutput.append(line).append("\n");
                    }
                } catch (IOException e) {
                    // Ignorar
                }
            });
            stderrThread.start();

            // Leer stdout
            StringBuilder jsonOutput = new StringBuilder();
            String line;
            while ((line = stdoutReader.readLine()) != null) {
                jsonOutput.append(line).append("\n");
            }

            // Esperar a que termine el proceso
            int exitCode = process.waitFor();
            stderrThread.join();

            System.err.println("[DEBUG] Process exit code: " + exitCode);
            System.err.println("[DEBUG] JSON output length: " + jsonOutput.length());

            // Verificar si hay salida
            String jsonStr = jsonOutput.toString().trim();
            if (jsonStr.isEmpty()) {
                dpaInfo.error = "Empty response from SPOT. Stderr: " + stderrOutput.toString();
                return dpaInfo;
            }

            // Parsear JSON
            JSONParser parser = new JSONParser();
            JSONObject json;
            try {
                json = (JSONObject) parser.parse(jsonStr);
            } catch (ParseException e) {
                dpaInfo.error = "Failed to parse JSON. Error: " + e.getMessage() +
                        ". Output: " + jsonStr.substring(0, Math.min(100, jsonStr.length()));
                return dpaInfo;
            }

            // Verificar si hay error en el JSON
            if (json.containsKey("error")) {
                dpaInfo.error = json.get("error").toString();
                return dpaInfo;
            }

            // Extraer información del DPA
            dpaInfo.numStates = ((Long) json.get("num_states")).intValue();
            dpaInfo.numEdges = ((Long) json.get("num_edges")).intValue();
            dpaInfo.acceptanceCondition = (String) json.get("acceptance");
            dpaInfo.isDeterministic = (Boolean) json.get("is_deterministic");

            System.err.println("[DEBUG] DPA: " + dpaInfo.numStates + " states, " +
                    dpaInfo.numEdges + " edges");

            // Parsear APs
            JSONArray apsArray = (JSONArray) json.get("aps");
            for (Object ap : apsArray) {
                dpaInfo.aps.add((String) ap);
            }

            // Parsear Estados
            JSONArray statesArray = (JSONArray) json.get("states");
            for (Object stateObj : statesArray) {
                JSONObject state = (JSONObject) stateObj;
                int id = ((Long) state.get("id")).intValue();
                boolean isInitial = (Boolean) state.get("is_initial");
                int acceptance = state.get("acceptance") != null
                        ? ((Long) state.get("acceptance")).intValue()
                        : -1;
                dpaInfo.states.put(id, new DPAState(id, isInitial, acceptance));
            }

            // Parsear Transiciones
            JSONArray transArray = (JSONArray) json.get("transitions");
            for (Object transObj : transArray) {
                JSONObject trans = (JSONObject) transObj;
                int source = ((Long) trans.get("source")).intValue();
                int target = ((Long) trans.get("target")).intValue();
                String condition = (String) trans.get("condition");
                String conditionRaw = (String) trans.get("condition_raw");
                int acceptance = ((Long) trans.get("acceptance")).intValue();

                dpaInfo.transitions.add(new DPATransition(
                        source, target, condition, conditionRaw, acceptance
                ));
            }

            System.err.println("[DEBUG] Successfully created DPA with " +
                    dpaInfo.transitions.size() + " transitions");

            return dpaInfo;

        } catch (IOException e) {
            dpaInfo.error = "IO Error: " + e.getMessage() + ". Make sure spot_ltl_to_dpa_debug.py exists.";
            System.err.println("[ERROR] " + dpaInfo.error);
            e.printStackTrace(System.err);
            return dpaInfo;
        } catch (InterruptedException e) {
            dpaInfo.error = "Process interrupted: " + e.getMessage();
            System.err.println("[ERROR] " + dpaInfo.error);
            return dpaInfo;
        } catch (Exception e) {
            dpaInfo.error = "Unexpected error: " + e.getMessage();
            System.err.println("[ERROR] " + dpaInfo.error);
            e.printStackTrace(System.err);
            return dpaInfo;
        }
    }

    /**
     * Versión con logging detallado
     */
    public static String repeat(String str, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(str);
        }
        return sb.toString();
    }
    public static DPAInfo ltlToDPAWithLogging(String ltlFormula, boolean verbose) {
        if (verbose) {
            System.err.println("\n" + repeat("=", 80));
            System.err.println("LTL TO DPA CONVERSION (VERBOSE MODE)");
            System.err.println("\n" + repeat("=", 80));
            System.err.println("Formula: " + ltlFormula);
        }

        DPAInfo result = ltlToDPA(ltlFormula);

        if (verbose) {
            System.err.println("\nResult: " + result);
            if (result.error != null) {
                System.err.println("ERROR: " + result.error);
            } else {
                System.err.println("States: " + result.numStates);
                System.err.println("Transitions: " + result.numEdges);
                System.err.println("APs: " + result.aps);
                System.err.println("Acceptance: " + result.acceptanceCondition);
            }
            System.err.println("\n" + repeat("=", 80));
        }

        return result;
    }
}