package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.BranchingEquivalence;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.SyntEquivalence;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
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
import java.lang.reflect.Type;
import java.util.*;
import java.util.List;

@RunWith(Parameterized.class)
public class TestBranchingEquivalence {

    private static final String[] RESOURCE_FOLDERS = {"BranchingEquivalence"};
    private static final String FSP_NAME = "ToMinimise";
    private static final Log log = LogFactory.getLog(TestBranchingEquivalence.class);
    private File ltsFile;

    public TestBranchingEquivalence(File getFile) {
        ltsFile = getFile;
    }

    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        List<File> allFiles = new ArrayList<>();
        for (String resource_folder : RESOURCE_FOLDERS) {
            allFiles.addAll(LTSTestsUtils.getFiles(resource_folder));
        }
        return allFiles;
    }

    // -------------------------------------------------------------------------
    // Gson instance shared across both tests, with all custom type adapters
    // including the BitSet fix.
    // -------------------------------------------------------------------------
    private static final Gson GSON = new GsonBuilder()
            // --- FIX: BitSet serialized as long[] so Gson can round-trip it ---
            .registerTypeHierarchyAdapter(BitSet.class, new JsonSerializer<BitSet>() {
                @Override
                public JsonElement serialize(BitSet src, Type typeOfSrc, JsonSerializationContext context) {
                    return context.serialize(src.toLongArray());
                }
            })
            .registerTypeHierarchyAdapter(BitSet.class, new JsonDeserializer<BitSet>() {
                @Override
                public BitSet deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
                        throws JsonParseException {
                    long[] words = context.deserialize(json, long[].class);
                    return BitSet.valueOf(words);
                }
            })
            // --- Fluent interface → concrete impl ---
            .registerTypeAdapter(MTSSynthesis.ar.dc.uba.model.condition.Fluent.class,
                    (JsonDeserializer<MTSSynthesis.ar.dc.uba.model.condition.Fluent>) (json, typeOfT, context) ->
                            context.deserialize(json, FluentImpl.class))
            // --- Symbol interface → concrete impl ---
            .registerTypeAdapter(MTSSynthesis.ar.dc.uba.model.language.Symbol.class,
                    (JsonDeserializer<MTSSynthesis.ar.dc.uba.model.language.Symbol>) (json, typeOfT, context) -> {
                        if (json.isJsonObject()) {
                            JsonObject obj = json.getAsJsonObject();
                            int kind = obj.has("kind") ? obj.get("kind").getAsInt() : ltsa.lts.Symbol.UNKNOWN_TYPE;
                            String string = obj.has("string") ? obj.get("string").getAsString() : null;
                            return new SymbolAdapter(kind, string);
                        }
                        // Fallback: treat a plain string as an IDENTIFIER symbol
                        return new SymbolAdapter(ltsa.lts.Symbol.IDENTIFIER, json.getAsString());
                    })
            // --- Color ---
            .registerTypeAdapter(Color.class, (JsonDeserializer<Color>) (json, typeOfT, context) -> {
                try {
                    if (json.isJsonObject()) {
                        JsonObject obj = json.getAsJsonObject();
                        if (obj.has("value")) {
                            return new Color(obj.get("value").getAsInt(), true);
                        } else if (obj.has("r") && obj.has("g") && obj.has("b")) {
                            int r = obj.get("r").getAsInt();
                            int g = obj.get("g").getAsInt();
                            int b = obj.get("b").getAsInt();
                            int a = obj.has("a") ? obj.get("a").getAsInt() : 255;
                            return new Color(r, g, b, a);
                        }
                    } else if (json.isJsonPrimitive()) {
                        return new Color(json.getAsInt(), true);
                    }
                } catch (Exception e) {
                    System.err.println("Warning: Could not parse Color, defaulting to BLACK. JSON: " + json);
                }
                return Color.BLACK;
            })
            .create();

    // -------------------------------------------------------------------------
    // Type tokens declared once and reused
    // -------------------------------------------------------------------------
    private static final Type SET_STRING_TYPE =
            new TypeToken<Set<String>>() {}.getType();
    private static final Type MAP_STRING_STRING_TYPE =
            new TypeToken<Map<String, String>>() {}.getType();
    private static final Type SOURCE_WITH_LABEL_TYPE =
            new TypeToken<HashMap<Long, HashMap<String, Set<Long>>>>() {}.getType();
    private static final Type SOURCES_WITH_UNCONTROLLABLE_PATH_TYPE =
            new TypeToken<Map<Long, Set<Long>>>() {}.getType();
    // FIX: BitSet[] round-trips through the custom adapter registered above
    private static final Type BITSET_ARRAY_TYPE =
            new TypeToken<BitSet[]>() {}.getType();
    private static final Type FLUENT_SET_TYPE =
            new TypeToken<Set<Fluent>>() {}.getType();
    private static final Type TOTAL_TRANSLATOR_TYPE =
            new TypeToken<Vector<HashMap<String, String>>>() {}.getType();
    private static final Type EXIST_UNCONTROLLABLE_LOCAL_PATH_TYPE =
            new TypeToken<Map<Long, Map<Long, Boolean>>>() {}.getType();
    private static final Type MAP_TYPE =
            new TypeToken<Map<String, Object>>() {}.getType();

    // =========================================================================
    // TEST 1 – single-file parametrised test (unchanged logic, just cleaned up)
    // =========================================================================
    @Test
    public void testCompareAlgorithms_SinChecks() throws Exception {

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

            Set<String> explicitControllables = Set.of(
                    "tau_descend.1.1", "approach.1", "approach.0",
                    "descend.0.0", "tau_descend.0.1", "descend.1.0"
            );

            for (String action : allActions) {
                boolean isTau = false;

                if (action.startsWith(TAU_PREFIX)) {
                    isTau = true;
                    tauLabels.add(action);
                } else {
                    uncontrollableActions.add(action);
                }

                boolean isControllable = explicitControllables.contains(action);
                if (isControllable) controllableActions.add(action);

                log.info("  -> '" + action + "' [BB_Tau=" + isTau + ", SOE_Ctrl=" + isControllable + "]");
            }

            report.append("\nEjecutando Branching Equivalence (BB)...\n");
            long startTimeBB = System.nanoTime();
            Map<String, String> translatorControllable = new HashMap<>();
            Pair<Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>>, Map<String, Double>> partitionResult
                    = BranchingEquivalence.getPartitions(originalMTS, tauLabels);
            Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>> branchingPartition = partitionResult.getFirst();

            Pair<MTS<Long, String>, Map<String, Double>> buildResult
                    = BranchingEquivalence.buildMinimisedMTSFromPartition(originalMTS, tauLabels, translatorControllable, branchingPartition);
            MTS<Long, String> minimizedBB = buildResult.getFirst();

            long endTimeBB = System.nanoTime();
            double durationBB_ms = (endTimeBB - startTimeBB) / 1_000_000.0;
            report.append(String.format("  -> BB minimizado. Estados: %d (%.4f ms)\n", minimizedBB.getStates().size(), durationBB_ms));

            report.append("\nEjecutando Synthesis Equivalence (SOE)...\n");

            HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel = buildSourceWithLabel(originalMTS);
            Map<Long, Set<Long>> sourcesWithUncontrollablePath = buildSourcesWithUncontrollablePath(originalMTS, tauLabels, controllableActions);
            long maxStateID = originalMTS.getStates().stream().max(Long::compareTo).orElse(0L);
            int stateCount = (int) maxStateID + 2;
            BitSet[] bitSet = new BitSet[stateCount];
            for (int i = 0; i < stateCount; i++) bitSet[i] = new BitSet();

            SyntEquivalence syntEquivalence = new SyntEquivalence(
                    new Vector<>(), sourceWithLabel, bitSet, sourcesWithUncontrollablePath, null, null);
            Pair<Set<String>, Set<String>> labelsSOE = Pair.create(allActions, tauLabels);
            Set<Fluent> fluents = new HashSet<>();

            long startTimeSOE = System.nanoTime();
            List<Pair<Set<Long>, Set<Long>>> partitionsSOE = syntEquivalence.WSOE(
                    originalMTS, labelsSOE, controllableActions, fluents, output);
            MTS<Long, String> minimizedSOE = syntEquivalence.minimiseWithPartition(
                    partitionsSOE, originalMTS, tauLabels, controllableActions, translatorControllable);
            long endTimeSOE = System.nanoTime();
            double durationSOE_ms = (endTimeSOE - startTimeSOE) / 1_000_000.0;
            report.append(String.format("  -> SOE minimizado. Estados: %d (%.4f ms)\n", minimizedSOE.getStates().size(), durationSOE_ms));

        } catch (AssertionError e) {
            report.append("\nVEREDICTO: FALLÓ (").append(e.getMessage()).append(")\n");
        } catch (Exception e) {
            report.append("\nVEREDICTO: ERROR (").append(e.getMessage()).append(")\n");
        } finally {
            String originalName = ltsFile.getName().replace(".lts", "");
            String outputPath = "test_results/";
            File outputDir = new File(outputPath);
            if (!outputDir.exists()) outputDir.mkdirs();

            String reportPath = outputPath + originalName + "_report.txt";
            try (PrintWriter writer = new PrintWriter(new FileWriter(reportPath))) {
                writer.print(report.toString());
            } catch (IOException e) {
                System.err.println("¡Falló la escritura del reporte! " + e.getMessage());
            }
            System.out.println(report.toString());
        }
    }

    // =========================================================================
    // TEST 2 – batch CSV comparison (BitSet fix applied here)
    // =========================================================================
    private static final String LTS_FOLDER_PATH = "src/test/java/IntegrationTests/lts_models";
    private static final String CSV_OUTPUT_PATH  = "minimization_results.csv";

    @Test
    public void testCompareAlgorithmsBatchToCSV() {
        File folder = new File(LTS_FOLDER_PATH);
        File[] listOfFiles = folder.listFiles((dir, name) -> name.endsWith(".lts") || name.endsWith(".fsp"));

        if (listOfFiles == null || listOfFiles.length == 0) {
            System.out.print("No LTS files found in directory: " + folder.getPath() + "\n");
            return;
        }

        try (PrintWriter csvWriter = new PrintWriter(new FileWriter(CSV_OUTPUT_PATH, true))) {

            csvWriter.println("Model,InitialStates,InitialTransitions,InitialLocalTransitions,LocalAlphabetSize," +
                    "FinalStatesBB,FinalTransitionsBB,FinalLocalTransitionsBB,TimeBB_ms," +
                    "FinalStatesWSOE,FinalTransitionsWSOE,FinalLocalTransitionsWSOE,TimeWSOE_ms," +
                    "BB_SCC_ms,BB_Bvis_ms,BB_InitSplit_ms,BB_Phase1_ms,BB_Phase2_ms,BB_PartTotal_ms," +
                    "BB_MainLoopIters,BB_BuildStates_ms,BB_BuildTrans_ms,BB_BuildTotal_ms");

            for (File ltsFile : listOfFiles) {
                String filename = ltsFile.getName();
                String baseName = filename.substring(0, filename.lastIndexOf('.'));
                File jsonFile = new File(folder, "configs_" + baseName + ".json");

                if (!jsonFile.exists()) {
                    System.out.print("Skipping " + filename + " (Missing configuration JSON: " + jsonFile.getName() + ")\n");
                    continue;
                }

                // Filter by state count encoded in filename (iter_K_states_N_timestamp.lts)
                try {
                    String[] parts = filename.split("_");
                    if (parts.length >= 4 && parts[2].equals("states")) {
                        int expectedStates = Integer.parseInt(parts[3]);
                        if (expectedStates <= 1000) {
                            System.out.print("Skipping " + filename + " (States: " + expectedStates + " <= 1000)\n");
                            continue;
                        }
                    }
                } catch (NumberFormatException e) {
                    System.out.print("Skipping " + filename + " (Does not match expected naming convention)\n");
                    continue;
                }

                System.out.print("************************************************************\n");
                System.out.print("PROCESSING MODEL: " + filename + "\n");

                try {
                    // ---------------------------------------------------------
                    // 1. Load Configurations from JSON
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

                    Set<Fluent> goalFluents = GSON.fromJson(
                            GSON.toJson(configDataRaw.get("goalFluents")), FLUENT_SET_TYPE);
                    Map<String, String> translatorControllable = GSON.fromJson(
                            GSON.toJson(configDataRaw.get("translatorControllable")), MAP_STRING_STRING_TYPE);

                    HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel = GSON.fromJson(
                            GSON.toJson(configDataRaw.get("sourceWithLabel")), SOURCE_WITH_LABEL_TYPE);

                    // FIX: BitSet[] is now correctly deserialized via the custom adapter
                    BitSet[] existUncontrollableLocalPathMatrix = GSON.fromJson(
                            GSON.toJson(configDataRaw.get("existUncontrollableLocalPathMatrix")), BITSET_ARRAY_TYPE);

                    Map<Long, Set<Long>> sourcesWithUncontrollablePath = GSON.fromJson(
                            GSON.toJson(configDataRaw.get("sourcesWithUncontrollablePath")), SOURCES_WITH_UNCONTROLLABLE_PATH_TYPE);
                    Vector<HashMap<String, String>> totalTranslator = GSON.fromJson(
                            GSON.toJson(configDataRaw.get("totalTranslator")), TOTAL_TRANSLATOR_TYPE);

                    // FIX: null-safe – this field may be absent in older saved configs
                    Map<Long, Map<Long, Boolean>> existUncontrollableLocalPath = null;
                    if (configDataRaw.get("existUncontrollableLocalPath") != null) {
                        existUncontrollableLocalPath = GSON.fromJson(
                                GSON.toJson(configDataRaw.get("existUncontrollableLocalPath")),
                                EXIST_UNCONTROLLABLE_LOCAL_PATH_TYPE);
                    }

                    // ---------------------------------------------------------
                    // 2. Load LTS Model
                    // ---------------------------------------------------------
                    FileInput lts = new FileInput(ltsFile);
                    LTSOutput output = new TestLTSOuput();
                    LTSCompiler compiled = new LTSCompiler(lts, output, ".");
                    compiled.compile();
                    CompositeState compositeState = compiled.continueCompilation("DEFAULT");
                    MTS<Long, String> originalMTS =
                            AutomataToMTSConverter.getInstance().convert(compositeState.machines.get(0));

                    int initialStates = originalMTS.getStates().size();
                    Pair<Integer, Integer> transitionsSize = countTransitions(originalMTS, localAlphabet);
                    int localAlphabetSize = localAlphabet.size();
                    System.out.printf("  -> Initial States: %d | Transitions: %d | Local Alphabet: %d | Local Transitions: %d%n",
                            initialStates, transitionsSize.getFirst(), localAlphabetSize, transitionsSize.getSecond());

                    // ---------------------------------------------------------
                    // 3. Branching Bisimulation (BB)
                    // ---------------------------------------------------------
                    long startTimeBB = System.nanoTime();

                    Pair<Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>>, Map<String, Double>> partitionResult =
                            BranchingEquivalence.getPartitions(originalMTS, localAlphabet);
                    Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>> branchingPartition =
                            partitionResult.getFirst();
                    Map<String, Double> partTimes = partitionResult.getSecond();

                    Pair<MTS<Long, String>, Map<String, Double>> buildResult =
                            BranchingEquivalence.buildMinimisedMTSFromPartition(
                                    originalMTS, localAlphabet, translatorControllable, branchingPartition);
                    MTS<Long, String> minimizedBB = buildResult.getFirst();
                    Map<String, Double> buildTimes = buildResult.getSecond();

                    long endTimeBB = System.nanoTime();
                    double durationBB_ms = (endTimeBB - startTimeBB) / 1_000_000.0;
                    int finalStatesBB = minimizedBB.getStates().size();
                    Pair<Integer, Integer> finalTransitionsBB = countTransitions(minimizedBB, localAlphabet);

                    double bbScc      = partTimes.getOrDefault("[getPartitions] partitionIntoSCCWithTauLabels", 0.0);
                    double bbBvis     = partTimes.getOrDefault("[getPartitions] computeBvis", 0.0);
                    double bbInit     = partTimes.getOrDefault("[getPartitions] initial bunch + splitter setup", 0.0);
                    double bbP1       = partTimes.getOrDefault("[getPartitions] Phase 1 (stabilize states) total", 0.0);
                    double bbP2       = partTimes.getOrDefault("[getPartitions] Phase 2 (refine bunches) total", 0.0);
                    double bbPartTotal= partTimes.getOrDefault("[getPartitions] total", 0.0);
                    double bbIters    = partTimes.getOrDefault("[getPartitions] main loop iterations", 0.0);
                    double bbBStates  = buildTimes.getOrDefault("[buildMinimisedMTSFromPartition] build states", 0.0);
                    double bbBTrans   = buildTimes.getOrDefault("[buildMinimisedMTSFromPartition] build transitions", 0.0);
                    double bbBTotal   = buildTimes.getOrDefault("[buildMinimisedMTSFromPartition] total", 0.0);

                    System.out.printf("  -> BB minimized: %d states, %d local transitions in %.4f ms%n",
                            finalStatesBB, finalTransitionsBB.getSecond(), durationBB_ms);

                    // ---------------------------------------------------------
                    // 4. WSOE
                    // ---------------------------------------------------------
                    long startTimeSOE = System.nanoTime();

                    SyntEquivalence syntEquivalence = new SyntEquivalence(
                            totalTranslator,
                            sourceWithLabel,
                            existUncontrollableLocalPathMatrix,
                            sourcesWithUncontrollablePath,
                            existUncontrollableLocalPath,
                            output
                    );

                    List<Pair<Set<Long>, Set<Long>>> partitionsSOE = syntEquivalence.WSOE(
                            originalMTS, subsysSecond, translatedControllableLabels, goalFluents, output);

                    MTS<Long, String> minimizedSOE = syntEquivalence.minimiseWithPartition(
                            partitionsSOE, originalMTS, localAlphabet, translatedControllableLabels, translatorControllable);

                    long endTimeSOE = System.nanoTime();
                    double durationSOE_ms = (endTimeSOE - startTimeSOE) / 1_000_000.0;
                    int finalStatesSOE = minimizedSOE.getStates().size();
                    Pair<Integer, Integer> finalTransitionsSOE = countTransitions(minimizedSOE, localAlphabet);
                    System.out.printf("  -> WSOE minimized: %d states, %d local transitions in %.4f ms%n",
                            finalStatesSOE, finalTransitionsSOE.getSecond(), durationSOE_ms);

                    // ---------------------------------------------------------
                    // 5. Write CSV row
                    // ---------------------------------------------------------
                    csvWriter.printf("%s,%d,%d,%d,%d,%d,%d,%d,%.4f,%d,%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%.0f,%.4f,%.4f,%.4f%n",
                            ltsFile.getName(),
                            initialStates, transitionsSize.getFirst(), transitionsSize.getSecond(), localAlphabetSize,
                            finalStatesBB, finalTransitionsBB.getFirst(), finalTransitionsBB.getSecond(), durationBB_ms,
                            finalStatesSOE, finalTransitionsSOE.getFirst(), finalTransitionsSOE.getSecond(), durationSOE_ms,
                            bbScc, bbBvis, bbInit, bbP1, bbP2, bbPartTotal, bbIters, bbBStates, bbBTrans, bbBTotal);
                    csvWriter.flush();

                } catch (Exception e) {
                    System.out.print("  -> ERROR processing " + ltsFile.getName() + ": " + e.getMessage() + "\n");
                    e.printStackTrace();
                }
            }

            System.out.print("\nBatch processing complete. Results saved to " + CSV_OUTPUT_PATH + "\n");

        } catch (Exception e) {
            System.out.print("Failed to initialize CSV Writer: " + e.getMessage() + "\n");
        }
    }

    // =========================================================================
    // Helpers (unchanged)
    // =========================================================================

    private HashMap<Long, HashMap<String, Set<Long>>> buildSourceWithLabel(MTS<Long, String> mts) {
        HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel = new HashMap<>();
        for (Long state : mts.getStates()) sourceWithLabel.put(state, new HashMap<>());

        for (Long sourceState : mts.getStates()) {
            for (Pair<String, Long> transition : mts.getTransitions(sourceState, MTS.TransitionType.REQUIRED)) {
                sourceWithLabel.get(transition.getSecond())
                        .computeIfAbsent(transition.getFirst(), k -> new HashSet<>())
                        .add(sourceState);
            }
        }
        return sourceWithLabel;
    }

    private Map<Long, Set<Long>> buildSourcesWithUncontrollablePath(
            MTS<Long, String> mts, Set<String> localLabels, Set<String> controllableActions) {

        Set<String> uncontrollableLocal = new HashSet<>(localLabels);
        uncontrollableLocal.removeAll(controllableActions);

        Map<Long, Set<Long>> predecessors = new HashMap<>();
        for (Long sourceState : mts.getStates()) {
            for (Pair<String, Long> t : mts.getTransitions(sourceState, MTS.TransitionType.REQUIRED)) {
                if (uncontrollableLocal.contains(t.getFirst())) {
                    predecessors.computeIfAbsent(t.getSecond(), k -> new HashSet<>()).add(sourceState);
                }
            }
        }

        Map<Long, Set<Long>> sourcesMap = new HashMap<>();
        for (Long state : mts.getStates()) {
            Set<Long> reachable = new HashSet<>();
            Queue<Long> queue = new LinkedList<>();
            queue.add(state);
            reachable.add(state);
            while (!queue.isEmpty()) {
                for (Long pred : predecessors.getOrDefault(queue.poll(), Collections.emptySet())) {
                    if (reachable.add(pred)) queue.add(pred);
                }
            }
            sourcesMap.put(state, reachable);
        }
        return sourcesMap;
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

    // Add this inner class anywhere in TestBranchingEquivalence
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