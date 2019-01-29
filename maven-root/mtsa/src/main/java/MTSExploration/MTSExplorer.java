package MTSExploration;

import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.Strategy.ExplorationStrategy;
import MTSExploration.World.World;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;
import com.opencsv.CSVWriter;
import ltsa.lts.*;
import ltsa.ui.HPWindow;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static MTSExploration.MTSControlProblemAnswer.*;


public class MTSExplorer {

    private World world;
    private MTSKnowledge knowledge;
    private MTSModel model;
    private ExplorationStrategy strategy;
    private GRControllerGoal<String> goal;
    private ArrayList<String> currentTrace;
    private MTSControlProblemForExploration synthesizer;
    private boolean refined;

    //Refactorizar en un objeto que se ocupe del output?
    private String lastExecutedAction;
    private Set<String> chosenActions;
    private long iterationCount;
    private long resetCount;
    private long lastReset;
    private long lastResetTime;
    private long refinementCount;
    private long lastRefinement;
    private long lastRefinementTime;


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
        this.lastRefinementTime = System.currentTimeMillis();
        this.resetCount = 0;
        this.lastReset = -1;
        this.lastResetTime = -1;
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
        if(lastRefinement > 0 && this.iterationCount/this.lastRefinement > 10)
            return CORTE;
        this.iterationCount++;
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();
        System.out.println("Number of states in current Knowledge: " + knowledgeComposition.getStates().size());
        //ExplorerSynthesis synthesizer = new ExplorerSynthesis();

        MTSControlProblemAnswer answerFromInitialState = synthesizer.solveMTSControlProblemFromInitialState(knowledgeComposition, this.goal, this.currentTrace, refined, output);
        if (SOME.equals(answerFromInitialState)) {
            MTSControlProblemAnswer answerFromCurrentState = synthesizer.solveMTSControlProblemFromCurrentState();
            if (!NONE.equals(answerFromCurrentState))
                this.explore();
            else {
                this.reset();
                output.outln("Reset. Answer from current state is none.");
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

        if (SOME.equals(answerFromInitialState)) {
            MTSControlProblemAnswer answerFromCurrentState = synthesizer.solveMTSControlProblemFromCurrentState();
            if (!NONE.equals(answerFromCurrentState))
                hpWindow.exploration_selecting_actions_step();
            else {
                this.reset();
                output.outln("Reset. Answer from current state is none");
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
        this.lastReset = iterationCount;
        this.lastResetTime = System.currentTimeMillis();
        this.resetCount++;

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
        boolean learnedSomethingNew = false;
        for (int i = 0; i < knowledge.getMachines().length; i++) {
            if (model.inAlphabet(executedAction, i)) {
                //If the action is not in the model's alphabet, it shouldn't be in the knowledge's alphabet
                model.execute(executedAction, i);
                BinaryRelation<String, Long> maybeTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.MAYBE);
                BinaryRelation<String, Long> requiredTransitions = model.getCurrentStateTransitions(i, MTS.TransitionType.REQUIRED);
                Long worldState = this.world.getCurrentState(i);
                if(knowledge.isMaybeAction(i, executedAction)) {
                    learnedSomethingNew = true;
                }
                knowledge.execute(executedAction, i, worldState, maybeTransitions, requiredTransitions);

            }
        }
        this.refined = learnedSomethingNew;
        if(!this.refined)
            this.synthesizer.executeInController(executedAction);
        else {
            this.lastRefinement = this.iterationCount;
            this.lastRefinementTime = System.currentTimeMillis();
            this.refinementCount++;
        }
    }

    //Esto no funciona para mas de una maquina, que una accion no este disponible en la composicion no implica que no este en las maquinas
    private void refineKnowledge(Set<String> notImplementedControllableActions) {
        for(int i = 0; i < this.knowledge.getMachines().length; i++)
            this.knowledge.deleteActions(i, notImplementedControllableActions, this.goal.getControllableActions());
        this.refined = true;
    }


    public long getCurrentStateNumber(String machineName) {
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

    public void finalPrint(LTSOutput output, List<String> orderedNames, long startTime) {
        long total = System.currentTimeMillis() - startTime;
        String totalTimeString = getTimeString(total);
        output.outln("Total time: " + totalTimeString);
        output.outln("Iteration count: " + iterationCount);
        output.outln("There were " + refinementCount + " refinements in total.");
        output.outln("Last refinement was on iteration n°: " + lastRefinement);
        String refinementTimeString = getTimeString(this.lastRefinementTime - startTime);
        output.outln("Last refinement was at " + refinementTimeString);
        output.outln("There were " + resetCount + " resets in total.");
        if(resetCount > 0) {
            output.outln("Last reset was on iteration n°: " + lastReset);
            String resetTimeString = getTimeString(this.lastResetTime - startTime);
            output.outln("Last reset was at " + resetTimeString);
        }
        this.world.printCoverage(output, orderedNames);
        this.world.printRemainingActions(output, orderedNames);

        //ALL check
        MTS<Long, String> knowledgeComposition = this.knowledge.composeFromInitialState();
        MTSControlProblemAnswer answer = this.getSynthesizer().solveAllProblem(knowledgeComposition, this.goal.copy(), this.currentTrace, new EmptyLTSOuput());
        if(answer != null)
            output.outln(" All implementations can be controlled.");
    }

    private String getTimeString(long time) {
        long seconds = TimeUnit.MILLISECONDS.toSeconds(time);
        if(seconds > 60)
            seconds = seconds % 60;
        long minutes = TimeUnit.MILLISECONDS.toMinutes(time);
        if(minutes > 60)
            minutes = minutes % 60;
        long hours = TimeUnit.MILLISECONDS.toHours(time);
        StringBuilder builder = new StringBuilder();
        if(hours > 0) {
            builder.append(hours).append(" hours ");
        }
        if(minutes > 0) {
            builder.append(minutes).append(" minutes ");
        }
        builder.append(seconds).append(" seconds.");
        return builder.toString();
    }


    public void writeCSVFile(List<String> orderedNames, long startTime, String explorerName, MTSControlProblemAnswer answer) {
        //this.world.printCoverage(output, orderedNames);
        // create FileWriter object with file as parameter
        String filename = System.getProperty("user.home") + "/git/mtsa/maven-root/mtsa/src/main/resources/examples/Exploration/paperTests/ResultsConCorte/" + explorerName + ".csv";
        File file = new File(filename);
        boolean writeHeader = false;
        if (!file.exists()) {
            writeHeader = true;
        }
        CSVWriter writer = null;
        // create CSVWriter object filewriter object as parameter
        try {
            writer = new CSVWriter(new FileWriter(file, true));
            //Por ahroa no imprimo el coverage
            // adding header to csv
            if (writeHeader) {
                String[] header = {"Name", "TotalTime", "IterationCount", "TotalRefinements", "LastRefinementIteration",
                        "LastRefinementTime", "TotalResets", "LastResetIteration", "LastResetTime", "Coverages", "Cut"};
                writer.writeNext(header, false);
            }
            String totalTimeString = String.valueOf(System.currentTimeMillis() - startTime);
            String iterationCountString = String.valueOf(this.iterationCount);
            String refinementCountString = String.valueOf(this.refinementCount);
            String lastRefinementString = String.valueOf(this.lastRefinement);
            String lastRefinementTimeString = String.valueOf(this.lastRefinementTime - startTime);
            String resetCountString = String.valueOf(this.resetCount);
            String lastResetString;
            String lastResetTimeString;
            if (this.resetCount == 0) {
                lastResetString = "-";
                lastResetTimeString = "-";
            } else {
                lastResetString = String.valueOf(this.lastReset);
                lastResetTimeString = String.valueOf(this.lastResetTime - startTime);
            }

            String coverages = this.world.getCoverages(orderedNames);
            String cut;
            if(answer.equals(MTSControlProblemAnswer.SOME))
                cut = "SOME";
            else if(answer.equals(MTSControlProblemAnswer.CORTE))
                cut = "CUT";
            else
                throw new RuntimeException("Answer is not SOME or CUT");

            explorerName = "\\" + explorerName.replaceAll("_", "");
            // add data to csv
            String[] run = {explorerName, totalTimeString, iterationCountString, refinementCountString, lastRefinementString,
                    lastRefinementTimeString, resetCountString, lastResetString, lastResetTimeString, coverages, cut};
            writer.writeNext(run, false);
        } catch (IOException e) {
            e.printStackTrace();
            System.out.println("Error escribiendo archivo csv " + explorerName);
        } finally {
            if (writer != null)
                try {
                    writer.close();
                } catch (IOException e) {
                    e.printStackTrace();
                    System.out.println("Error cerrando archivo csv " + explorerName);
                }
        }

    }

    public void writeWorldData(String explorerName, LTSOutput output){
        String filename = "C:/Users/Maureen/IdeaProjects/mtsa/maven-root/mtsa/src/main/resources/examples/Exploration/paperTests/worldData.csv";
        File file = new File(filename);
        boolean writeHeader = false;
        if (!file.exists()) {
            writeHeader = true;
        }
        CSVWriter writer = null;
        // create CSVWriter object filewriter object as parameter
        try{
            writer = new CSVWriter(new FileWriter(file, true));
            if(writeHeader){
                String[] header = {"Name", "#States", "#Transitions", "#StatesW||Safety", "#TransitionsW||Safety",
                        "#StatesGameW||Safety"};
                writer.writeNext(header, false);
            }

            MTS<Long, String> worldComposition = this.world.worldComposition(false);
            MTS<Long, String> worldAndSafetyComposition = this.world.worldComposition(true);


            Map<Long, BinaryRelation<String, Long>> transitions = worldComposition.getTransitions(MTS.TransitionType.REQUIRED);
            Integer numTransitions = 0;
            for (Map.Entry<Long, BinaryRelation<String, Long>> transitionsByState: transitions.entrySet()) {
                numTransitions += transitionsByState.getValue().size();
            }

            Map<Long, BinaryRelation<String, Long>> transitionsSafety = worldAndSafetyComposition.getTransitions(MTS.TransitionType.REQUIRED);
            Integer numSafetyTransitions = 0;
            for (Map.Entry<Long, BinaryRelation<String, Long>> transitionsByState: transitionsSafety.entrySet()) {
                numSafetyTransitions += transitionsByState.getValue().size();
            }
            String numStates = String.valueOf(worldComposition.getStates().size());
            String stringNumTransitions = String.valueOf(numTransitions);
            String numStatesWorldAndSafety = String.valueOf(worldAndSafetyComposition.getStates().size());


            String numTransitionsWorldAndSafety = String.valueOf(numSafetyTransitions);

            this.synthesizer.solveMTSControlProblemFromInitialState(worldAndSafetyComposition, this.goal, this.currentTrace, true, output);
            explorerName = "\\" + explorerName.replaceAll("_", "");
            // add data to csv
            String[] run = {explorerName, numStates, stringNumTransitions, numStatesWorldAndSafety, numTransitionsWorldAndSafety};
            writer.writeNext(run, false);
        }
        catch(IOException e)
        {
            e.printStackTrace();
            System.out.println("Error escribiendo archivo worldData.csv");
        }
        finally {
            if(writer != null)
                try {
                    writer.close();
                } catch (IOException e) {
                    e.printStackTrace();
                    System.out.println("Error cerrando worldData.csv");
                }
        }


    }
}
