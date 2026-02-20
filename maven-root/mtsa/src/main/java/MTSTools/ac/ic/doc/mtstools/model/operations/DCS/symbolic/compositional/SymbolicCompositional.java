package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional;

import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.util.FormulaToMarkedLTS;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlantMonolithic;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.lts.CompactState;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import ltsa.lts.CompositeState;
import net.sf.javabdd.BDD;
import java.util.*;

public class SymbolicCompositional {

    private List<LTS<Long, String>> pendingLTSs;
    private final Map<Integer, BDD> winningStatesLog = new HashMap<>();
    private final Set<String> controllableActions;
    private int iterationCounter = 0;

    public SymbolicCompositional(CompositeState cs, Set<String> controllable) {
        // Convertimos los CompactState de LTSA a nuestra interfaz LTS
        this.pendingLTSs = new ArrayList<>();
        for (Object m : cs.getMachines()) {
            pendingLTSs.add(convertLTS((CompactState) m));
        }
        this.controllableActions = controllable;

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

    private LTS<Long, String> convertLTS(CompactState m) {
        return (LTS<Long, String>) AutomataToMTSConverter.getInstance().convert(m);
    }

    /**
     * Método iterativo principal
     */
    public void compositionalSynthesis() {
        while (pendingLTSs.size() > 1) {
            iterationCounter++;
            System.out.println("--- Iteración " + iterationCounter + " ---");

            // 1. Elegir los dos mejores candidatos para componer (puedes mejorar esta heurística)
            LTS<Long, String> ltsA = pendingLTSs.remove(0);
            LTS<Long, String> ltsB = pendingLTSs.remove(0);

            // 4. Project formula for the subplant


            // 2. Construir la planta simbólica solo para estos dos
            List<LTS<Long, String>> pair = Arrays.asList(ltsA, ltsB);
            SymbolicPlantMonolithic stepPlant = new SymbolicPlantMonolithic(pair, new HashSet<>(), new HashSet<>());

            // 3. Componer transiciones
            BDD stepTrans = stepPlant.composeParallelTransitions();


            // 4. Calcular estados ganadores para este sub-problema
            BDD winners = calculateWinningStates(stepPlant, stepTrans);

            // Guardamos el resultado en nuestra estructura aparte
            winningStatesLog.put(iterationCounter, winners.id());

            // 5. [OPCIONAL] Convertir el resultado de vuelta a un LTS simplificado
            // para la siguiente iteración (esto es lo que mantiene el proceso escalable)
            LTS<Long, String> simplifiedLTS = extractSimplifiedLTS(stepPlant, stepTrans, winners);
            pendingLTSs.add(simplifiedLTS);

            // Limpieza de BDDs temporales
            stepTrans.free();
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