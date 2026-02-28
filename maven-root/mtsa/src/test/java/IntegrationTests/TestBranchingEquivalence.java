package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.BranchingEquivalence;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.SyntEquivalence;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.lts.*;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.jgrapht.alg.util.Triple;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.*;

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
        List<File> allFiles = new ArrayList();
        for (String resource_folder:RESOURCE_FOLDERS) {
            allFiles.addAll(LTSTestsUtils.getFiles(resource_folder));
        }
        return allFiles;
    }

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
                    = BranchingEquivalence.getPartitions(originalMTS, tauLabels); // <-- UPDATED CALL
            // if minimization has a selfloop change, we have to use the new distinguisher, if null we use localControlerMTS
            MTS<Long, String> minimizedBB
                    = BranchingEquivalence.buildMinimisedMTSFromPartition(originalMTS, tauLabels, translatorControllable,  branchingPartition);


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
}
