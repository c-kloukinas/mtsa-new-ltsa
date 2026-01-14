package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolicCompositional;

import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.Utils;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.RealizabilityChecker;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import net.sf.javabdd.BDD;

import java.io.FileWriter;
import java.util.*;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CompositionalSynthesis {


    public void synthesise(CompositeState compositeState){
        ControllerGoal<String> goal = compositeState.goal;
        ControllerGoal<String> originalGoal = null;
        try {
            originalGoal = (ControllerGoal<String>) goal.clone();
        } catch (CloneNotSupportedException e) {
            throw new RuntimeException(e);
        }

        Set<String> controllableLabels = originalGoal.getControllableActions();
        assertFalse("Not correct goal", Utils.checkCorrectGoal(goal));

        Vector<CompactState> machines = new Vector<>(compositeState.getMachines());
        Vector<CompactState> originalMachines = new Vector<>(compositeState.getMachines());

        if (machines.size() == 1) {
            SymbolicPlant sp = new SymbolicPlant(compositeState);
            sp.composeParallelTransitions();
            Set<String> controllableActions = new HashSet<>();
            controllableActions.addAll(goal.getControllableActions());
            Set<String> uncontrollableActions = new HashSet<>(sp.getAllActions());
            uncontrollableActions.removeAll(controllableActions);
            int[] nextVars = sp.getNextStateVars();
            // Prepare justice sets for system and environment
            List<BDD> Ji_sys = sp.getJi_sys();    // list of BDDs
            List<BDD> Ji_env = sp.getJi_env();
            // retornar la solución a plant
            RealizabilityChecker checker = new RealizabilityChecker(
                    sp.getFactory(),
                    controllableActions,
                    nextVars,
                    Ji_sys,
                    Ji_env,
                    sp
            );
            if(checker.checkRealizability(sp.getInitialStates())){

            }
            return;
        }

        Vector<CompactState> controlled = new Vector<>();
        HashSet<String> totalAlphabet = new HashSet<>();
        machines.forEach(machine -> {
            totalAlphabet.addAll(machine.getAlphabetV());
        });

        Map<Integer, Pair<Vector<CompactState>, Vector<CompactState>>>
                machinesAtEachIteration = new HashMap<>();

        int k=0;
        int originalNumberOfMachines = originalMachines.size();
        while(true){}
    }
}
