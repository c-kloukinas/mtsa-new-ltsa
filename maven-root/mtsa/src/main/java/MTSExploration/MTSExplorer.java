package MTSExploration;

import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.World.World;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;

public class MTSExplorer {

    private World world;
    private MTSKnowledge MTSKnowledge;
    private MTSModel model;

    private GRControllerGoal<String> goal;
    //private ArrayList<String> traceLastActions, traceLastStates;
    //private StrategyManager strategyManager;
    //private ArrayList<Integer> traceStatesCurrentStrategy;

    //region Constructor
    public MTSExplorer(World world, MTSKnowledge MTSKnowledge, GRControllerGoal<String> goal, MTSModel model/*, StrategyManager strategyManager*/)
    {
        this.goal = goal;
        this.world = world;
        this.MTSKnowledge = MTSKnowledge;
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
        for(int i = 0; i < MTSKnowledge.size(); i++)
        {
            MTSKnowledge.updateCurrentStateActions(i, world.getAvailableActions(i));
        }
    }

    /**
     * Chooses an action, executes it and updates the MTSKnowledge
     */
    public void explore()
    {
        String action = "";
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
        for(int i = 0; i < MTSKnowledge.size(); i++)
        {
            if(model.inAlphabet(action, i))
            {
                BinaryRelation<String, Long> transitions = model.execute(action, i);
                MTSKnowledge.execute(action, i, transitions);
            }
        }
    }

    public String chooseAction()
    {
        return "";
    }
}
