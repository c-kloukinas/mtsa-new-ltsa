package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.BranchingEquivalence;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.SyntEquivalence;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.lts.ltl.AssertDefinition;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.jgrapht.alg.util.Triple;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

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
    public void simplestTest() throws Exception {
        MTS<Long, String> original = new MTSImpl<>(1L);
        original.addState(2L);
        original.addState(3L);

        String tau = "tau";
        String action = "action";
        original.addAction(action);
        original.addAction(tau);
        original.addTransition(1L, tau, 2L, MTS.TransitionType.REQUIRED);
        original.addTransition(1L, action, 3L, MTS.TransitionType.REQUIRED);
        original.addTransition(2L, action, 3L, MTS.TransitionType.REQUIRED);

        Set<String> tauLabels = new HashSet<>();
        tauLabels.add(tau);

        Pair<List<Set<Long>>, Set<Triple<Long, String, Long>>> p = BranchingEquivalence.getPartitions(original, tauLabels);

        log.debug(p.getFirst());

        MTS<Long, String> mts = BranchingEquivalence.buildMinimisedMTS(original, tauLabels);

        log.debug(p.getFirst());
    }

    @Test
    public void simplestTestWithTwoLabels() throws Exception {
        MTS<Long, String> original = new MTSImpl<>(1L);
        original.addState(2L);
        original.addState(3L);

        String tau = "tau";
        String actionA = "actionA";
        String actionB = "actionB";
        original.addAction(actionA);
        original.addAction(actionB);
        original.addAction(tau);
        original.addTransition(1L, tau, 2L, MTS.TransitionType.REQUIRED);
        original.addTransition(1L, actionA, 3L, MTS.TransitionType.REQUIRED);
        original.addTransition(2L, actionB, 3L, MTS.TransitionType.REQUIRED);

        Set<String> tauLabels = new HashSet<>();
        tauLabels.add(tau);

        Pair<List<Set<Long>>, Set<Triple<Long, String, Long>>> p = BranchingEquivalence.getPartitions(original, tauLabels);

        log.debug(p.getFirst());

        MTS<Long, String> mts = BranchingEquivalence.buildMinimisedMTS(original, tauLabels);

        log.debug(p.getFirst());
    }

    @Test
    public void simplestTestWithTwoTauLabels() throws Exception {
        MTS<Long, String> original = new MTSImpl<>(0L);
        original.addState(1L);
        original.addState(2L);
        original.addState(3L);

        String tau = "tau";
        String actionA = "actionA";
        String actionB = "actionB";
        original.addAction(actionA);
        original.addAction(actionB);
        original.addAction(tau);
        original.addTransition(0L, tau, 1L, MTS.TransitionType.REQUIRED);
        original.addTransition(0L, actionA, 3L, MTS.TransitionType.REQUIRED);
        original.addTransition(1L, tau, 2L, MTS.TransitionType.REQUIRED);
        original.addTransition(2L, actionA, 3L, MTS.TransitionType.REQUIRED);
        original.addTransition(3L, actionB, 3L, MTS.TransitionType.REQUIRED);

        Set<String> tauLabels = new HashSet<>();
        tauLabels.add(tau);

        Pair<List<Set<Long>>, Set<Triple<Long, String, Long>>> p = BranchingEquivalence.getPartitions(original, tauLabels);

        log.debug(p.getFirst());

        MTS<Long, String> mts = BranchingEquivalence.buildMinimisedMTS(original, tauLabels);

        log.debug(p.getFirst());
    }

    @Test
    public void eightNodesTest() throws Exception {
        MTS<Long, String> original = new MTSImpl<>(null);
        original.addState(1L);
        original.addState(2L);
        original.addState(3L);
        original.addState(4L);
        original.addState(5L);
        original.addState(6L);

        String tau = "tau";
        String actionA = "a";
        String actionB = "b";
        original.addAction(actionA);
        original.addAction(actionB);
        original.addAction(tau);
        original.addTransition(1L, tau, 2L, MTS.TransitionType.REQUIRED);
        original.addTransition(1L, actionA, 5L, MTS.TransitionType.REQUIRED);
        original.addTransition(3L, actionA, 5L, MTS.TransitionType.REQUIRED);
        original.addTransition(2L, actionB, 6L, MTS.TransitionType.REQUIRED);
        original.addTransition(4L, actionB, 6L, MTS.TransitionType.REQUIRED);

        Set<String> tauLabels = new HashSet<>();
        tauLabels.add(tau);

        Pair<List<Set<Long>>, Set<Triple<Long, String, Long>>> p = BranchingEquivalence.getPartitions(original, tauLabels);

        log.debug(p.getFirst());

        MTS<Long, String> mts = BranchingEquivalence.buildMinimisedMTS(original, tauLabels);

        log.debug(p.getFirst());
    }


    private long getBlockId(List<Set<Long>> partition, long state) {
        for (int i = 0; i < partition.size(); i++) {
            if (partition.get(i).contains(state)) {
                return i;
            }
        }
        return -1L; // No encontrado
    }

    @Test
    public void testControllability() throws Exception {
        FileInput lts = new FileInput(ltsFile);
        LTSOutput output = new TestLTSOuput();
        LTSCompiler compiled = new LTSCompiler(lts, output, ".");
        compiled.compile();

        CompositeState compositeStateC = compiled.continueCompilation(FSP_NAME);
        String fileLTS = lts.getSource();
        MTS<Long, String> automata = AutomataToMTSConverter.getInstance().convert(compositeStateC.machines.get(0));

        Set<String> allActions = new HashSet<>(automata.getActions());
        Set<String> tauLabels = new HashSet<>();


        final String TAU_PREFIX = "tau";

        for (String action : allActions) {
            if (action.startsWith(TAU_PREFIX)) {
                tauLabels.add(action);
            }
        }

        MTS<Long, String> minimizedBB = BranchingEquivalence.buildMinimisedMTS(automata, tauLabels);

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

            final String TAU_PREFIX = "tau";

            log.info("Analizando acciones en [" + ltsFile.getName() + "] con la convención de prefijos:");

            for (String action : allActions) {
                boolean isTau = false, isLocal = false, isControllable = true;

                if (action.startsWith(TAU_PREFIX)) {
                    isTau = true;

                    tauLabels.add(action);

                } else {
                    uncontrollableActions.add(action);
                }

                log.info("  -> '" + action + "' [BB_Tau=" + (isTau || (isLocal && !isControllable)) + ", SOE_Local=" + isLocal + ", SOE_Ctrl=" + isControllable + "]");
            }

            report.append("\nEjecutando Branching Equivalence (BB)...\n");
            long startTimeBB = System.nanoTime();
            MTS<Long, String> minimizedBB = BranchingEquivalence.buildMinimisedMTS(originalMTS, tauLabels);
            long endTimeBB = System.nanoTime();
            double durationBB_ms = (endTimeBB - startTimeBB) / 1_000_000.0;
            report.append(String.format("  -> BB minimizado. Estados: %d\n", minimizedBB.getStates().size()));

            report.append("\nEjecutando Synthesis Equivalence (SOE)...\n");

            HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel = buildSourceWithLabel(originalMTS);
            Map<Long, Set<Long>> sourcesWithUncontrollablePath = buildSourcesWithUncontrollablePath(originalMTS, tauLabels, new HashSet<>());
            long maxStateID = originalMTS.getStates().stream().max(Long::compareTo).orElse(0L);
            int stateCount = (int) maxStateID + 2;
            BitSet[] bitSet = new BitSet[stateCount];
            for(int i=0; i<stateCount; i++) bitSet[i] = new BitSet();
            SyntEquivalence syntEquivalence = new SyntEquivalence(new Vector<>(), sourceWithLabel, bitSet, sourcesWithUncontrollablePath, null, null);
            Pair<Set<String>, Set<String>> labelsSOE = Pair.create(allActions, tauLabels);
            Set<Fluent> fluents = new HashSet<>();

            long startTimeSOE = System.nanoTime();
            List<Pair<Set<Long>, Set<Long>>> partitionsSOE = syntEquivalence.WSOE(originalMTS, labelsSOE, new HashSet<>(), fluents, output);
            Map<String, String> translatorControllable = new HashMap<>();
            MTS<Long, String> minimizedSOE = syntEquivalence.minimiseWithPartition(partitionsSOE, originalMTS, tauLabels, new HashSet<>(), translatorControllable);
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
