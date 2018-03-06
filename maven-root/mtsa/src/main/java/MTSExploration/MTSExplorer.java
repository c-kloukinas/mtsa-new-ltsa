package MTSExploration;

import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.World.World;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.lts.EmptyLTSOuput;
import org.apache.commons.lang.ArrayUtils;


import java.util.HashSet;
import java.util.Set;

public class MTSExplorer {

    private World world;
    private MTSKnowledge knowledge;
    private MTSModel model;
    private ExplorationStrategy strategy;
    private GRControllerGoal<String> goal;
    private String lastExecutedAction;
    private Long[] lastVisitedStates;


    //private ArrayList<Integer> traceStatesCurrentStrategy;

    //region Constructor
    public MTSExplorer(World world, MTSKnowledge knowledge, GRControllerGoal<String> goal, MTSModel model, ExplorationStrategy strategy)
    {
        this.goal = goal;
        this.world = world;
        this.knowledge = knowledge;
        this.model = model;
        this.strategy = strategy;
        this.refineKnowledge();
        this.lastVisitedStates = knowledge.getCurrentStates();
        this.lastExecutedAction = "";
    }


    //Getters
    public MTSImpl[] getKnowledgeMachines()
    {
        return this.knowledge.getMachines();
    }


    public String[] getKnowledgeNames()
    {
        return this.knowledge.getNames();
    }

    public Set<String> getAvailableActions() { return this.world.getAvailableActions();}

    public String solveMTSControlProblemFromInitialState()
    {
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();

        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();

        return synthesizer.synthesizeGR(knowledgeComposition, this.goal.copy(), new EmptyLTSOuput());
    }

    public String solveMTSControlProblemFromCurrentState()
    {
        MTS<Long, String> knowledgeComposition = this.knowledge.compose();

        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();

        return synthesizer.synthesizeGR(knowledgeComposition, this.goal.copy(), new EmptyLTSOuput());
    }
    /*
    public String getMTSControlProblemAnswer()
    {
        MTS<Long, String> knowledgeComposition = this.knowledge.compose();

        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();

        String answer = synthesizer.synthesizeGR(knowledgeComposition, this.goal.copy(), new EmptyLTSOuput());
        if(answer.equals("NONE"))
        {
            MTS<Long, String> resetComposition = this.knowledge.composeFromInitialState();
            String resetAnswer = synthesizer.synthesizeGR(resetComposition, this.goal.copy(), new EmptyLTSOuput());
            if(!resetAnswer.equals("NONE"))
                return "RESET";

        }
        return answer;
    }
    */
    public void reset()
    {
        this.knowledge.reset();
        this.model.reset();
        this.world.reset();
    }

    //Exploration


    //PROBANDO VERSION PSEUDOCODIGO
    public void explore()
    {
        Set<String> chosenControllableActions = this.strategy.chooseControllableActions();

        String executedAction = this.world.chooseAndExecuteAction(chosenControllableActions);

        refineKnowledge(executedAction);

        this.lastExecutedAction = executedAction;
        this.lastVisitedStates = knowledge.getCurrentStates();
    }

    /*
    public void explore()
    {
        Set<String> availableActions = this.world.getAvailableActions();

        Set<String> availableControllableActions = new HashSet<>(availableActions);
        availableControllableActions.retainAll(this.goal.getControllableActions());

        Set<String> availableUncontrollableActions = new HashSet<>(availableActions);
        availableUncontrollableActions.removeAll(this.goal.getControllableActions());

        Set<String> chosenControllableActions = this.strategy.chooseControllableActions();
        String action = this.world.chooseAction(chosenControllableActions, availableUncontrollableActions);

        execute(action);

        refineKnowledge();

        this.lastExecutedAction = action;
        this.lastVisitedStates = knowledge.getCurrentStates();
    }
    */
    /**
     * Chooses an action, executes it and updates the MTSKnowledge
     */
    //TODO revisar este if feo para ver si lo puedo hacer mas lindo
    /*
    public void explore()
    {
        String action;

        Set<String> availableActions = this.world.getAvailableActions();

        Set<String> availableControllableActions = new HashSet<>(availableActions);
        availableControllableActions.retainAll(goal.getControllableActions());

        Set<String> availableUncontrollableActions = new HashSet<>(availableActions);
        availableUncontrollableActions.removeAll(goal.getControllableActions());

        boolean isControllersTurn = controllersTurn(availableControllableActions, availableUncontrollableActions);

        if(isControllersTurn)
            action = chooseControllableAction(availableControllableActions);
        else
            action = chooseUncontrollableAction(availableUncontrollableActions);
        execute(action);
        updateKnowledgeWithCurrentStateActions();
        this.lastExecutedAction = action;
        this.lastVisitedStates = knowledge.getCurrentStates();
    }
    */

    /**
     * Explores given a specified action. This method is used for manual exploration.
     */
    /*
    public void explore(String action)
    {
        execute(action);
        refineKnowledge();
        this.lastExecutedAction = action;
        this.lastVisitedStates = knowledge.getCurrentStates();
    }
    */

    public void explore(String action)
    {
        world.execute(action);
        refineKnowledge(action);
        this.lastExecutedAction = action;
        this.lastVisitedStates = knowledge.getCurrentStates();
    }

    /*
    public boolean controllersTurn(Set<String> availableControllableActions, Set<String>
            availableUncontrollableActions)
    {
        if(!availableControllableActions.isEmpty() && !availableUncontrollableActions.isEmpty())
            return world.controllersTurn();
        else if (!availableControllableActions.isEmpty())
            return true;
        else if (!availableUncontrollableActions.isEmpty())
            return false;
        else
            throw new UnsupportedOperationException("No available actions for execution");
    }
*/
    /*
    public String chooseControllableAction(Set<String> availableActions)
    {
        return this.strategy.chooseAction(availableActions);
    }

    public String chooseUncontrollableAction(Set<String> availableActions)
    {
        return world.chooseUncontrollableAction(availableActions);
    }
    */
    //I'm assuming that if the action is in the machine's alphabet, then it must be available to execute
    //as we have obtained this action from the enabled actions in the world
    /*
    public void execute(String action)
    {
        for(int i = 0; i < knowledge.getMachines().length; i++)
        {
            //TODO: o pregunto en ambas si esta en el alfabeto o en ambas lo incluyo en el metodo
            world.execute(action, i);
            if(model.inAlphabet(action, i))
            {
                model.execute(action, i);
                BinaryRelation<String, Long> maybeTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.MAYBE);
                BinaryRelation<String, Long> requiredTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.REQUIRED);
                Long worldState = this.world.getCurrentState(i);
                knowledge.execute(action, i, worldState, maybeTransitions, requiredTransitions);
            }
        }
    }
    */

    //The new method now doesn't execute the action in the world, as it has already been executed
    public void execute(String action)
    {
        for(int i = 0; i < knowledge.getMachines().length; i++)
        {
            //TODO: o pregunto en ambas si esta en el alfabeto o en ambas lo incluyo en el metodo
            if(model.inAlphabet(action, i))
            {
                model.execute(action, i);
                BinaryRelation<String, Long> maybeTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.MAYBE);
                BinaryRelation<String, Long> requiredTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.REQUIRED);
                Long worldState = this.world.getCurrentState(i);
                knowledge.execute(action, i, worldState, maybeTransitions, requiredTransitions);
            }
        }
    }

    //TODO: renombrar este metodo si es que sobrevive
    public void refineKnowledge()
    {
        //MTSKnowledge and world have the same number of machines
        for(int i = 0; i < knowledge.getMachines().length; i++)
        {
            knowledge.updateCurrentStateActions(i, world.getAvailableActions(i));
        }
    }

    public void refineKnowledge(String chosenAction)
    {
        execute(chosenAction);
        for(int i = 0; i < knowledge.getMachines().length; i++)
        {
            knowledge.updateCurrentStateActions(i, world.getAvailableActions(i));
        }
    }

    //Methods for ui
    /**
     * Updates all machines with the world actions (MTSKnowledge should have the new states created)
     */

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

    public void removeUnreachableStates()
    {
        this.knowledge.removeUnreachableStates();
    }

    public String getLastExecutedAction()
    {
        return lastExecutedAction;
    }

    public Long[] getLastVisitedStates()
    {
        return lastVisitedStates;
    }



}
