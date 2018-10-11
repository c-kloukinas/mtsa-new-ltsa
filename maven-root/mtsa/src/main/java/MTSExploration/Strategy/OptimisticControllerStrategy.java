package MTSExploration.Strategy;

import MTSExploration.ExplorerSynthesis;
import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.MTSControlProblemForExploration;
import MTSExploration.MTSExplorer;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.EmptyLTSOuput;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class OptimisticControllerStrategy extends ExplorationStrategy{

    private MTSKnowledge knowledge;
    private GRControllerGoal<String> goal;

    public OptimisticControllerStrategy(MTSKnowledge knowledge, GRControllerGoal<String> goal) {
        this.knowledge = knowledge;
        this.goal = goal;
    }

    public Set<String> chooseControllableActions(MTSExplorer explorer) {

        Set<String> chosenActions = new HashSet<>(getControllerActions(explorer.getCurrentTrace()));
        chosenActions.retainAll(goal.getControllableActions());
        return chosenActions;
    }


    private Set<String> getControllerActions(List<String> currentTrace) {
        MTS<Long, String> composedMTS = this.knowledge.composeFromInitialState();
        ExplorerSynthesis synthesizer = new ExplorerSynthesis();
        //MTSControlProblemForExploration synthesizer = new MTSControlProblemForExploration();
        return synthesizer.getControllerActions(composedMTS, this.goal.copy(), currentTrace);
    }

}
