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
    private static final String FSP_NAME = "DEFAULT";
    private static final Log log = LogFactory.getLog(TestBranchingEquivalence.class);
    private File ltsFile;

    public TestBranchingEquivalence(File getFile) {
        ltsFile = getFile;
    }

    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        List<File> allFiles = new ArrayList<>();
        for (String resource_folder : RESOURCE_FOLDERS) {
            List<File> found = LTSTestsUtils.getFiles(resource_folder);
            // AGREGAR ESTO:
            System.out.println("Buscando en folder: " + resource_folder);
            System.out.println("Archivos encontrados: " + found.size());
            for (File f : found) {
                System.out.println("  -> " + f.getAbsolutePath());
            }
            allFiles.addAll(found);
        }
        return allFiles;
    }


    private static final Gson GSON = GsonConfig.INSTANCE;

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
            new TypeToken<Set<Fluent>>() {}.getType();
    private static final Type TOTAL_TRANSLATOR_TYPE =
            new TypeToken<Vector<HashMap<String, String>>>() {}.getType();
    private static final Type EXIST_UNCONTROLLABLE_LOCAL_PATH_TYPE =
            new TypeToken<Map<Long, Map<Long, Boolean>>>() {}.getType();
    private static final Type MAP_TYPE =
            new TypeToken<Map<String, Object>>() {}.getType();

    // =========================================================================
    // TEST 1
    // =========================================================================
    @Test
    public void testCompareAlgorithms_SinChecks() throws Exception {

        StringBuilder report = new StringBuilder();
        report.append("************************************************************\n");
        report.append("INICIANDO TEST: ").append(ltsFile.getName()).append("\n");
        report.append("************************************************************\n\n");

        try {
            // -----------------------------------------------------------------
            // 1. Leer JSON — solo lo que NO depende de IDs de estado
            // -----------------------------------------------------------------
            String baseName = ltsFile.getName().replace(".lts", "");
            File jsonFile = new File(ltsFile.getParentFile(), "configs_" + baseName + ".json");

            if (!jsonFile.exists()) {
                report.append("VEREDICTO: ERROR (No se encontró el JSON: " + jsonFile.getName() + ")\n");
                return;
            }

            Map<String, Object> configDataRaw;
            try (FileReader reader = new FileReader(jsonFile)) {
                configDataRaw = GSON.fromJson(reader, MAP_TYPE);
            }

            Set<String> tauLabels = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("localAlphabet")), SET_STRING_TYPE);
            Set<String> controllableActions = GSON.fromJson(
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
            Vector<HashMap<String, String>> totalTranslator = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("totalTranslator")), TOTAL_TRANSLATOR_TYPE);
            // Esta también es independiente de IDs de estado
            Set<String> localUncontrollableAndFormulaLabels = GSON.fromJson(
                    GSON.toJson(configDataRaw.get("localUncontrollableAndFormulaLabels")), SET_STRING_TYPE);

            // -----------------------------------------------------------------
            // 2. Cargar modelo LTS
            // -----------------------------------------------------------------
            FileInput lts = new FileInput(ltsFile);
            LTSOutput output = new TestLTSOuput();
            LTSCompiler compiled = new LTSCompiler(lts, output, ".");
            compiled.compile();
            CompositeState compositeState = compiled.continueCompilation(FSP_NAME);
            MTS<Long, String> originalMTS = AutomataToMTSConverter.getInstance().convert(compositeState.machines.get(0));

            // -----------------------------------------------------------------
            // 3. Recomputar estructuras desde el MTS recién cargado
            //    (los IDs del JSON no sirven, son de otra numeración)
            // -----------------------------------------------------------------
            HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel =
                    TransitiveClosureUtils.getPredecessors(originalMTS);

            BitSet[] existUncontrollableLocalPathMatrix =
                    TransitiveClosureUtils.searchPathsWithMatrix(originalMTS, localUncontrollableAndFormulaLabels, output);

            Map<Long, Set<Long>> sourcesWithUncontrollablePath =
                    buildSourcesWithUncontrollablePath(existUncontrollableLocalPathMatrix);

            // existUncontrollableLocalPath puede ser null, el constructor de SyntEquivalence lo acepta
            Map<Long, Map<Long, Boolean>> existUncontrollableLocalPath = null;

            // -----------------------------------------------------------------
            // 4. Branching Bisimulation (BB)
            // -----------------------------------------------------------------
            report.append("\nEjecutando Branching Equivalence (BB)...\n");
            long startTimeBB = System.nanoTime();

            Pair<Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>>, Map<String, Double>> partitionResult
                    = BranchingEquivalence.getPartitions(originalMTS, tauLabels);
            Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>> branchingPartition = partitionResult.getFirst();
            Pair<MTS<Long, String>, Map<String, Double>> buildResult
                    = BranchingEquivalence.buildMinimisedMTSFromPartition(originalMTS, tauLabels, translatorControllable, branchingPartition);
            MTS<Long, String> minimizedBB = buildResult.getFirst();

            long endTimeBB = System.nanoTime();
            report.append(String.format("  -> BB minimizado. Estados: %d (%.4f ms)\n",
                    minimizedBB.getStates().size(), (endTimeBB - startTimeBB) / 1_000_000.0));

            // -----------------------------------------------------------------
            // 5. Synthesis Equivalence (SOE)
            // -----------------------------------------------------------------
            // Verificar que las estructuras que estamos pasando corresponden al MTS cargado
            // Comparar estructura del MTS cargado
            System.out.println("=== DEBUG MTS ===");
            System.out.println("Estados: " + originalMTS.getStates().size());
            System.out.println("Acciones: " + originalMTS.getActions());

            int localCount = 0, contCount = 0, uncCount = 0;
            for (Long s : originalMTS.getStates()) {
                for (Pair<String, Long> t : originalMTS.getTransitions(s, MTS.TransitionType.REQUIRED)) {
                    if (tauLabels.contains(t.getFirst())) localCount++;
                    if (controllableActions.contains(t.getFirst())) contCount++;
                    if (localUncontrollableAndFormulaLabels.contains(t.getFirst())) uncCount++;
                }
            }
            System.out.println("Transiciones locales: " + localCount);
            System.out.println("Transiciones controllables: " + contCount);
            System.out.println("Transiciones uncontrollables (formula): " + uncCount);

            log.info("MTS states: " + originalMTS.getStates().size());
            log.info("sourceWithLabel keys: " + sourceWithLabel.size());
            log.info("matrix length: " + existUncontrollableLocalPathMatrix.length);
            log.info("sourcesWithUncontrollablePath keys: " + sourcesWithUncontrollablePath.size());

            // Verificar un estado concreto
            Long estado0 = 0L;
            log.info("Transiciones desde estado 0 en MTS: " + originalMTS.getTransitions(estado0, MTS.TransitionType.REQUIRED));
            log.info("sourceWithLabel para estado 0: " + sourceWithLabel.get(estado0));

            report.append("\nEjecutando Synthesis Equivalence (SOE)...\n");
            long startTimeSOE = System.nanoTime();

            SyntEquivalence syntEquivalence = new SyntEquivalence(
                    totalTranslator, sourceWithLabel, existUncontrollableLocalPathMatrix,
                    sourcesWithUncontrollablePath, existUncontrollableLocalPath, output);
            List<Pair<Set<Long>, Set<Long>>> partitionsSOE = syntEquivalence.WSOE(
                    originalMTS, subsysSecond, controllableActions, goalFluents, output);
            MTS<Long, String> minimizedSOE = syntEquivalence.minimiseWithPartition(
                    partitionsSOE, originalMTS, tauLabels, controllableActions, translatorControllable);

            long endTimeSOE = System.nanoTime();
            report.append(String.format("  -> SOE minimizado. Estados: %d (%.4f ms)\n",
                    minimizedSOE.getStates().size(), (endTimeSOE - startTimeSOE) / 1_000_000.0));

        } catch (AssertionError e) {
            report.append("\nVEREDICTO: FALLÓ (").append(e.getMessage()).append(")\n");
        } catch (Exception e) {
            report.append("\nVEREDICTO: ERROR (").append(e.getMessage()).append(")\n");
        } finally {
            String outputPath = "test_results/";
            new File(outputPath).mkdirs();
            String reportPath = outputPath + ltsFile.getName().replace(".lts", "") + "_report.txt";
            try (PrintWriter writer = new PrintWriter(new FileWriter(reportPath))) {
                writer.print(report.toString());
            } catch (IOException e) {
                System.err.println("¡Falló la escritura del reporte! " + e.getMessage());
            }
            System.out.println(report.toString());
        }
    }

    // -----------------------------------------------------------------
// Helper: replica getSourcesWithUncontrollablePath de SyntEquivalence
// -----------------------------------------------------------------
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
    // TEST 2 – batch CSV comparison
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

                try {
                    String[] parts = filename.split("_");
                    if (parts.length >= 2 && parts[0].equals("states")) {
                        int expectedStates = Integer.parseInt(parts[1]);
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

                    long startTimeBB = System.nanoTime();
                    Pair<Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>>, Map<String, Double>> partitionResult =
                            BranchingEquivalence.getPartitions(originalMTS, localAlphabet);
                    Pair<List<Set<Long>>, List<Set<Triple<Long, String, Long>>>> branchingPartition = partitionResult.getFirst();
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

                    long startTimeSOE = System.nanoTime();
                    SyntEquivalence syntEquivalence = new SyntEquivalence(
                            totalTranslator, sourceWithLabel, existUncontrollableLocalPathMatrix,
                            sourcesWithUncontrollablePath, existUncontrollableLocalPath, output);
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
    // Helpers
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
}
