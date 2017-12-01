package MTSExploration;

import MTSExploration.Knowledge.Knowledge;
import MTSExploration.World.World;
import MTSSynthesis.controller.model.gr.GRControllerGoal;

public class Explorer {

    private World world;
    private Knowledge knowledge;

    private GRControllerGoal<String> goal;
    //private ArrayList<String> traceLastActions, traceLastStates;
    //private StrategyManager strategyManager;
    //private ArrayList<Integer> traceStatesCurrentStrategy;

    //region Constructor
    public Explorer(World world, Knowledge knowledge, GRControllerGoal<String> goal/*, StrategyManager strategyManager*/)
    {
        this.goal = goal;
        this.world = world;
        this.knowledge = knowledge;
        //this.traceLastStates = new ArrayList<>();
        //this.traceLastActions = new ArrayList<>();
        //this.strategyManager = strategyManager;
        //this.traceStatesCurrentStrategy = new ArrayList<>();
        this.updateKnowledgeWithCurrentStateActions();
    }

    public void updateKnowledgeWithCurrentStateActions()
    {
        //knowledge and world have the same number of machines
        for(int i = 0; i < knowledge.size(); i++)
        {
            knowledge.updateCurrentStateActions(i, world.getAvailableActions(i));
        }
    }

    public void execute()
    {
        if(world.controllersTurn())
        {
            String action = chooseAction();
            world.executeControllable(action);
            knowledge.execute(action);
        }
    }

    public String chooseAction()
    {
        return "";
    }
}
