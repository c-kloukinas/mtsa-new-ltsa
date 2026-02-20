package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;

import java.util.*;
import java.util.stream.Collectors;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.controller.model.ControllerGoal;
import ltsa.lts.CompactState; // Asumiendo el paquete de LTSA
import MTSSynthesis.ar.dc.uba.model.condition.Formula;
// Importar tus clases de Goal, Formula y Fluent

public class GoalAdapter {

    /**
     * Adapta un ControllerGoal para un conjunto de máquinas (LTSs),
     * proyectando fórmulas y ajustando acciones controlables al alfabeto combinado.
     */
    public static ControllerGoal<String> adaptGoal(
            Collection<CompactState> machines,
            ControllerGoal<String> goal,
            Set<String> controllableLabels,
            Set<String> localAlphabet) throws CloneNotSupportedException {

        // Clonamos para no modificar el objetivo original
        ControllerGoal<String> resultGoal = (ControllerGoal<String>) goal.clone();

        // 1. Unificar el alfabeto de todas las máquinas
        Set<String> combinedAlphabet = machines.stream()
                .flatMap(m -> Arrays.stream(m.getAlphabet()))
                .collect(Collectors.toSet());

        // 2. Ajustar acciones controlables
        // Las nuevas controlables son las originales + las que son externas al localAlphabet 
        // pero existen en la composición actual.
        Set<String> adjustedControllable = new HashSet<>(controllableLabels);
        Set<String> nonLocalAlphabet = new HashSet<>(combinedAlphabet);
        nonLocalAlphabet.removeAll(localAlphabet);

        adjustedControllable.addAll(nonLocalAlphabet);
        adjustedControllable.retainAll(combinedAlphabet);
        resultGoal.setControllableActions(adjustedControllable);

        // 3. Adaptar fórmulas y recolectar fluentes proyectados
        Set<Fluent> adaptedFluents = new HashSet<>();
        resultGoal.setAssumptions(
                projectFormulaList(goal.getAssumptions(), combinedAlphabet, adaptedFluents)
        );

        resultGoal.setGuarantees(
                projectFormulaList(goal.getGuarantees(), combinedAlphabet, adaptedFluents)
        );

        // 4. Limpieza exhaustiva de fluentes
        // Un fluente solo tiene sentido si sus acciones de inicio/fin existen en el alfabeto actual
        for (Fluent fluent : adaptedFluents) {
            cleanFluentActions(fluent, combinedAlphabet);
        }

        resultGoal.setFluents(adaptedFluents);

        return resultGoal;
    }

    private static List<MTSSynthesis.ar.dc.uba.model.condition.Formula> projectFormulaList(
            List<Formula> originalFormulas,
            Set<String> alphabet,
            Set<Fluent> fluentsTracker) {

        List<Formula> projected = new ArrayList<>();
        for (Formula f : originalFormulas) {
            // Aquí llamas a tu lógica de proyección simbólica o sintáctica
            Formula p = projectFormulaAndFluents(f, alphabet, fluentsTracker);
            if (p != null) projected.add(p);
        }
        return projected;
    }

    private static void cleanFluentActions(Fluent fluent, Set<String> alphabet) {
        fluent.getInitiatingActions().removeIf(a -> !alphabet.contains(a.toString()));
        fluent.getTerminatingActions().removeIf(a -> !alphabet.contains(a.toString()));
    }

    // Método placeholder: deberás implementar la lógica real de cómo 
    // una Formula se reduce dado un set de símbolos (alfabeto).
    private static Formula projectFormulaAndFluents(Formula f, Set<String> alphabet, Set<Fluent> fluents) {
        // Tu implementación actual de proyección va aquí.
        // Debe filtrar los átomos de la fórmula que no están en 'alphabet'.
        return f;
    }
}