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

    private GRControllerGoal<String> goal;

    public OptimisticControllerStrategy(GRControllerGoal<String> goal) {
        this.goal = goal;
    }

    public Set<String> chooseControllableActions(MTSExplorer explorer) {

        MTSControlProblemForExploration synthesizer = explorer.getSynthesizer();
        Set<String> chosenActions = new HashSet<>(synthesizer.getControllerActions());
        chosenActions.retainAll(goal.getControllableActions());
        return chosenActions;
    }

}
