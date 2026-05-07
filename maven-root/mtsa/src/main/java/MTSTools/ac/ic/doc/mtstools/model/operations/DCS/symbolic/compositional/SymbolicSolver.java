package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional;

import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.util.FormulaToMarkedLTS;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.CustomSymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlantMonolithic;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.RealizabilityChecker;
import net.sf.javabdd.BDD;
import net.sf.javabdd.BDDFactory;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class SymbolicSolver {

    public class SymbolicResult {
        public final boolean realizable;
        public final BDD winningStates; // El BDD 'Z'
        public final SymbolicPlantMonolithic plant;
        public final RealizabilityChecker checker;

        public SymbolicResult(boolean realizable, BDD winningStates, SymbolicPlantMonolithic plant, RealizabilityChecker checker) {
            this.realizable = realizable;
            this.winningStates = winningStates;
            this.plant = plant;
            this.checker = checker;
        }
    }

    private final BDDFactory factory;

    public SymbolicSolver(BDDFactory factory) {
        this.factory = factory;
    }

    /**
     * Resuelve el juego de control para una subplanta específica.
     * @return El BDD 'Z' de los estados ganadores.
     */
    public BDD solveSubproblem(CustomSymbolicPlant subPlant, ControllerGoal<String> adaptedGoal, BDD winningRegion) {

        if(winningRegion == null) {
            winningRegion = factory.one();
        }
        // 1. Configurar el RealizabilityChecker con los datos de la subPlanta
        RealizabilityChecker checker = new RealizabilityChecker(
                factory,
                adaptedGoal.getControllableActions(),
                subPlant.getNextStateVars(),
                subPlant.getJi_sys(),
                subPlant.getJi_env(),
                subPlant, winningRegion
        );

        // 2. Calcular estados ganadores (Punto fijo)
        // Usamos el estado inicial de la subplanta
        boolean realizable = checker.checkRealizability(subPlant.getInitial());

        System.out.println("Sub-resultado: " + (realizable ? "REALIZABLE" : "UNREALIZABLE"));

        // 3. Retornar el BDD de estados ganadores (Z)
        // Este BDD es compatible globalmente gracias al Manager
        return checker.getZ();
//        return factory.one();
    }

    private List<Long> getInitialStatesList(List<LTS<Long, String>> ltss) {
        return ltss.stream().map(LTS::getInitialState).collect(Collectors.toList());
    }
}

