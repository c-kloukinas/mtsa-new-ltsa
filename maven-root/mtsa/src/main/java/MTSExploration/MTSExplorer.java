package MTSExploration;

import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.Strategy.ExplorationStrategy;
import MTSExploration.World.World;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.*;
import ltsa.ui.HPWindow;

import java.util.*;


public class MTSExplorer {

    public static final String ANSI_RED = "\u001B[31m";
    public static final String ANSI_GREEN = "\u001B[32m";
    public static final String ANSI_RESET = "\u001B[0m";

    private World world;
    private MTSKnowledge knowledge;
    private MTSModel model;
    private ExplorationStrategy strategy;
    private GRControllerGoal<String> goal;
    private ArrayList<String> currentTrace;
    private String lastExecutedAction;
    private Set<String> chosenActions;
    private MTSControlProblemForExploration synthesizer;
    private boolean refined;

    private long iterationCount;
    private long lastRefinement;


    public MTSExplorer(World world, MTSKnowledge knowledge, GRControllerGoal<String> goal, MTSModel model, ExplorationStrategy strategy) {
        this.goal = goal;
        this.world = world;
        this.knowledge = knowledge;
        this.model = model;
        this.strategy = strategy;

        this.currentTrace = new ArrayList<>();
        this.lastExecutedAction = "";
        this.chosenActions = new HashSet<>();
        this.synthesizer = new MTSControlProblemForExploration();
        this.refined = true;
        this.iterationCount = 0;
        this.lastRefinement = 0;
    }


    public MTS[] getKnowledgeMachines() {
        return this.knowledge.getMachines();
    }

    public Map<String, Integer> getKnowledgeNames() {
        return this.knowledge.getNames();
    }

    public Set<String> getAvailableActions() {
        return this.world.getAvailableActions();
    }

    public MTSControlProblemForExploration getSynthesizer() {
        return this.synthesizer;
    }


    public MTSControlProblemAnswer explorationStep(LTSOutput output) {
        iterationCount++;
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();
        System.out.println("Number of states in current Knowledge: " + knowledgeComposition.getStates().size());
        //ExplorerSynthesis synthesizer = new ExplorerSynthesis();

        MTSControlProblemAnswer answerFromInitialState = synthesizer.solveMTSControlProblemFromInitialState(knowledgeComposition, this.goal, this.currentTrace, refined, output);
        if (MTSControlProblemAnswer.SOME.equals(answerFromInitialState)) {
            MTSControlProblemAnswer answerFromCurrentState = synthesizer.solveMTSControlProblemFromCurrentState();
            if (MTSControlProblemAnswer.SOME.equals(answerFromCurrentState))
                this.explore();
            else {
                this.reset();
                output.outln("Reset. Answer from current state is: " + answerFromCurrentState);
            }
        }

        return answerFromInitialState;
    }


    //TODO: esta mal que me pasen hp window por parametro?
    public MTSControlProblemAnswer manualExplorationStep(LTSOutput output, HPWindow hpWindow) {
        iterationCount++;
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();
        //ExplorerSynthesis synthesizer = new ExplorerSynthesis();
        MTSControlProblemForExploration synthesizer = new MTSControlProblemForExploration();

        MTSControlProblemAnswer answerFromInitialState = synthesizer.solveMTSControlProblemFromInitialState(knowledgeComposition, this.goal.copy(), this.currentTrace, this.refined, output);

        if (MTSControlProblemAnswer.SOME.equals(answerFromInitialState)) {
            MTSControlProblemAnswer answerFromCurrentState = synthesizer.solveMTSControlProblemFromCurrentState();
            if (MTSControlProblemAnswer.SOME.equals(answerFromCurrentState))
                hpWindow.exploration_selecting_actions_step();
            else {
                this.reset();
                output.outln("Reset. Answer from current state is:" + answerFromCurrentState);
            }
        }
        return answerFromInitialState;
    }

    public void reset() {
        this.knowledge.reset();
        this.model.reset();
        this.world.reset();
        this.currentTrace.clear();
        this.lastExecutedAction = "";
        this.chosenActions = new HashSet<>();
    }

    private void explore() {
        Set<String> chosenControllableActions = this.strategy.chooseControllableActions(this);
        this.chosenActions = chosenControllableActions;
        //Si no se ejecuto ninguna accion entonces tengo un subconjunto de acciones que no estan implementadas
        String executedAction = this.world.chooseAndExecuteAction(chosenControllableActions);

        if(executedAction == null){
            this.refineKnowledge(chosenControllableActions);
            this.lastExecutedAction = "";
        }
        else {
            this.refineKnowledge(executedAction);
            this.currentTrace.add(executedAction);
            this.lastExecutedAction = executedAction;
        }
    }

    /**
     * Explores given a specified action. This method is used for manual exploration.
     */
    public void explore(String action) {
        world.execute(action);
        refineKnowledge(action);
        this.currentTrace.add(action);
        this.chosenActions = new HashSet<>();
        this.chosenActions.add(action);
        this.lastExecutedAction = action;
    }

    /**
     * Executes the specified action in the model to get the corresponding state. It then executes it in knowledge, creating a new state if necessary.
     * If a new state was created, available actions from that state are updated.
     *
     * @param executedAction
     */
    private void refineKnowledge(String executedAction) {
        ArrayList<String> printList = new ArrayList<>();
        boolean learnedSomethingNew = false;
        for (int i = 0; i < knowledge.getMachines().length; i++) {
            if (model.inAlphabet(executedAction, i)) {
                //If the action is not in the model's alphabet, it shouldn't be in the knowledge's alphabet
                model.execute(executedAction, i);
                BinaryRelation<String, Long> maybeTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.MAYBE);
                BinaryRelation<String, Long> requiredTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.REQUIRED);
                Long worldState = this.world.getCurrentState(i);
                boolean isNewAction = knowledge.isNewAction(i, executedAction);
                boolean newStateCreated = knowledge.execute(executedAction, i, worldState, maybeTransitions, requiredTransitions);
                if (newStateCreated)
                {
                    printList.add(ANSI_GREEN + "new" + ANSI_RESET);
                }
                else
                    printList.add("old");

                if(isNewAction || newStateCreated)
                    learnedSomethingNew = true;
            }
            else
                printList.add("old");
        }
        this.refined = learnedSomethingNew;
        if(!this.refined)
            this.synthesizer.executeInController(executedAction);
        else
            this.lastRefinement = this.iterationCount;
        System.out.println("Current states: " + printList);
    }

    //Esto no funciona para mas de una maquina, que una accion no este disponible en la composicion no implica que no este en las maquinas
    private void refineKnowledge(Set<String> notImplementedControllableActions) {
        for(int i = 0; i < knowledge.getMachines().length; i++)
            if(knowledge.deleteActions(i, notImplementedControllableActions, this.goal.getControllableActions()))
                this.refined = true; //If any machine removed an action then i learned something from this step
    }


    public long getCurrentStateNumber(String machineName)
    {
        Long knowledgeState = this.knowledge.getCurrentState(machineName);
        //Si knowledgeState y worldState son los dos distintos de null, la maquina se llama igual.
        // Esto pasa para todas las de safety, entonces solo retorno el del knowledge
        if(knowledgeState != null)
            return knowledgeState;
        else
        {
            Long worldState = this.world.getCurrentState(machineName);
            if(worldState != null)
                return worldState;
            else
                throw new RuntimeException("The machine name" + machineName + "does not correspond to any machine");
        }

    }


    public Set<String> getAvailableControllableActions() {
        Set<String> availableControllableActions = this.world.getAvailableActions();
        availableControllableActions.removeIf(action -> !goal.getControllableActions().contains(action));
        return availableControllableActions;
    }

    public void printExecutedActionAndCurrentState(LTSOutput output, List<String> orderedNames)
    {
        String action;
        if(!this.lastExecutedAction.isEmpty())
            action = chosenActions.toString() + ", " + this.lastExecutedAction;
        else
            action = chosenActions.toString();

        action = String.format("%-40s", action);
        ArrayList<Long> currentStates = new ArrayList<>();
        for(String name : orderedNames)
            currentStates.add(this.getCurrentStateNumber(name));

        output.outln( action + " -> " + currentStates.toString());
    }

    public void finalPrint(LTSOutput output, List<String> orderedNames)
    {
        output.outln("Iteration count: " + iterationCount);
        output.outln("Last refinement was in iteration n°: " + lastRefinement);
        this.world.printCoverage(output, orderedNames);
    }
}
