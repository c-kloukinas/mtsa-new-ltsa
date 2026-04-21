package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.BranchingEquivalence;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.GsonConfig;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.SyntEquivalence;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.TransitiveClosureUtils;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.lts.*;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.jgrapht.alg.util.Triple;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.awt.*;
import java.io.*;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.reflect.Type;
import java.util.*;
import java.util.List;

@RunWith(Parameterized.class)
public class TestBranchingEquivalence {

    private static final Log log = LogFactory.getLog(TestBranchingEquivalence.class);
    private File ltsFile;

    /** Number of repetitions per algorithm, same as Jansen et al. */
    private static final int N_RUNS = 10;

    public TestBranchingEquivalence(File ltsFile) {
        this.ltsFile = ltsFile;
    }

    private static final String[] RESOURCE_FOLDERS = {"BranchingEquivalence"};
    private static final String FSP_NAME = "DEFAULT";

    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        List<File> allFiles = new ArrayList<>();
        for (String folder : RESOURCE_FOLDERS) {
            allFiles.addAll(LTSTestsUtils.getFiles(folder));
        }
        return allFiles;
    }

    // -------------------------------------------------------------------------
    // Gson instance shared across both tests, with all custom type adapters
    // including the BitSet fix.
    // -------------------------------------------------------------------------
    private static final Gson GSON = buildGson();

    private static Gson buildGson() {
        // Para Fluent necesitamos un factory que use getDelegateAdapter,
        // evitando el loop infinito que ocurre con registerTypeHierarchyAdapter + ctx.deserialize.
        TypeAdapterFactory fluentFactory = new TypeAdapterFactory() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> typeToken) {
                if (!Fluent.class.isAssignableFrom(typeToken.getRawType())) return null;
                // Delegamos directamente al adapter concreto de FluentImpl
                TypeAdapter<FluentImpl> delegate = gson.getDelegateAdapter(this, TypeToken.get(FluentImpl.class));
                return (TypeAdapter<T>) delegate;
            }
        };

        return new GsonBuilder()
                .setPrettyPrinting()
                .registerTypeHierarchyAdapter(BitSet.class, (JsonSerializer<BitSet>)
                        (src, type, ctx) -> ctx.serialize(src.toLongArray()))
                .registerTypeHierarchyAdapter(BitSet.class, (JsonDeserializer<BitSet>)
                        (json, type, ctx) -> BitSet.valueOf(ctx.<long[]>deserialize(json, long[].class)))
                .registerTypeAdapterFactory(fluentFactory)
                .registerTypeHierarchyAdapter(Symbol.class, (JsonDeserializer<Symbol>) (json, type, ctx) -> {
                    if (json.isJsonObject()) {
                        JsonObject obj = json.getAsJsonObject();
                        int kind = obj.has("kind") ? obj.get("kind").getAsInt() : ltsa.lts.Symbol.UNKNOWN_TYPE;
                        String string = obj.has("strSymbol") ? obj.get("strSymbol").getAsString()
                                : obj.has("string") ? obj.get("string").getAsString()
                                : null;
                        return new SymbolAdapter(kind, string);
                    }
                    return new SymbolAdapter(ltsa.lts.Symbol.IDENTIFIER, json.getAsString());
                })
                .create();
    }

    // -------------------------------------------------------------------------
    // Type tokens
    // -------------------------------------------------------------------------
    private static final Type SET_STRING_TYPE =
            new TypeToken<Set<String>>() {}.getType();
    private static final Type MAP_STRING_STRING_TYPE =
            new TypeToken<Map<String, String>>() {}.getType();
    private static final Type SOURCE_WITH_LABEL_TYPE =
            new TypeToken<HashMap<Long, HashMap<String, Set<Long>>>>() {}.getType();
    private static final Type SOURCES_WITH_UNCONTROLLABLE_PATH_TYPE =
            new TypeToken<Map<Long, Set<Long>>>() {}.getType();
    private static final Type BITSET_ARRAY_TYPE =
            new TypeToken<BitSet[]>() {}.getType();
    private static final Type FLUENT_SET_TYPE =
            new TypeToken<Set<FluentImpl>>() {}.getType();
    private static final Type TOTAL_TRANSLATOR_TYPE =
            new TypeToken<Vector<HashMap<String, String>>>() {}.getType();
    private static final Type EXIST_UNCONTROLLABLE_LOCAL_PATH_TYPE =
            new TypeToken<Map<Long, Map<Long, Boolean>>>() {}.getType();
    private static final Type MAP_TYPE =
            new TypeToken<Map<String, Object>>() {}.getType();

    // =========================================================================
    // Helpers para medir memoria con JMX
    // =========================================================================

    private final MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();

    /**
     * Fuerza dos pasadas de GC para intentar limpiar el heap antes de medir.
     * Igual que la práctica estándar en papers académicos Java.
     */
    private void forceGC() {
        System.gc();
        System.gc();
        try { Thread.sleep(50); } catch (InterruptedException ignored) {}
    }

    private long getUsedHeapBytes() {
        return memoryBean.getHeapMemoryUsage().getUsed();
    }

    /**
     * Calcula la media de un array de doubles.
     */
    private double mean(double[] values) {
        double sum = 0;
        for (double v : values) sum += v;
        return sum / values.length;
    }

    /**
     * Calcula la desviación estándar estimada igual que Jansen:
     * std = sqrt( (sum(xi^2) - (sum(xi))^2 / N) / 8.5 )
     */
    private double stdDev(double[] values) {
        double sumSq = 0, sum = 0;
        for (double v : values) {
            sum += v;
            sumSq += v * v;
        }
        int n = values.length;
        return Math.sqrt((sumSq - (sum * sum) / n) / 8.5);
    }

    // =========================================================================
    // TEST – comparación simple sin checks, una sola corrida
    // =========================================================================

    @Test
    public void testCompareAlgorithms_SinChecks() throws Exception {

        StringBuilder report = new StringBuilder();
        report.append("************************************************************\n");
        report.append("INICIANDO TEST: ").append(ltsFile.getName()).append("\n");
        report.append("************************************************************\n\n");

        try {
            // -----------------------------------------------------------------
            // 1. Leer JSON
            // -----------------------------------------------------------------
            String baseName = ltsFile.getName().replace(".lts", "").replace(".fsp", "");
            File jsonFile = new File(ltsFile.getParentFile(), "configs_" + baseName + ".json");

            if (!jsonFile.exists()) {
                report.append("VEREDICTO: ERROR (No se encontró el JSON: ").append(jsonFile.getName()).append(")\n");
                return;
            }

            Map<String, Object> configDataRaw;
            try (FileReader reader = new FileReader(jsonFile)) {
                configDataRaw = GSON.fromJson(reader, MAP_TYPE);
            } catch (com.google.gson.JsonSyntaxException e) {
                report.append("VEREDICTO: ERROR (JSON Corrupto o mal formado)\n");
                return;
            }

            Set<String> localAlphabet = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("localAlphabet")), SET_STRING_TYPE);
            Set<String> translatedControllableLabels = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("translatedControllableLabels")), SET_STRING_TYPE);
            Set<String> subsysSet1 = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("subsysSet1")), SET_STRING_TYPE);
            Set<String> subsysSet2 = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("subsysSet2")), SET_STRING_TYPE);
            Pair<Set<String>, Set<String>> subsysSecond = Pair.create(subsysSet1, subsysSet2);
            Set<Fluent> goalFluents = (Set<Fluent>) (Set<?>) GSON.fromJson(
                    GSON.toJson(configDataRaw.get("goalFluents")), FLUENT_SET_TYPE);
            Map<String, String> translatorControllable = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("translatorControllable")), MAP_STRING_STRING_TYPE);

            // FIX: el JSON guarda translatorControllable DESPUÉS de que WSOE y BB lo mutaron
            // (agregan entradas "c_X" -> "X" para self-loops tau).
            // translatedControllableLabels se computó ANTES de las minimizaciones,
            // así que lo usamos para restaurar el estado original.
            if (translatorControllable != null && translatedControllableLabels != null) {
                translatorControllable.keySet().retainAll(translatedControllableLabels);
            }
            Vector<HashMap<String, String>> totalTranslator = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("totalTranslator")), TOTAL_TRANSLATOR_TYPE);
            Set<String> localUncontrollableAndFormulaLabels = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("localUncontrollableAndFormulaLabels")), SET_STRING_TYPE);

            // Parsear las etiquetas relevantes de la fórmula necesarias para calcular tau
            Set<String> relevantLabelsFromFormula = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("relevantLabelsFromFormula")), SET_STRING_TYPE);

            // -----------------------------------------------------------------
            // 2. Cargar una instancia del MTS solo para obtener metadata inicial
            //    (initialStates, tauLabels). Cada run carga su propia instancia.
            // -----------------------------------------------------------------
            LTSOutput output;
            MTS<Long, String> mtsProbe;

            try {
                output = new TestLTSOuput();
                mtsProbe = loadMTS(output);
            } catch (ltsa.lts.LTSException e) {
                report.append("VEREDICTO: ERROR (Sintaxis LTS inválida: ").append(e.getMessage()).append(")\n");
                return;
            }

            int initialStates = mtsProbe.getStates().size();
            System.out.printf("  -> Initial States: %d%n", initialStates);

            if (initialStates > 20 ) {
                report.append("VEREDICTO: NO SE CORRIO (Cant de estados insuficiente: ").append(initialStates).append(")\n");
                return;
            }

            // =================================================================
            // INICIO DEL BUCLE DE BENCHMARKING AÑADIDO
            // =================================================================

            // 3. Tau labels para BB = localAlphabet
            //    Coincide con synthesize(): BranchingEquivalence.getPartitions(mts, localAlphabet)
            Set<String> tauLabelsForBB = new HashSet<>(localAlphabet);

            // DEBUG: imprimir todos los conjuntos relevantes para diagnosticar tau
            Set<String> optionC = new HashSet<>(localAlphabet);
            if (translatedControllableLabels != null) optionC.removeAll(translatedControllableLabels);
            if (relevantLabelsFromFormula != null) optionC.removeAll(relevantLabelsFromFormula);

            System.out.println("=== LABEL SETS DEBUG ===");
            System.out.println("localAlphabet (" + localAlphabet.size() + "): " + localAlphabet);
            System.out.println("translatedControllableLabels (" +
                    (translatedControllableLabels != null ? translatedControllableLabels.size() : 0) + "): " + translatedControllableLabels);
            System.out.println("relevantLabelsFromFormula (" +
                    (relevantLabelsFromFormula != null ? relevantLabelsFromFormula.size() : 0) + "): " + relevantLabelsFromFormula);
            System.out.println("localUncontrollableAndFormulaLabels (" +
                    (localUncontrollableAndFormulaLabels != null ? localUncontrollableAndFormulaLabels.size() : 0) + "): " + localUncontrollableAndFormulaLabels);
            System.out.println("tauLabelsForBB [opción B: local - formula] (" + tauLabelsForBB.size() + "): " + tauLabelsForBB);
            System.out.println("optionC [local - controllable - formula] (" + optionC.size() + "): " + optionC);

            // Intersecciones útiles
            Set<String> localControllable = new HashSet<>(localAlphabet);
            if (translatedControllableLabels != null) localControllable.retainAll(translatedControllableLabels);
            Set<String> localUncontrollable = new HashSet<>(localAlphabet);
            localUncontrollable.removeAll(localControllable);
            System.out.println("local ∩ controllable (" + localControllable.size() + "): " + localControllable);
            System.out.println("local \\ controllable [local uncontrollable] (" + localUncontrollable.size() + "): " + localUncontrollable);
            System.out.println("========================");

            // initCounts se mide sobre la instancia probe (no mutada)
            Pair<Integer, Integer> initCounts = countTotalAndTauTransitions(mtsProbe, tauLabelsForBB);

            // Acumuladores de tiempo y memoria
            double totalTimeBB = 0, totalMemBB = 0;
            double totalTimeWSOE = 0, totalMemWSOE = 0;

            // Acumuladores de timing detallado de BB (partition + build)
            Map<String, Double> totalBBPartTimes = new HashMap<>();
            Map<String, Double> totalBBBuildTimes = new HashMap<>();

// Estructuras resultantes (inicializadas en -1 para detectar fallos)
            int bbStates = -1, bbTotalTrans = -1, bbTauTrans = -1;
            int wsoeStates = -1, wsoeTotalTrans = -1, wsoeTauTrans = -1;

// Flags de éxito
            boolean bbSuccess = true;
            boolean wsoeSuccess = true;

            for (int i = 0; i < N_RUNS; i++) {

                // --- EJECUCIÓN BB ---
                if (bbSuccess) {
                    try {
                        forceGC();
                        long startMemBB = getUsedHeapBytes();
                        long startTimeBB = System.nanoTime();

                        MTS<Long, String> mtsForBB = loadMTS(output);
                        Pair<Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>>, Map<String, Double>> partitionResult =
                                BranchingEquivalence.getPartitions(mtsForBB, tauLabelsForBB);
                        Pair<MTS<Long, String>, Map<String, Double>> minimizedBB =
                                BranchingEquivalence.buildMinimisedMTSFromPartition(
                                        mtsForBB, tauLabelsForBB, translatorControllable != null ? new HashMap<>(translatorControllable) : null, partitionResult.getFirst());

                        long endTimeBB = System.nanoTime();
                        long endMemBB = getUsedHeapBytes();

                        totalTimeBB += (endTimeBB - startTimeBB) / 1_000_000.0;
                        totalMemBB += Math.max(0, (endMemBB - startMemBB) / (1024.0 * 1024.0));

                        // Acumular timing detallado de partición y construcción
                        Map<String, Double> partTimes = partitionResult.getSecond();
                        Map<String, Double> buildTimes = minimizedBB.getSecond();
                        if (partTimes != null) {
                            for (Map.Entry<String, Double> e : partTimes.entrySet()) {
                                totalBBPartTimes.merge(e.getKey(), e.getValue(), Double::sum);
                            }
                        }
                        if (buildTimes != null) {
                            for (Map.Entry<String, Double> e : buildTimes.entrySet()) {
                                totalBBBuildTimes.merge(e.getKey(), e.getValue(), Double::sum);
                            }
                        }

                        if (i == 0) {
                            bbStates = minimizedBB.getFirst().getStates().size();
                            Pair<Integer, Integer> bbCounts = countTotalAndTauTransitions(minimizedBB.getFirst(), tauLabelsForBB);
                            bbTotalTrans = bbCounts.getFirst();
                            bbTauTrans = bbCounts.getSecond();
                        }
                    } catch (Exception | OutOfMemoryError e) {
                        report.append("\n  -> BB FALLÓ: ").append(e.toString());
                        bbSuccess = false; // Si falla una vez, no lo intentamos en las siguientes iteraciones
                        bbStates = -1; bbTotalTrans = -1; bbTauTrans = -1;
                        totalTimeBB = 0; totalMemBB = 0;
                    }
                }

                // --- EJECUCIÓN WSOE ---
                if (wsoeSuccess) {
                    try {
                        forceGC();
                        long startMemSOE = getUsedHeapBytes();
                        long startTimeSOE = System.nanoTime();

                        // Pre-computaciones de WSOE incluidas en el timer (son parte del algoritmo)
                        MTS<Long, String> mtsForWSOE = loadMTS(output);
                        HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel =
                                TransitiveClosureUtils.getPredecessors(mtsForWSOE);
                        BitSet[] existUncontrollableLocalPathMatrix =
                                TransitiveClosureUtils.searchPathsWithMatrix(mtsForWSOE, localUncontrollableAndFormulaLabels, output);
                        Map<Long, Set<Long>> sourcesWithUncontrollablePath =
                                buildSourcesWithUncontrollablePath(existUncontrollableLocalPathMatrix);
                        Map<Long, Map<Long, Boolean>> existUncontrollableLocalPath = null;

                        SyntEquivalence syntEquivalence = new SyntEquivalence(
                                totalTranslator, sourceWithLabel, existUncontrollableLocalPathMatrix,
                                sourcesWithUncontrollablePath, existUncontrollableLocalPath, output);

                        // CORREGIDO: goalFluents directo, sin new ArrayList<>()
                        List<Pair<Set<Long>, Set<Long>>> partitionsSOE = syntEquivalence.WSOE(
                                mtsForWSOE, subsysSecond, translatedControllableLabels, goalFluents, output);

                        MTS<Long, String> minimizedSOE = syntEquivalence.minimiseWithPartition(
                                partitionsSOE, mtsForWSOE, localAlphabet, translatedControllableLabels, translatorControllable != null ? new HashMap<>(translatorControllable) : null);

                        long endTimeSOE = System.nanoTime();
                        long endMemSOE = getUsedHeapBytes();

                        totalTimeWSOE += (endTimeSOE - startTimeSOE) / 1_000_000.0;
                        totalMemWSOE += Math.max(0, (endMemSOE - startMemSOE) / (1024.0 * 1024.0));

                        if (i == 0) {
                            wsoeStates = minimizedSOE.getStates().size();
                            Pair<Integer, Integer> wsoeCounts = countTotalAndTauTransitions(minimizedSOE, tauLabelsForBB);
                            wsoeTotalTrans = wsoeCounts.getFirst();
                            wsoeTauTrans = wsoeCounts.getSecond();
                        }
                    } catch (Exception | OutOfMemoryError e) {
                        report.append("\n  -> WSOE FALLÓ: ").append(e.toString());
                        wsoeSuccess = false;
                        wsoeStates = -1; wsoeTotalTrans = -1; wsoeTauTrans = -1;
                        totalTimeWSOE = 0; totalMemWSOE = 0;
                    }
                }
            }

// 4. Calcular promedios (manejando fallos)
            double avgTimeBB = bbSuccess ? totalTimeBB / N_RUNS : -1.0;
            double avgMemBB = bbSuccess ? totalMemBB / N_RUNS : -1.0;
            double avgTimeWSOE = wsoeSuccess ? totalTimeWSOE / N_RUNS : -1.0;
            double avgMemWSOE = wsoeSuccess ? totalMemWSOE / N_RUNS : -1.0;

            // Promedios de timing detallado de BB
            Map<String, Double> avgBBPartTimes = new HashMap<>();
            Map<String, Double> avgBBBuildTimes = new HashMap<>();
            if (bbSuccess) {
                for (Map.Entry<String, Double> e : totalBBPartTimes.entrySet()) {
                    avgBBPartTimes.put(e.getKey(), e.getValue() / N_RUNS);
                }
                for (Map.Entry<String, Double> e : totalBBBuildTimes.entrySet()) {
                    avgBBBuildTimes.put(e.getKey(), e.getValue() / N_RUNS);
                }
            }

            if (bbSuccess) {
                report.append(String.format("\n  -> BB minimizado. Estados: %d (%.4f ms, %.4f MB)", bbStates, avgTimeBB, avgMemBB));
            }
            if (wsoeSuccess) {
                report.append(String.format("\n  -> WSOE minimizado. Estados: %d (%.4f ms, %.4f MB)", wsoeStates, avgTimeWSOE, avgMemWSOE));
            }
            report.append("\n");

// 5. Escribir resultados inmediatamente en el CSV
            File csvFile = new File(CSV_OUTPUT_PATH);
            boolean writeHeader = !csvFile.exists();
            try (PrintWriter pw = new PrintWriter(new FileWriter(csvFile, true))) {
                if (writeHeader) {
                    pw.println("Model,InitialStates,InitialTransitions,InitialLocalTransitions,LocalAlphabetSize," +
                            "FinalStatesBB,FinalTransitionsBB,FinalLocalTransitionsBB,TimeBB_ms,MemBB_MB," +
                            "FinalStatesWSOE,FinalTransitionsWSOE,FinalLocalTransitionsWSOE,TimeWSOE_ms,MemWSOE_MB," +
                            "BB_SCC_ms,BB_Bvis_ms,BB_InitSplit_ms,BB_Phase1_ms,BB_Phase2_ms," +
                            "BB_PartTotal_ms,BB_MainLoopIters,BB_BuildStates_ms,BB_BuildTrans_ms,BB_BuildTotal_ms");
                }
                pw.printf(Locale.US,
                        "%s,%d,%d,%d,%d," +
                                "%d,%d,%d,%.4f,%.4f," +
                                "%d,%d,%d,%.4f,%.4f," +
                                "%.4f,%.4f,%.4f,%.4f,%.4f," +
                                "%.4f,%d,%.4f,%.4f,%.4f%n",
                        ltsFile.getName(),
                        initialStates,
                        initCounts.getFirst(),
                        initCounts.getSecond(),
                        localAlphabet.size(),
                        bbStates, bbTotalTrans, bbTauTrans,
                        avgTimeBB, avgMemBB,
                        wsoeStates, wsoeTotalTrans, wsoeTauTrans,
                        avgTimeWSOE, avgMemWSOE,
                        avgBBPartTimes.getOrDefault("[getPartitions] partitionIntoSCCWithTauLabels",      -1.0),
                        avgBBPartTimes.getOrDefault("[getPartitions] computeBvis",                        -1.0),
                        avgBBPartTimes.getOrDefault("[getPartitions] initial bunch + splitter setup",     -1.0),
                        avgBBPartTimes.getOrDefault("[getPartitions] Phase 1 (stabilize states) total",  -1.0),
                        avgBBPartTimes.getOrDefault("[getPartitions] Phase 2 (refine bunches) total",    -1.0),
                        avgBBPartTimes.getOrDefault("[getPartitions] total",                             -1.0),
                        (long) avgBBPartTimes.getOrDefault("[getPartitions] main loop iterations",       -1.0).doubleValue(),
                        avgBBBuildTimes.getOrDefault("[buildMinimisedMTSFromPartition] build states",      -1.0),
                        avgBBBuildTimes.getOrDefault("[buildMinimisedMTSFromPartition] build transitions", -1.0),
                        avgBBBuildTimes.getOrDefault("[buildMinimisedMTSFromPartition] total",             -1.0)
                );
            } catch (IOException e) {
                report.append("\nError escribiendo en CSV: ").append(e.getMessage());
            }


            // =================================================================
            // FIN DEL BUCLE DE BENCHMARKING
            // =================================================================

        } catch (AssertionError e) {
            report.append("\nVEREDICTO: FALLÓ (").append(e.getMessage()).append(")\n");
        } catch (Exception e) {
            report.append("\nVEREDICTO: ERROR (").append(e.getMessage()).append(")\n");
            e.printStackTrace();
        } finally {
            new File("test_results/").mkdirs();
            String reportPath = "test_results/" + ltsFile.getName().replace(".lts", "").replace(".fsp", "") + "_report.txt";
            try (PrintWriter writer = new PrintWriter(new FileWriter(reportPath))) {
                writer.print(report.toString());
            } catch (IOException e) {
                System.err.println("Error escribiendo reporte: " + e.getMessage());
            }
            System.out.println(report.toString());
        }
    }

    private Pair<Integer, Integer> countTotalAndTauTransitions(MTS<Long, String> mts, Set<String> tauLabels) {
        int total = 0, tauCount = 0;
        for (Long state : mts.getStates()) {
            for (Pair<String, Long> t : mts.getTransitions(state, MTS.TransitionType.REQUIRED)) {
                total++;
                if (tauLabels.contains(t.getFirst())) {
                    tauCount++;
                }
            }
        }
        return new Pair<>(total, tauCount);
    }

    private Map<Long, Set<Long>> buildSourcesWithUncontrollablePath(BitSet[] matrix) {
        Map<Long, Set<Long>> sources = new HashMap<>();
        int n = matrix.length;
        for (long dst = 0; dst < n; dst++) {
            sources.putIfAbsent(dst, new HashSet<>());
            for (long src = 0; src < n; src++) {
                if (matrix[(int) src].get((int) dst)) {
                    sources.get(dst).add(src);
                }
            }
        }
        return sources;
    }

    // =========================================================================
    // TEST – batch CSV comparison con medición de tiempo y memoria
    // =========================================================================
    private static final String CSV_OUTPUT_PATH = "minimization_results_" +
            new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date()) + ".csv";

    // =========================================================================
    // Helpers
    // =========================================================================

    /**
     * Carga el MTS desde un archivo .lts/.fsp.
     * Se extrae como método para poder llamarlo limpiamente en cada run.
     */
    private MTS<Long, String> loadMTS(LTSOutput output) throws Exception {
        FileInput lts = new FileInput(ltsFile);
        LTSCompiler compiled = new LTSCompiler(lts, output, ".");
        compiled.compile();
        CompositeState compositeState = compiled.continueCompilation("DEFAULT");
        return AutomataToMTSConverter.getInstance().convert(compositeState.machines.get(0));
    }

    private Pair<Integer, Integer> countTransitions(MTS<Long, String> mts, Set<String> local) {
        int total = 0, localCount = 0;
        for (Long state : mts.getStates()) {
            for (Pair<String, Long> t : mts.getTransitions(state, MTS.TransitionType.REQUIRED)) {
                total++;
                if (local.contains(t.getFirst())) localCount++;
            }
        }
        return new Pair<>(total, localCount);
    }


    @Test
    public void testCompareAlgorithms_LTS() throws Exception {

        StringBuilder report = new StringBuilder();
        report.append("************************************************************\n");
        report.append("INICIANDO TEST: ").append(ltsFile.getName()).append("\n");
        report.append("************************************************************\n\n");

        try {
            FileInput lts = new FileInput(ltsFile);
            LTSOutput output = new TestLTSOuput();
            LTSCompiler compiled = new LTSCompiler(lts, output, ".");
            compiled.compile();
            CompositeState compositeState = compiled.continueCompilation(FSP_NAME);
            MTS<Long, String> originalMTS = AutomataToMTSConverter.getInstance().convert(compositeState.machines.get(0));

            Set<String> allActions = new HashSet<>(originalMTS.getActions());
            Set<String> tauLabels = new HashSet<>();
            Set<String> uncontrollableActions = new HashSet<>();
            Set<String> controllableActions = new HashSet<>();

            final String TAU_PREFIX = "tau";

            log.info("Analizando acciones en [" + ltsFile.getName() + "] con la convención de prefijos:");

            Set<String> explicitControllables = Set.of(
                    "tau_descend.1.1", "approach.1", "approach.0",
                    "descend.0.0", "tau_descend.0.1", "descend.1.0"
            );

            for (String action : allActions) {
                boolean isTau = false, isLocal = false;

                if (action.startsWith(TAU_PREFIX)) {
                    isTau = true;
                    tauLabels.add(action);
                } else {
                    uncontrollableActions.add(action);
                }

                boolean isControllable = explicitControllables.contains(action);

                if (isControllable) {
                    controllableActions.add(action);
                }

                log.info("  -> '" + action + "' [BB_Tau=" + (isTau || (isLocal && !isControllable)) + ", SOE_Local=" + isLocal + ", SOE_Ctrl=" + isControllable + "]");
            }

            report.append("\nEjecutando Branching Equivalence (BB)...\n");
            long startTimeBB = System.nanoTime();
            Map<String, String> translatorControllable = new HashMap<>();
            Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>> branchingPartition
                    = BranchingEquivalence.getPartitions(originalMTS, tauLabels).getFirst(); // <-- UPDATED CALL
            // if minimization has a selfloop change, we have to use the new distinguisher, if null we use localControlerMTS
            MTS<Long, String> minimizedBB
                    = BranchingEquivalence.buildMinimisedMTSFromPartition(originalMTS, tauLabels, translatorControllable,  branchingPartition).getFirst();


            long endTimeBB = System.nanoTime();
            double durationBB_ms = (endTimeBB - startTimeBB) / 1_000_000.0;
            report.append(String.format("  -> BB minimizado. Estados: %d\n", minimizedBB.getStates().size()));

            report.append("\nEjecutando Synthesis Equivalence (SOE)...\n");

            HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel = buildSourceWithLabel(originalMTS);
            Map<Long, Set<Long>> sourcesWithUncontrollablePath = buildSourcesWithUncontrollablePath(originalMTS, tauLabels, controllableActions);            long maxStateID = originalMTS.getStates().stream().max(Long::compareTo).orElse(0L);
            int stateCount = (int) maxStateID + 2;
            BitSet[] bitSet = new BitSet[stateCount];
            for(int i=0; i<stateCount; i++) bitSet[i] = new BitSet();
            SyntEquivalence syntEquivalence = new SyntEquivalence(new Vector<>(), sourceWithLabel, bitSet, sourcesWithUncontrollablePath, null, null);
            Pair<Set<String>, Set<String>> labelsSOE = Pair.create(allActions, tauLabels);
            Set<Fluent> fluents = new HashSet<>();

            long startTimeSOE = System.nanoTime();
            List<Pair<Set<Long>, Set<Long>>> partitionsSOE = syntEquivalence.WSOE(originalMTS, labelsSOE, controllableActions, fluents, output);
            MTS<Long, String> minimizedSOE = syntEquivalence.minimiseWithPartition(partitionsSOE, originalMTS, tauLabels, controllableActions, translatorControllable);
            long endTimeSOE = System.nanoTime();
            double durationSOE_ms = (endTimeSOE - startTimeSOE) / 1_000_000.0;
            report.append(String.format("  -> SOE minimizado. Estados: %d\n", minimizedSOE.getStates().size()));


        } catch (AssertionError e) {
            report.append("\nVEREDICTO: FALLÓ (").append(e.getMessage()).append(")\n");
        } catch (Exception e) {
            report.append("\nVEREDICTO: ERROR (").append(e.getMessage()).append(")\n");
        } finally {
            String originalName = ltsFile.getName().replace(".lts", "");
            String outputPath = "test_results/";

            File outputDir = new File(outputPath);
            if (!outputDir.exists()) {
                outputDir.mkdirs();
            }

            String reportPath = outputPath + originalName + "_report.txt";
            try (java.io.PrintWriter writer = new java.io.PrintWriter(new java.io.FileWriter(reportPath))) {
                writer.print(report.toString());
            } catch (java.io.IOException e) {
                System.err.println("¡Falló la escritura del reporte! " + e.getMessage());
                System.out.println(report.toString());
            }

            System.out.println(report.toString());
        }
    }

    /**
     * Construye el mapa de [Estado -> [Etiqueta -> {Estados origen}]]
     * necesario para el algoritmo SOE.
     */
    private HashMap<Long, HashMap<String, Set<Long>>> buildSourceWithLabel(MTS<Long, String> mts) {
        HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel = new HashMap<>();

        // Inicializar el mapa para todos los estados
        for (Long state : mts.getStates()) {
            sourceWithLabel.put(state, new HashMap<>());
        }

        // Llenar el mapa iterando sobre todas las transiciones
        for (Long sourceState : mts.getStates()) {
            for (Pair<String, Long> transition : mts.getTransitions(sourceState, MTS.TransitionType.REQUIRED)) {
                String label = transition.getFirst();
                Long targetState = transition.getSecond();

                sourceWithLabel.get(targetState)
                        .computeIfAbsent(label, k -> new HashSet<>())
                        .add(sourceState);
            }
        }
        return sourceWithLabel;
    }

    /**
     * Construye el mapa de [Estado -> {Estados que lo alcanzan por un camino de
     * acciones locales NO controlables (u*)}]
     * necesario para el algoritmo SOE.
     */
    private Map<Long, Set<Long>> buildSourcesWithUncontrollablePath(MTS<Long, String> mts, Set<String> localLabels, Set<String> controllableActions) {
        Map<Long, Set<Long>> sourcesMap = new HashMap<>();
        Set<String> uncontrollableLocal = new HashSet<>(localLabels);
        uncontrollableLocal.removeAll(controllableActions);

        // Mapa de predecesores SÓLO con acciones 'uncontrollableLocal'
        Map<Long, Set<Long>> predecessors = new HashMap<>();
        for (Long sourceState : mts.getStates()) {
            for (Pair<String, Long> transition : mts.getTransitions(sourceState, MTS.TransitionType.REQUIRED)) {
                if (uncontrollableLocal.contains(transition.getFirst())) {
                    Long targetState = transition.getSecond();
                    predecessors.computeIfAbsent(targetState, k -> new HashSet<>()).add(sourceState);
                }
            }
        }

        // Para cada estado, hacer una búsqueda hacia atrás (BFS)
        for (Long state : mts.getStates()) {
            Set<Long> reachableSources = new HashSet<>();
            Queue<Long> queue = new LinkedList<>();

            queue.add(state);
            reachableSources.add(state);

            while (!queue.isEmpty()) {
                Long currentState = queue.poll();
                Set<Long> preds = predecessors.getOrDefault(currentState, Collections.emptySet());

                for (Long pred : preds) {
                    if (reachableSources.add(pred)) { // Si no lo habíamos visitado
                        queue.add(pred);
                    }
                }
            }
            sourcesMap.put(state, reachableSources);
        }
        return sourcesMap;
    }

    private static class SymbolAdapter implements MTSSynthesis.ar.dc.uba.model.language.Symbol {
        private final int kind;
        private final String string;

        public SymbolAdapter(int kind, String string) {
            this.kind = kind;
            this.string = string;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof SymbolAdapter)) return false;
            SymbolAdapter that = (SymbolAdapter) o;
            return kind == that.kind && Objects.equals(string, that.string);
        }

        @Override
        public int hashCode() {
            return Objects.hash(kind, string);
        }

        @Override
        public String toString() {
            return string != null ? string : String.valueOf(kind);
        }
    }
}
