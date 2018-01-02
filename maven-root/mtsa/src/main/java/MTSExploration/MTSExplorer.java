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


import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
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
        //this.traceStatesCurrentStrategy = new ArrayList<>();
        this.updateKnowledgeWithCurrentStateActions();
        this.lastVisitedStates = knowledge.getCurrentStates();
    }


    //Getters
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


    //MTS problem
    public String getMTSControlProblemAnswer()
    {
        MTS<Long, String> composedMTS = this.knowledge.compose();
        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();
        return synthesizer.synthesizeGR(composedMTS, this.goal.copy(), new EmptyLTSOuput());
    }

    public void reset()
    {
        this.knowledge.reset();
        this.model.reset();
    }

    //Exploration

    /**
     * Chooses an action, executes it and updates the MTSKnowledge
     */
    //TODO revisar este if feo para ver si lo puedo hacer mas lindo
    public void explore()
    {
        String action;

        Set<String> availableActions = this.world.getAvailableActions();

        Set<String> availableControllableActions = new HashSet<>();
        availableControllableActions.addAll(availableActions);
        availableControllableActions.retainAll(goal.getControllableActions());

        Set<String> availableUncontrollableActions = new HashSet<>();
        availableUncontrollableActions.addAll(availableActions);
        availableUncontrollableActions.removeAll(goal.getControllableActions());

        //There are both controllable and uncontrollable available actions
        if(!availableControllableActions.isEmpty() && !availableUncontrollableActions.isEmpty())
        {
            if(world.controllersTurn())
            {
                action = chooseControllableAction(availableActions);
                world.execute(action);
            }
            else
            {
                action = chooseUncontrollableAction(availableActions);
                world.execute(action);
            }
        }
        else if(!availableControllableActions.isEmpty()) //There are only controllable available actions
        {
            action = chooseControllableAction(availableActions);
            world.execute(action);
        }
        else if(!availableUncontrollableActions.isEmpty()) //There are only uncontrollable available actions
        {
            action = chooseUncontrollableAction(availableActions);
            world.execute(action);
        }
        else
            throw new UnsupportedOperationException("No available actions for execution");
        this.execute(action);
        this.updateKnowledgeWithCurrentStateActions();
        this.lastExecutedAction = action;
        this.lastVisitedStates = knowledge.getCurrentStates();
    }


    public String chooseControllableAction(Set<String> availableActions)
    {
        //First, get the actions that the optimistic controller can execute from the current state
        HashSet<String> controllerActions = this.strategy.getControllerAvailableActions();

        controllerActions.retainAll(availableActions);

        ArrayList<String> availableControllableActions = new ArrayList<>();
        //TODO review this. why wouldn't there be controller actions available?
        //If there are controller actions available, then we keep those. Otherwise we consider all available actions
        if(controllerActions.isEmpty())
            availableControllableActions.addAll(availableActions);
        else
            availableControllableActions.addAll(controllerActions);
        //Checks that the actions are controllable
        availableControllableActions.retainAll(goal.getControllableActions());

        Set<String> executedActions = this.knowledge.getExecutedActionsFromCurrentState();

        ArrayList<String> notYetExecuted = new ArrayList<>();
        notYetExecuted.addAll(availableControllableActions);
        notYetExecuted.removeAll(executedActions);
        Random random = new Random();
        //If there is an available action that hasn't been executed before, choose that one. If not, choose the first available one
        if(!notYetExecuted.isEmpty())
            return notYetExecuted.get(random.nextInt(notYetExecuted.size()));
        else
            return availableControllableActions.get(random.nextInt(availableControllableActions.size()));

    }

    public String chooseUncontrollableAction(Set<String> availableActions)
    {
        return world.chooseUncontrollableAction(availableActions);
    }

    //I'm assuming that if the action is in the machine's alphabet, then it must be available to execute
    //as we have obtained this action from the enabled actions in the world
    public void execute(String action)
    {
        for(int i = 0; i < knowledge.getMachines().length; i++)
        {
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

    public void updateKnowledgeWithCurrentStateActions()
    {
        //MTSKnowledge and world have the same number of machines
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
