package MTSExploration;

import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.World.World;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.lts.EmptyLTSOuput;
import ltsa.lts.LTSOutput;
import org.apache.commons.lang.ArrayUtils;


import java.util.ArrayList;
import java.util.Set;

public class MTSExplorer {

    private World world;
    private MTSKnowledge knowledge;
    private MTSModel model;
    private ExplorationStrategy strategy;
    private GRControllerGoal<String> goal;
    private ArrayList<String> currentTrace;
    private Long[] lastVisitedStates;


    //private ArrayList<Integer> traceStatesCurrentStrategy;

    //region Constructor
    public MTSExplorer(World world, MTSKnowledge knowledge, GRControllerGoal<String> goal, MTSModel model, ExplorationStrategy strategy) {
        this.goal = goal;
        this.world = world;
        this.knowledge = knowledge;
        this.model = model;
        this.strategy = strategy;
        //refineKnowledge();
        updateAvailableActions();
        this.lastVisitedStates = knowledge.getCurrentStates();
        this.currentTrace = new ArrayList<>();
    }


    //Getters
    public MTSImpl[] getKnowledgeMachines() {
        return this.knowledge.getMachines();
    }

    public String[] getKnowledgeNames() {
        return this.knowledge.getNames();
    }

    public Set<String> getAvailableActions() {
        return this.world.getAvailableActions();
    }


    public String solveMTSControlProblemFromInitialState(LTSOutput output)
    {
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();

        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();

        return synthesizer.synthesizeGR(knowledgeComposition, this.goal.copy(), output, new ArrayList<>());
    }

    public String solveMTSControlProblemFromCurrentState(LTSOutput output)
    {
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();

        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();

        return synthesizer.synthesizeGR(knowledgeComposition, this.goal.copy(), output, currentTrace);
    }

    public String explorationStep(LTSOutput output)
    {
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();

        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();

        MTS<Long, String> mtsForSynthesis = synthesizer.generatePlant(knowledgeComposition, this.goal.copy(), output);

        String answerFromInitialState = synthesizer.solveMTSControlProblemFromInitialState(mtsForSynthesis, this.goal.copy(), output);

        if(answerFromInitialState == "SOME")
        {
            String answerFromCurrentState = synthesizer.solveMTSControlProblemFromCurrentState(mtsForSynthesis, this.goal.copy(), output, this.currentTrace);
            if(answerFromCurrentState == "SOME")
                explore();
            else
            {
                reset();
                output.outln("Reset. Answer from current state is:" + answerFromCurrentState);
            }
        }
       return answerFromInitialState;
    }

    public String manualExplorationStep(LTSOutput output)
    {
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();

        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();

        MTS<Long, String> mtsForSynthesis = synthesizer.generatePlant(knowledgeComposition, this.goal.copy(), output);

        String answerFromInitialState = synthesizer.solveMTSControlProblemFromInitialState(mtsForSynthesis, this.goal.copy(), output);

        if(answerFromInitialState == "SOME")
        {
            String answerFromCurrentState = synthesizer.solveMTSControlProblemFromCurrentState(mtsForSynthesis, this.goal.copy(), output, this.currentTrace);
            if(answerFromCurrentState == "SOME")
                return "EXPLORE";
            else
            {
                reset();
                output.outln("Reset. Answer from current state is:" + answerFromCurrentState);
            }
        }
        return answerFromInitialState;
    }

    public void reset()
    {
        this.knowledge.reset();
        this.model.reset();
        this.world.reset();
        currentTrace.clear();
    }

    //Exploration


    public void explore()
    {
        Set<String> chosenControllableActions = this.strategy.chooseControllableActions(this.world.getAvailableActions(), this.currentTrace);

        String executedAction = this.world.chooseAndExecuteAction(chosenControllableActions);

        refineKnowledge(executedAction);

        this.currentTrace.add(executedAction);
        this.lastVisitedStates = knowledge.getCurrentStates();
    }



    /**
     * Explores given a specified action. This method is used for manual exploration.
     */
    public void explore(String action)
    {
        world.execute(action);
        refineKnowledge(action);
        this.currentTrace.add(action);
        this.lastVisitedStates = knowledge.getCurrentStates();
    }

    //The new method now doesn't execute the action in the world, as it has already been executed
    public void execute(String action)
    {
        for(int i = 0; i < knowledge.getMachines().length; i++)
        {
            if(model.inAlphabet(action, i))
            {
                //If the action is not in the model's alphabet, it shouldn't be in the knowledge's alphabet
                model.execute(action, i);
                BinaryRelation<String, Long> maybeTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.MAYBE);
                BinaryRelation<String, Long> requiredTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.REQUIRED);
                Long worldState = this.world.getCurrentState(i);
                knowledge.execute(action, i, worldState, maybeTransitions, requiredTransitions);
            }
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

    public void updateAvailableActions()
    {
        for(int i = 0; i < knowledge.getMachines().length; i++)
        {
            knowledge.updateCurrentStateActions(i, world.getAvailableActions(i));
        }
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

    public void removeUnreachableStates()
    {
        this.knowledge.removeUnreachableStates();
    }

    public String getLastExecutedAction()
    {
        if(currentTrace.isEmpty())
            return "";
        else
            return currentTrace.get(currentTrace.size()-1);
    }

    public Long[] getLastVisitedStates()
    {
        return lastVisitedStates;
    }



}
