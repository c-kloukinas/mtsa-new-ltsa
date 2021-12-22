package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;
import jargs.gnu.CmdLineParser;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.LinkedList;

import lejos.util.Matrix;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.ui.StandardOutput;
import py4j.GatewayServer;

import static org.junit.Assert.*;

public class DCSForPython extends FrontierListExplorationHeuristic<Long, String> {

    int numberOfFeatures = 2;

    public DCSForPython() {
        super();
    }

    /** restarts synthesis for a given fsp */
    public void startSynthesis(String filename) {

        LTSInput input = new LTSInputString(readFile(filename));
        LTSOutput output = new StandardOutput();

        String currentDirectory = null;
        try {
            currentDirectory = (new File(".")).getCanonicalPath();
        } catch (IOException e) {
            e.printStackTrace();
        }

        LTSCompiler compiler = new LTSCompiler(input, output, currentDirectory);
        compiler.compile();

        CompositeState c = compiler.continueCompilation("DirectedController");

        TransitionSystemDispatcher.parallelComposition(c, output);

        DirectedControllerSynthesisNonBlocking<Long, String> dcs = TransitionSystemDispatcher.hcsInteractive(c, output);
        if(dcs == null) fail("Could not start DCS for the given fsp");

        this.explorationFrontier = new LinkedList<>();
        this.dcs = dcs;
        dcs.heuristic = this;
        dcs.setupInitialState();
        this.explorationFrontier.removeIf(stateAction -> !stateAction.getFirst().isStatus(Status.NONE));
    }

    public int getNumberOfFeatures(){
        return numberOfFeatures;
    }

    public double getSynthesisTime(){
        return this.dcs.getStatistics().getElapsed();
    }

    public int getExpandedTransitions(){
        return this.dcs.getStatistics().getExpandedTransitions();
    }

    public int getExpandedStates(){
        return this.dcs.getStatistics().getExpandedStates();
    }

    public int frontierSize(){
        return this.explorationFrontier.size();
    }

    public Double[][] getActions(){
        Double[][] features = new Double[this.explorationFrontier.size()][numberOfFeatures];
        for(int i = 0; i < this.explorationFrontier.size(); i++){
            Pair<Compostate<Long, String>, HAction<Long, String>> stateAction = this.explorationFrontier.get(i);
            Compostate<Long, String> state = stateAction.getFirst();
            HAction<Long, String> action = stateAction.getSecond();

            features[i][0] = stateAction.getSecond().isControllable() ? 1.0 : 0.0;

            Compostate<Long, String> child = this.dcs.compostates.get(this.dcs.getChildStates(state, action));
            features[i][1] = (child == null) ? 1.0 : 0.0;
        }
        return features;
    }

    public Pair<Compostate<Long, String>, HAction<Long, String>> getNextAction(){
        fail("Should not be used");
        return null;
    }

    public void expandAction(int idx){
        Pair<Compostate<Long, String>, HAction<Long, String>> stateAction = this.explorationFrontier.remove(idx);
        this.updateUnexploredTransitions(stateAction.getFirst(), stateAction.getSecond());
        this.dcs.expand(stateAction.getFirst(), stateAction.getSecond());
        this.explorationFrontier.removeIf(sa -> !sa.getFirst().isStatus(Status.NONE));
        if(this.dcs.isFinished()){
            this.dcs.statistics.end();
        }
    }

    public boolean isFinished(){
        return dcs.isFinished();
    }

    public static void main(String[] args) {
        DirectedControllerSynthesisNonBlocking.mode = DirectedControllerSynthesisNonBlocking.HeuristicMode.Interactive;

        DCSForPython env = new DCSForPython();

        GatewayServer server = new GatewayServer(env);
        server.start();
    }

    private static String readFile(String filename) {
        String result = null;
        try {
            BufferedReader file = new BufferedReader(new FileReader(filename));
            String thisLine;
            StringBuffer buff = new StringBuffer();
            while ((thisLine = file.readLine()) != null)
                buff.append(thisLine+"\n");
            file.close();
            result = buff.toString();
        } catch (Exception e) {
            System.err.print("Error reading FSP file " + filename + ": " + e);
            System.exit(1);
        }
        return result;
    }

    private static void showUsage() {
        String usage= "Directed Synthesis for Python usage:\n" +
                "\tmtsa.jar -i <FSP FILE> \n\n";
        System.out.print(usage);
    }
}
