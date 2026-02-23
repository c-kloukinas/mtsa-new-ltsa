package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;

import java.util.*;
import java.util.stream.Collectors;

import MTSSynthesis.ar.dc.uba.model.condition.*;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.Utils;
import ltsa.lts.CompactState; // Asumiendo el paquete de LTSA

import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.FormulaUtils.*;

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

    private static Formula projectFormulaAndFluents(Formula formula,
                                                    Set<String> alphabet,
                                                    Set<Fluent> adaptedFluents) {

        if (isAndFormula(formula)) {
            Formula left = projectFormulaAndFluents(((AndFormula) formula).getLeftFormula(), alphabet, adaptedFluents);
            Formula right = projectFormulaAndFluents(((AndFormula) formula).getRightFormula(), alphabet, adaptedFluents);
            return new AndFormula(left, right);

        } else if (isOrFormula(formula)) {
            Formula left = projectFormulaAndFluents(((OrFormula) formula).getLeftFormula(), alphabet, adaptedFluents);
            Formula right = projectFormulaAndFluents(((OrFormula) formula).getRightFormula(), alphabet, adaptedFluents);
            return new OrFormula(left, right);

        } else if (isNotFormula(formula)) {
            // Para el NOT, proyectamos el contenido. Si el contenido se reduce, el NOT se mantiene sobre esa reducción.
            Formula internal = projectFormulaAndFluents(((NotFormula) formula).getFormula(), alphabet, adaptedFluents);
            return new NotFormula(internal);

        } else if (isFluentPropositionalVariable(formula)) {
            Fluent atomicFluent = ((FluentPropositionalVariable) formula).getFluent();

            // 1. Obtener acciones de inicio y fin como Strings (asumiendo que Utils.symbolToString existe)
            Set<String> initiatingActionsStr = Utils.symbolToString(atomicFluent.getInitiatingActions());
            Set<String> terminatingActionsStr = Utils.symbolToString(atomicFluent.getTerminatingActions());

            // 2. Verificar si el fluente es relevante para el alfabeto actual
            // Siguiendo tu referencia: si ninguna acción de inicio está en el alfabeto, devolvemos TRUE
            boolean hasInitiatingAction = initiatingActionsStr.stream().anyMatch(alphabet::contains);

            if (!hasInitiatingAction) {
                return Formula.TRUE_FORMULA;
            }

            // 3. Filtrar las acciones de fin para que solo queden las que pertenecen a la subplanta actual
            Set<String> filteredTerminating = terminatingActionsStr.stream()
                    .filter(alphabet::contains)
                    .collect(Collectors.toSet());

            // 4. Crear el nuevo fluente adaptado
            // Usamos solo las acciones de inicio que están presentes y las de fin filtradas
            Set<String> filteredInitiating = initiatingActionsStr.stream()
                    .filter(alphabet::contains)
                    .collect(Collectors.toSet());

            Fluent adaptedFluent = new FluentImpl(
                    atomicFluent.getName(),
                    Utils.stringToSymbol(filteredInitiating),
                    Utils.stringToSymbol(filteredTerminating),
                    atomicFluent.getInitialValue()
            );

            adaptedFluents.add(adaptedFluent);
            return new FluentPropositionalVariable(adaptedFluent);

        } else {
            // Caso base para constantes (TRUE/FALSE) u otras fórmulas no contempladas
            return formula;
        }
    }
}