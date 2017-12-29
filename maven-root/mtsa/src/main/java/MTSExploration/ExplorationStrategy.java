package MTSExploration;



import MTSExploration.Knowledge.MTSKnowledge;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.EmptyLTSOuput;

import java.util.HashSet;

public class ExplorationStrategy {
    private MTSKnowledge knowledge;
    private GRControllerGoal<String> goal;

    public ExplorationStrategy(MTSKnowledge knowledge, GRControllerGoal<String> goal)
    {
        this.knowledge = knowledge;
        this.goal = goal;
    }

    public HashSet<String> getControllerAvailableActions()
    {
        MTS<Long, String> composedMTS = this.knowledge.compose();
        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();
        HashSet<String> actions = synthesizer.getControllerAvailableActions(composedMTS, this.goal.copy(), new EmptyLTSOuput());
        return actions;
    }
}
