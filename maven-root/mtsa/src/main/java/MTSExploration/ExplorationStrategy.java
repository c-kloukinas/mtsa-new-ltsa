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

    //TODO CREO QUE HAY QUE REVISAR EL COMPOSE PORQUE EL ESTADO INICIAL DEL MTS NO DEBE ESTAR BIEN SETEADO (deberia ser el current)
    public HashSet<String> getControllerAvailableActions()
    {
        MTS<Long, String> composedMTS = this.knowledge.compose();
        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();
        HashSet<String> actions = synthesizer.getControllerAvailableActions(composedMTS, this.goal.copy(), new EmptyLTSOuput());
        /*
        Synthesis synthesis = new Synthesis(this.knowledge.cloneForSynthesisFromCurrentState(), this.goal.copy());
        return synthesis.getControllerAvailableActions();
        */
        return actions;
    }
}
