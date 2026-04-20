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
            Vector<HashMap<String, String>> totalTranslator = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("totalTranslator")), TOTAL_TRANSLATOR_TYPE);
            Set<String> localUncontrollableAndFormulaLabels = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("localUncontrollableAndFormulaLabels")), SET_STRING_TYPE);

            // -----------------------------------------------------------------
            // 2. Cargar dos instancias separadas del MTS
            //    BB puede mutar el MTS; WSOE necesita uno limpio
            // -----------------------------------------------------------------
            LTSOutput output = new TestLTSOuput();
            MTS<Long, String> mtsForBB   = loadMTS(output);
            MTS<Long, String> mtsForWSOE = loadMTS(output);

            int initialStates = mtsForBB.getStates().size();
            System.out.printf("  -> Initial States: %d%n", initialStates);

            // Estructuras auxiliares computadas sobre el MTS de WSOE
            HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel =
                    TransitiveClosureUtils.getPredecessors(mtsForWSOE);
            BitSet[] existUncontrollableLocalPathMatrix =
                    TransitiveClosureUtils.searchPathsWithMatrix(mtsForWSOE, localUncontrollableAndFormulaLabels, output);
            Map<Long, Set<Long>> sourcesWithUncontrollablePath =
                    buildSourcesWithUncontrollablePath(existUncontrollableLocalPathMatrix);
            Map<Long, Map<Long, Boolean>> existUncontrollableLocalPath = null;

            // -----------------------------------------------------------------
            // 3. Branching Bisimulation (BB)
            // -----------------------------------------------------------------
            report.append("\nEjecutando Branching Equivalence (BB)...\n");
            long startTimeBB = System.nanoTime();

            Pair<Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>>, Map<String, Double>> partitionResult =
                    BranchingEquivalence.getPartitions(mtsForBB, localAlphabet);
            Pair<MTS<Long, String>, Map<String, Double>> buildResult =
                    BranchingEquivalence.buildMinimisedMTSFromPartition(
                            mtsForBB, localAlphabet, translatorControllable, partitionResult.getFirst());
            MTS<Long, String> minimizedBB = buildResult.getFirst();

            long endTimeBB = System.nanoTime();
            report.append(String.format("  -> BB minimizado. Estados: %d (%.4f ms)\n",
                    minimizedBB.getStates().size(), (endTimeBB - startTimeBB) / 1_000_000.0));

            // -----------------------------------------------------------------
            // 4. WSOE — sobre su propia copia limpia del MTS
            // -----------------------------------------------------------------
            report.append("\nEjecutando Synthesis Equivalence (SOE)...\n");
            long startTimeSOE = System.nanoTime();

            SyntEquivalence syntEquivalence = new SyntEquivalence(
                    totalTranslator, sourceWithLabel, existUncontrollableLocalPathMatrix,
                    sourcesWithUncontrollablePath, existUncontrollableLocalPath, output);
            List<Pair<Set<Long>, Set<Long>>> partitionsSOE = syntEquivalence.WSOE(
                    mtsForWSOE, subsysSecond, translatedControllableLabels, goalFluents, output);
            MTS<Long, String> minimizedSOE = syntEquivalence.minimiseWithPartition(
                    partitionsSOE, mtsForWSOE, localAlphabet, translatedControllableLabels, translatorControllable);

            long endTimeSOE = System.nanoTime();
            report.append(String.format("  -> SOE minimizado. Estados: %d (%.4f ms)\n",
                    minimizedSOE.getStates().size(), (endTimeSOE - startTimeSOE) / 1_000_000.0));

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
    private static final String CSV_OUTPUT_PATH = "minimization_results.csv";

    @Test
    public void testCompareAlgorithmsBatchToCSV() {
        try (PrintWriter csvWriter = new PrintWriter(new FileWriter(CSV_OUTPUT_PATH, true))) {

            // Cabecera CSV: métricas estructurales + tiempo medio + memoria media + desvío
            csvWriter.println(
                    "Model," +
                            "InitialStates,InitialTransitions,InitialLocalTransitions,LocalAlphabetSize," +
                            // BB
                            "FinalStatesBB,FinalTransitionsBB,FinalLocalTransitionsBB," +
                            "TimeBB_mean_ms,TimeBB_std_ms," +
                            "MemBB_mean_MB,MemBB_std_MB," +
                            // WSOE
                            "FinalStatesWSOE,FinalTransitionsWSOE,FinalLocalTransitionsWSOE," +
                            "TimeWSOE_mean_ms,TimeWSOE_std_ms," +
                            "MemWSOE_mean_MB,MemWSOE_std_MB," +
                            // Tiempos internos BB (igual que antes)
                            "BB_SCC_ms,BB_Bvis_ms,BB_InitSplit_ms,BB_Phase1_ms,BB_Phase2_ms," +
                            "BB_PartTotal_ms,BB_MainLoopIters,BB_BuildStates_ms,BB_BuildTrans_ms,BB_BuildTotal_ms," +
                            "BB_Error,WSOE_Error"
            );

            {
                String filename = ltsFile.getName();
                String baseName = filename.substring(0, filename.lastIndexOf('.'));
                File jsonFile = new File(ltsFile.getParentFile(), "configs_" + baseName + ".json");

                if (!jsonFile.exists()) {
                    System.out.print("Skipping " + filename + " (Missing configuration JSON: " + jsonFile.getName() + ")\n");
                    return;
                }

                // Filtro por cantidad de estados (fix del bug de índices)
                try {
                    String[] parts = filename.split("_");
                    if (parts.length >= 2 && parts[0].equals("states")) {
                        int expectedStates = Integer.parseInt(parts[1]);
                        if (expectedStates <= 10) {
                            System.out.print("Skipping " + filename + " (States: " + expectedStates + " <= 1000)\n");
                            return;
                        }
                    }
                } catch (NumberFormatException e) {
                    System.out.print("Skipping " + filename + " (Does not match expected naming convention)\n");
                    return;
                }

                System.out.print("************************************************************\n");
                System.out.print("PROCESSING MODEL: " + filename + "\n");

                try {
                    // ---------------------------------------------------------
                    // 1. Cargar configuración desde JSON
                    // ---------------------------------------------------------
                    Map<String, Object> configDataRaw;
                    try (FileReader reader = new FileReader(jsonFile)) {
                        configDataRaw = GSON.fromJson(reader, MAP_TYPE);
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

                    HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel = GSON.fromJson(
                            GSON.toJson(configDataRaw.get("sourceWithLabel")), SOURCE_WITH_LABEL_TYPE);

                    BitSet[] existUncontrollableLocalPathMatrix = GSON.fromJson(
                            GSON.toJson(configDataRaw.get("existUncontrollableLocalPathMatrix")), BITSET_ARRAY_TYPE);

                    Map<Long, Set<Long>> sourcesWithUncontrollablePath = GSON.fromJson(
                            GSON.toJson(configDataRaw.get("sourcesWithUncontrollablePath")), SOURCES_WITH_UNCONTROLLABLE_PATH_TYPE);
                    Vector<HashMap<String, String>> totalTranslator = GSON.fromJson(
                            GSON.toJson(configDataRaw.get("totalTranslator")), TOTAL_TRANSLATOR_TYPE);

                    Map<Long, Map<Long, Boolean>> existUncontrollableLocalPath = null;
                    if (configDataRaw.get("existUncontrollableLocalPath") != null) {
                        existUncontrollableLocalPath = GSON.fromJson(
                                GSON.toJson(configDataRaw.get("existUncontrollableLocalPath")),
                                EXIST_UNCONTROLLABLE_LOCAL_PATH_TYPE);
                    }

                    // ---------------------------------------------------------
                    // 2. Cargar el modelo LTS
                    // ---------------------------------------------------------
                    LTSOutput output = new TestLTSOuput();
                    MTS<Long, String> originalMTS = loadMTS(output);

                    int initialStates = originalMTS.getStates().size();
                    Pair<Integer, Integer> transitionsSize = countTransitions(originalMTS, localAlphabet);
                    int localAlphabetSize = localAlphabet.size();
                    System.out.printf("  -> Initial States: %d | Transitions: %d | Local Alphabet: %d | Local Transitions: %d%n",
                            initialStates, transitionsSize.getFirst(), localAlphabetSize, transitionsSize.getSecond());

                    // ---------------------------------------------------------
                    // 3. Branching Bisimulation (BB) — N_RUNS repeticiones
                    // ---------------------------------------------------------
                    double[] timesBB = new double[N_RUNS];
                    double[] memsBB  = new double[N_RUNS];
                    MTS<Long, String> minimizedBB = null;
                    Map<String, Double> partTimes  = null;
                    Map<String, Double> buildTimes = null;
                    String bbError = null;

                    try {
                        for (int run = 0; run < N_RUNS; run++) {
                            MTS<Long, String> freshMTS = loadMTS(output);

                            forceGC();
                            long memBefore = getUsedHeapBytes();
                            long startNano = System.nanoTime();

                            Pair<Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>>, Map<String, Double>> partitionResult =
                                    BranchingEquivalence.getPartitions(freshMTS, localAlphabet);
                            Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>> branchingPartition =
                                    partitionResult.getFirst();

                            Pair<MTS<Long, String>, Map<String, Double>> buildResult =
                                    BranchingEquivalence.buildMinimisedMTSFromPartition(
                                            freshMTS, localAlphabet, translatorControllable, branchingPartition);

                            long endNano = System.nanoTime();
                            forceGC();
                            long memAfter = getUsedHeapBytes();

                            timesBB[run] = (endNano - startNano) / 1_000_000.0;
                            memsBB[run]  = Math.max(0, (memAfter - memBefore)) / (1024.0 * 1024.0);

                            if (run == N_RUNS - 1) {
                                minimizedBB = buildResult.getFirst();
                                partTimes   = partitionResult.getSecond();
                                buildTimes  = buildResult.getSecond();
                            }
                        }
                    } catch (Exception e) {
                        bbError = e.getClass().getSimpleName() + ": " + e.getMessage();
                        System.out.print("  -> ERROR in BB: " + bbError + "\n");
                        e.printStackTrace();
                    }

                    String bbStates = "-", bbTrans = "-", bbLocalTrans = "-";
                    String bbTimeMean = "-", bbTimeStd = "-", bbMemMean = "-", bbMemStd = "-";
                    String bbSccStr = "-", bbBvisStr = "-", bbInitStr = "-", bbP1Str = "-", bbP2Str = "-";
                    String bbPartTotalStr = "-", bbItersStr = "-", bbBStatesStr = "-", bbBTransStr = "-", bbBTotalStr = "-";

                    if (bbError == null) {
                        double meanTimeBB = mean(timesBB);
                        double stdTimeBB  = stdDev(timesBB);
                        double meanMemBB  = mean(memsBB);
                        double stdMemBB   = stdDev(memsBB);
                        Pair<Integer, Integer> finalTransitionsBB = countTransitions(minimizedBB, localAlphabet);

                        bbStates     = String.valueOf(minimizedBB.getStates().size());
                        bbTrans      = String.valueOf(finalTransitionsBB.getFirst());
                        bbLocalTrans = String.valueOf(finalTransitionsBB.getSecond());
                        bbTimeMean   = String.format("%.4f", meanTimeBB);
                        bbTimeStd    = String.format("%.4f", stdTimeBB);
                        bbMemMean    = String.format("%.4f", meanMemBB);
                        bbMemStd     = String.format("%.4f", stdMemBB);

                        bbSccStr      = String.format("%.4f", partTimes.getOrDefault("[getPartitions] partitionIntoSCCWithTauLabels", 0.0));
                        bbBvisStr     = String.format("%.4f", partTimes.getOrDefault("[getPartitions] computeBvis", 0.0));
                        bbInitStr     = String.format("%.4f", partTimes.getOrDefault("[getPartitions] initial bunch + splitter setup", 0.0));
                        bbP1Str       = String.format("%.4f", partTimes.getOrDefault("[getPartitions] Phase 1 (stabilize states) total", 0.0));
                        bbP2Str       = String.format("%.4f", partTimes.getOrDefault("[getPartitions] Phase 2 (refine bunches) total", 0.0));
                        bbPartTotalStr= String.format("%.4f", partTimes.getOrDefault("[getPartitions] total", 0.0));
                        bbItersStr    = String.format("%.0f",  partTimes.getOrDefault("[getPartitions] main loop iterations", 0.0));
                        bbBStatesStr  = String.format("%.4f", buildTimes.getOrDefault("[buildMinimisedMTSFromPartition] build states", 0.0));
                        bbBTransStr   = String.format("%.4f", buildTimes.getOrDefault("[buildMinimisedMTSFromPartition] build transitions", 0.0));
                        bbBTotalStr   = String.format("%.4f", buildTimes.getOrDefault("[buildMinimisedMTSFromPartition] total", 0.0));

                        System.out.printf("  -> BB minimized: %s states, %s local transitions | mean %s ms (std %s) | mean %s MB (std %s)%n",
                                bbStates, bbLocalTrans, bbTimeMean, bbTimeStd, bbMemMean, bbMemStd);
                    }

                    // ---------------------------------------------------------
                    // 4. WSOE — N_RUNS repeticiones
                    // ---------------------------------------------------------
                    double[] timesSOE = new double[N_RUNS];
                    double[] memsSOE  = new double[N_RUNS];
                    MTS<Long, String> minimizedSOE = null;
                    final Map<Long, Map<Long, Boolean>> existUncontrollableLocalPathFinal = existUncontrollableLocalPath;
                    String wsoeError = null;

                    try {
                        for (int run = 0; run < N_RUNS; run++) {
                            MTS<Long, String> freshMTS = loadMTS(output);

                            forceGC();
                            long memBefore = getUsedHeapBytes();
                            long startNano = System.nanoTime();

                            SyntEquivalence syntEquivalence = new SyntEquivalence(
                                    totalTranslator,
                                    sourceWithLabel,
                                    existUncontrollableLocalPathMatrix,
                                    sourcesWithUncontrollablePath,
                                    existUncontrollableLocalPathFinal,
                                    output
                            );

                            List<Pair<Set<Long>, Set<Long>>> partitionsSOE = syntEquivalence.WSOE(
                                    freshMTS, subsysSecond, translatedControllableLabels, goalFluents, output);

                            MTS<Long, String> result = syntEquivalence.minimiseWithPartition(
                                    partitionsSOE, freshMTS, localAlphabet, translatedControllableLabels, translatorControllable);

                            long endNano = System.nanoTime();
                            forceGC();
                            long memAfter = getUsedHeapBytes();

                            timesSOE[run] = (endNano - startNano) / 1_000_000.0;
                            memsSOE[run]  = Math.max(0, (memAfter - memBefore)) / (1024.0 * 1024.0);

                            if (run == N_RUNS - 1) {
                                minimizedSOE = result;
                            }
                        }
                    } catch (Exception e) {
                        wsoeError = e.getClass().getSimpleName() + ": " + e.getMessage();
                        System.out.print("  -> ERROR in WSOE: " + wsoeError + "\n");
                        e.printStackTrace();
                    }

                    String wsoeStates = "-", wsoeTrans = "-", wsoeLocalTrans = "-";
                    String wsoeTimeMean = "-", wsoeTimeStd = "-", wsoeMemMean = "-", wsoeMemStd = "-";

                    if (wsoeError == null) {
                        double meanTimeSOE = mean(timesSOE);
                        double stdTimeSOE  = stdDev(timesSOE);
                        double meanMemSOE  = mean(memsSOE);
                        double stdMemSOE   = stdDev(memsSOE);
                        Pair<Integer, Integer> finalTransitionsSOE = countTransitions(minimizedSOE, localAlphabet);

                        wsoeStates     = String.valueOf(minimizedSOE.getStates().size());
                        wsoeTrans      = String.valueOf(finalTransitionsSOE.getFirst());
                        wsoeLocalTrans = String.valueOf(finalTransitionsSOE.getSecond());
                        wsoeTimeMean   = String.format("%.4f", meanTimeSOE);
                        wsoeTimeStd    = String.format("%.4f", stdTimeSOE);
                        wsoeMemMean    = String.format("%.4f", meanMemSOE);
                        wsoeMemStd     = String.format("%.4f", stdMemSOE);

                        System.out.printf("  -> WSOE minimized: %s states, %s local transitions | mean %s ms (std %s) | mean %s MB (std %s)%n",
                                wsoeStates, wsoeLocalTrans, wsoeTimeMean, wsoeTimeStd, wsoeMemMean, wsoeMemStd);
                    }

                    // ---------------------------------------------------------
                    // 5. Escribir fila en CSV (siempre, con "-" donde hubo error)
                    // ---------------------------------------------------------
                    csvWriter.printf("%s,%d,%d,%d,%d,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,\"%s\",\"%s\"%n",
                            ltsFile.getName(),
                            initialStates, transitionsSize.getFirst(), transitionsSize.getSecond(), localAlphabetSize,
                            bbStates, bbTrans, bbLocalTrans, bbTimeMean, bbTimeStd, bbMemMean, bbMemStd,
                            wsoeStates, wsoeTrans, wsoeLocalTrans, wsoeTimeMean, wsoeTimeStd, wsoeMemMean, wsoeMemStd,
                            bbSccStr, bbBvisStr, bbInitStr, bbP1Str, bbP2Str,
                            bbPartTotalStr, bbItersStr, bbBStatesStr, bbBTransStr, bbBTotalStr,
                            bbError   != null ? bbError   : "",
                            wsoeError != null ? wsoeError : ""
                    );
                    csvWriter.flush();

                } catch (Exception e) {
                    System.out.print("  -> ERROR processing " + ltsFile.getName() + ": " + e.getMessage() + "\n");
                    e.printStackTrace();
                }
            }

            System.out.print("\nProcessing complete. Results saved to " + CSV_OUTPUT_PATH + "\n");

        } catch (Exception e) {
            System.out.print("Failed to initialize CSV Writer: " + e.getMessage() + "\n");
        }
    }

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
