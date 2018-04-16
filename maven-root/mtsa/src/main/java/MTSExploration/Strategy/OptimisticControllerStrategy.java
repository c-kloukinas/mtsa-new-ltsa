package MTSExploration.Strategy;

import MTSExploration.ExplorerSynthesis;
import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.ExplorerControllerSynthesizer;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.EmptyLTSOuput;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class OptimisticControllerStrategy extends ExplorationStrategy{

    private MTSKnowledge knowledge;
    private GRControllerGoal<String> goal;

    public OptimisticControllerStrategy(MTSKnowledge knowledge, GRControllerGoal<String> goal) {
        this.knowledge = knowledge;
        this.goal = goal;
    }

    public Set<String> getControllerActions(ArrayList<String> currentTrace) {
        MTS<Long, String> composedMTS = this.knowledge.composeFromInitialState();
        ExplorerSynthesis synthesizer = new ExplorerSynthesis();
        Set<String> actions = synthesizer.getControllerActions(composedMTS, this.goal.copy(), currentTrace);
        return actions;
    }

    public Set<String> chooseControllableActions(Set<String> availableControllableActions, ArrayList<String> currentTrace) {

        Set<String> chosenActions = new HashSet<>(getControllerActions(currentTrace));
        chosenActions.removeIf(action -> !goal.getControllableActions().contains(action));
        return chosenActions;
    }


}
