package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional;

import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.CompositionHeuristic;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.GoalAdapter;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.lts.CompactState;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import ltsa.lts.CompositeState;
import net.sf.javabdd.BDD;
import java.util.*;
import java.util.stream.Collectors;


public class SymbolicCompositional {

    private final ControllerGoal<String> goal;
    private List<CompactState> pendingCompactStates = new ArrayList<>();
    private List<MTS<Long, String>> pendingLTSs;
    private final Map<Integer, BDD> winningStatesLog = new HashMap<>();
    private final Set<String> controllableActions;
    private int iterationCounter = 0;

    public SymbolicCompositional(CompositeState cs) {
        // Convertimos los CompactState de LTSA a nuestra interfaz LTS
        this.pendingLTSs = new ArrayList<MTS<Long, String>>();
        for (CompactState m : cs.getMachines()) {
            pendingCompactStates.add(m);
            pendingLTSs.add(convertLTS(m));
        }
        this.controllableActions = cs.goal.getControllableActions();
        this.goal = cs.goal;

        // goal (marked or blocking)
//        FormulaToMarkedLTS ftm = new FormulaToMarkedLTS();
//
//        Set<LTS<Long,String>> guarantees =
//                Collections.newSetFromMap(new IdentityHashMap<>());
//
//        Set<LTS<Long,String>> assumptions =
//                Collections.newSetFromMap(new IdentityHashMap<>());
//
//        ControllerGoal<String> goal = cs.goal;
//        if (!goal.getGuarantees().isEmpty()) { // GR(1)
//            for(int ai = 0; ai<goal.getAssumptions().size(); ai++){
//                Formula a = goal.getAssumptions().get(ai);
//                LTS<Long,String> formulaLTS = ftm.translate(a); //states that negate an assumption are winning states
//                pendingLTSs.add(formulaLTS);
//                assumptions.add(formulaLTS);
//            }
//            for(int gi = 0; gi<goal.getGuarantees().size(); gi++){
//                Formula g = goal.getGuarantees().get(gi);
//                LTS<Long,String> formulaLTS = ftm.translate(g);
//                ltss.add(formulaLTS);
//                guarantees.add(formulaLTS);
//            }
//        }
    }

    private MTS<Long, String> convertLTS(CompactState m) {
        return AutomataToMTSConverter.getInstance().convert(m);
    }

    /**
     ** Metodo iterativo principal
     **/
    public void compositionalSynthesis() {

        CompositionHeuristic heuristic = new CompositionHeuristic();
        int BATCH_SIZE = 2; // TODO: reemplazar por alguna heurística más adelante

        while (pendingLTSs.size() > 1) {
            iterationCounter++;
            System.out.println("--- Iteración " + iterationCounter + " ---");

            // 1. Usar la heurística para obtener los X mejores CompactStates
            List<CompactState> toCompose = heuristic.selectBestCandidates(pendingCompactStates, BATCH_SIZE); // TODO: reemplazar por alguna heurística más adelante

            // 1. Alfabeto de la subplanta actual (el grupo elegido)
            Set<String> subplantAlphabet = toCompose.stream()
                    .flatMap(m -> Arrays.stream(m.getAlphabet()))
                    .collect(Collectors.toSet());
            pendingCompactStates.removeAll(toCompose); // Removerlos de las listas de pendientes

            // 2. Alfabeto de todo el resto de las maquinas
            Set<String> restAlphabet = pendingCompactStates.stream()
                    .flatMap(m -> Arrays.stream(m.getAlphabet()))
                    .collect(Collectors.toSet());

            // 3. Alfabeto ESTRICTAMENTE local
            // (Acciones que están en la subplanta y NO en el resto)
            Set<String> strictlyLocalAlphabet = new HashSet<>(subplantAlphabet);
            strictlyLocalAlphabet.removeAll(restAlphabet);

            // 2. Project formula for the subplant
            // 3. Llamada al Adaptador de Goal
            try {
                // Esta llamada proyecta las fórmulas y ajusta las acciones controlables
                // basándose solo en las máquinas 'pairToCompose'

//              // Adaptamos el objetivo usando el alfabeto estrictamente local
                ControllerGoal<String> adaptedGoal = GoalAdapter.adaptGoal(
                    toCompose,
                    this.goal,
                    this.controllableActions,
                    strictlyLocalAlphabet
                );

                System.out.println("Goal adaptado para la iteración " + iterationCounter);
                System.out.println("Acciones controlables actuales: " + adaptedGoal.getControllableActions());



            } catch (CloneNotSupportedException e) {
                System.err.println("Error al clonar el objetivo: " + e.getMessage());
            }

            // 2. Construir la planta simbólica solo para estos dos
//            List<LTS<Long, String>> pair = Arrays.asList(ltsA, ltsB);
//            SymbolicPlantMonolithic stepPlant = new SymbolicPlantMonolithic(pair, new HashSet<>(), new HashSet<>());
//
//            // 3. Componer transiciones
//            BDD stepTrans = stepPlant.composeParallelTransitions();
//
//
//            // 4. Calcular estados ganadores para este sub-problema
//            BDD winners = calculateWinningStates(stepPlant, stepTrans);
//
//            // Guardamos el resultado en nuestra estructura aparte
//            winningStatesLog.put(iterationCounter, winners.id());
//
//            // 5. [OPCIONAL] Convertir el resultado de vuelta a un LTS simplificado
//            // para la siguiente iteración (esto es lo que mantiene el proceso escalable)
//            LTS<Long, String> simplifiedLTS = extractSimplifiedLTS(stepPlant, stepTrans, winners);
//            pendingLTSs.add(simplifiedLTS);
//
//            // Limpieza de BDDs temporales
//            stepTrans.free();
        }
    }

    private BDD calculateWinningStates(SymbolicPlant plant, BDD trans) {
        // Aquí llamarías a tu RealizabilityChecker o algoritmo de punto fijo
        // Por ahora, devolvemos un placeholder:
        return plant.getFactory().one();
    }

    private LTS<Long, String> extractSimplifiedLTS(SymbolicPlant plant, BDD trans, BDD winners) {
        // Aquí usarías el método getLTSFromTransBDD que optimizamos antes,
        // pero filtrando solo por los 'winners'
        return null; // Placeholder
    }
}