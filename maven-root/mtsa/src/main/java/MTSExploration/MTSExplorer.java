package MTSExploration;

import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.World.World;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.lts.EmptyLTSOuput;
import org.apache.commons.lang.ArrayUtils;

public class MTSExplorer {

    private World world;
    private MTSKnowledge knowledge;
    private MTSModel model;

    private GRControllerGoal<String> goal;
    //private ArrayList<String> traceLastActions, traceLastStates;
    //private StrategyManager strategyManager;
    //private ArrayList<Integer> traceStatesCurrentStrategy;

    //region Constructor
    public MTSExplorer(World world, MTSKnowledge knowledge, GRControllerGoal<String> goal, MTSModel model/*, StrategyManager strategyManager*/)
    {
        this.goal = goal;
        this.world = world;
        this.knowledge = knowledge;
        this.model = model;
        //this.traceLastStates = new ArrayList<>();
        //this.traceLastActions = new ArrayList<>();
        //this.strategyManager = strategyManager;
        //this.traceStatesCurrentStrategy = new ArrayList<>();
        this.updateKnowledgeWithCurrentStateActions();
    }

    /**
     * Updates all machines with the world actions (MTSKnowledge should have the new states created)
     */
    public void updateKnowledgeWithCurrentStateActions()
    {
        //MTSKnowledge and world have the same number of machines
        for(int i = 0; i < knowledge.size(); i++)
        {
            knowledge.updateCurrentStateActions(i, world.getAvailableActions(i));
        }
    }

    /**
     * Chooses an action, executes it and updates the MTSKnowledge
     */
    public void explore()
    {
        String action;
        if(world.controllersTurn())
        {
            action = chooseAction();
            world.executeControllable(action);
        }
        else
            action = world.executeUncontrollable();

        this.execute(action);
    }

    //I'm assuming that if the action is in the machine's alphabet, then it must be available to execute
    //as we have obtained this action from the enabled actions in the world
    public void execute(String action)
    {
        for(int i = 0; i < knowledge.size(); i++)
        {
            if(model.inAlphabet(action, i))
            {
                BinaryRelation<String, Long> transitions = model.execute(action, i);
                knowledge.execute(action, i, transitions);
            }
        }
    }

    public String chooseAction()
    {
        return "";
    }

    /**
     * Used to print out the current states of all machines
     * @return
     */
    public int[] getCurrentStateNumbers()
    {
        Long[] allStates = (Long[]) ArrayUtils.addAll(this.world.getCurrentStates(), this.knowledge.getCurrentStates());
        int[] res = new int[allStates.length];
        for (int i = 0; i < res.length; i++)
        {
            res[i] = allStates[i].intValue();
        }
        return res;
    }

    public String getMTSControlProblemAnswer()
    {
        MTS<Long, String> composedMTS = this.knowledge.compose();
        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();
        return synthesizer.synthesizeGR(composedMTS, this.goal, new EmptyLTSOuput());
    }

    public MTSImpl[] getKnowledgeMachines()
    {
        return this.knowledge.getMachines();
    }

    public LTSImpl[] getWorldMachines()
    {
        return this.world.getMachines();
    }

    public String[] getWorldNames()
    {
        return this.world.getNames();
    }

    public String[] getKnowledgeNames()
    {
        return this.knowledge.getNames();
    }

    public void removeUnreachableStates()
    {
        this.knowledge.removeUnreachableStates();
        this.world.removeUnreachableStates();
    }

    public void reset()
    {

    }
}
