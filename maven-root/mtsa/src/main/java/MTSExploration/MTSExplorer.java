package MTSExploration;

import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.Strategy.ExplorationStrategy;
import MTSExploration.World.World;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSComposer;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.ui.HPWindow;
import org.apache.commons.lang.ArrayUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Vector;

public class MTSExplorer {

    private World world;
    private MTSKnowledge knowledge;
    private MTSModel model;
    private ExplorationStrategy strategy;
    private GRControllerGoal<String> goal;
    private ArrayList<String> currentTrace;
    private Long[] lastVisitedStates;

    public MTSExplorer(World world, MTSKnowledge knowledge, GRControllerGoal<String> goal, MTSModel model, ExplorationStrategy strategy) {
        this.goal = goal;
        this.world = world;
        this.knowledge = knowledge;
        this.model = model;
        this.strategy = strategy;
        updateAvailableActions();
        this.lastVisitedStates = knowledge.getCurrentStates();
        this.currentTrace = new ArrayList<>();
    }


    public MTS[] getKnowledgeMachines() {
        return this.knowledge.getMachines();
    }

    public String[] getKnowledgeNames() {
        return this.knowledge.getNames();
    }

    public Set<String> getAvailableActions() {
        return this.world.getAvailableActions();
    }

    /*
    public MTSControlProblemAnswer solveMTSControlProblemFromInitialState(LTSOutput output) {
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();

        ExplorerControllerSynthesizer synthesizer = new ExplorerControllerSynthesizer();

        return synthesizer.synthesizeGR(knowledgeComposition, this.goal.copy(), new EmptyLTSOuput(), new ArrayList<>());
    }

    public MTSControlProblemAnswer solveMTSControlProblemFromCurrentState(LTSOutput output) {
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();

        ExplorerControllerSynthesizer synthesizer = new ExplorerControllerSynthesizer();

        return synthesizer.synthesizeGR(knowledgeComposition, this.goal.copy(), new EmptyLTSOuput(), currentTrace);
    }
    */

    public MTSControlProblemAnswer explorationStep(LTSOutput output) {
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();

        /*
        CompactState knowledgeComp = MTSToAutomataConverter.getInstance().convert(knowledgeComposition, "knowledge");
        Vector<CompactState> vector = new Vector<CompactState>();
        vector.add(knowledgeComp);
        for(CompactState safetyMachine : safetyMachines)
            vector.add(safetyMachine);
        CompositeState compositeState = safety.compose();
        compositeState.setCompositionType(Symbol.OR);
        TransitionSystemDispatcher.applyComposition(compositeState, new EmptyLTSOuput());
        knowledgeComposition = AutomataToMTSConverter.getInstance().convert(compositeState.getComposition());*/


        ExplorerSynthesis synthesizer = new ExplorerSynthesis();

        MTSControlProblemAnswer answerFromInitialState = synthesizer.solveMTSControlProblemFromInitialState(knowledgeComposition, this.goal.copy(), output, this.currentTrace);

        if (MTSControlProblemAnswer.SOME.equals(answerFromInitialState)) {   //TODO: aca podria guardar el controlador desde el estado actual y ver como pasarselo a la estrategia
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
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();
        /*
        CompactState knowledgeComp = MTSToAutomataConverter.getInstance().convert(knowledgeComposition, "knowledge");

        Vector<CompactState> vector = new Vector<CompactState>();
        vector.add(knowledgeComp);
        for(CompactState safetyMachine : safetyMachines)
            vector.add(safetyMachine);
        CompositeState compositeState = new CompositeState(vector);
        compositeState.setCompositionType(Symbol.OR);
        TransitionSystemDispatcher.applyComposition(compositeState, new EmptyLTSOuput());
        knowledgeComposition = AutomataToMTSConverter.getInstance().convert(compositeState.getComposition());
        */
        ExplorerSynthesis synthesizer = new ExplorerSynthesis();

        MTSControlProblemAnswer answerFromInitialState = synthesizer.solveMTSControlProblemFromInitialState(knowledgeComposition, this.goal.copy(), output, this.currentTrace);

        if (MTSControlProblemAnswer.SOME.equals(answerFromInitialState)) {
            MTSControlProblemAnswer answerFromCurrentState = synthesizer.solveMTSControlProblemFromCurrentState();
            if (MTSControlProblemAnswer.SOME.equals(answerFromCurrentState))
                hpWindow.exploration_selecting_actions_step();
            else {
                reset();
                output.outln("Reset. Answer from current state is:" + answerFromCurrentState);
            }
        }
        return answerFromInitialState;
    }

    public void reset() {
        this.knowledge.reset();
        this.model.reset();
        this.world.reset();
        currentTrace.clear();
    }


    public void explore()
    {
        Set<String> chosenControllableActions = this.strategy.chooseControllableActions(this);

        String executedAction = this.world.chooseAndExecuteAction(chosenControllableActions);

        refineKnowledge(executedAction);

        this.currentTrace.add(executedAction);
        this.lastVisitedStates = knowledge.getCurrentStates();
    }

    /**
     * Explores given a specified action. This method is used for manual exploration.
     */
    public void explore(String action) {
        world.execute(action);
        refineKnowledge(action);
        this.currentTrace.add(action);
        this.lastVisitedStates = knowledge.getCurrentStates();
    }

    /**
     * Executes the specified action in the model to get the corresponding state. It then executes it in knowledge, creating a new state if necessary.
     * If a new state was created, available actions from that state are updated.
     *
     * @param action
     */
    public void refineKnowledge(String action) {
        for (int i = 0; i < knowledge.getMachines().length; i++) {
            if (model.inAlphabet(action, i)) {
                //If the action is not in the model's alphabet, it shouldn't be in the knowledge's alphabet
                model.execute(action, i);
                BinaryRelation<String, Long> maybeTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.MAYBE);
                BinaryRelation<String, Long> requiredTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.REQUIRED);
                Long worldState = this.world.getCurrentState(i);
                boolean newStateCreated = knowledge.execute(action, i, worldState, maybeTransitions, requiredTransitions);
                if (newStateCreated)
                    knowledge.updateCurrentStateActions(i, world.getAvailableActions(i));
            }
        }
    }

    public void updateAvailableActions() {
        for (int i = 0; i < knowledge.getMachines().length; i++) {
            knowledge.updateCurrentStateActions(i, world.getAvailableActions(i));
        }
    }

    /**
     * Used to print out the current states of all machines
     *
     * @return
     */
    public int[] getCurrentStateNumbers() {
        Long[] allStates = (Long[]) ArrayUtils.addAll(this.world.getCurrentStates(), this.knowledge.getCurrentStates());
        int[] res = new int[allStates.length];
        for (int i = 0; i < res.length; i++) {
            res[i] = allStates[i].intValue();
        }
        return res;
    }

    public void removeUnreachableStates() {
        this.knowledge.removeUnreachableStates();
    }

    public String getLastExecutedAction() {
        if (currentTrace.isEmpty())
            return "";
        else
            return currentTrace.get(currentTrace.size() - 1);
    }

    public Long[] getLastVisitedStates() {
        return lastVisitedStates;
    }

    public List<String> getCurrentTrace() {
        return currentTrace;
    }

    public Set<String> getAvailableControllableActions() {
        Set<String> availableControllableActions = this.world.getAvailableActions();
        availableControllableActions.removeIf(action -> !goal.getControllableActions().contains(action));
        return availableControllableActions;
    }
}
