package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.FloatBuffer;
import java.util.LinkedList;

import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.ui.StandardOutput;

import static org.junit.Assert.*;

/** This class can be used from python with jpype */
public class DCSForPython extends FrontierListExplorationHeuristic<Long, String> {

    int numberOfFeatures = 13;
    int n;
    int k;
    String problem;
    private FloatBuffer featuresBuffer;

    public DCSForPython() {
        super();
    }

    /** restarts synthesis for a given fsp */
    public void startSynthesis(String problem, int n, int k, String inputStartingDirectory) {
        this.n = n;
        this.k = k;
        this.problem = problem;

        String currentDirectory = null;
        try {
            currentDirectory = (new File(".")).getCanonicalPath();
        } catch (IOException e) {
            e.printStackTrace();
        }

        String filename = inputStartingDirectory+"fsp/"+problem+"/"+problem+"-"+n+"-"+k+".fsp";

        LTSInput input = new LTSInputString(readFile(filename));
        LTSOutput output = new StandardOutput();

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

    public void initializeFeaturesBuffer(FloatBuffer b){
        this.featuresBuffer = b;
    }

    public FloatBuffer getActions(){
        featuresBuffer.clear();
        for (Pair<Compostate<Long, String>, HAction<Long, String>> stateAction : this.explorationFrontier) {
            Compostate<Long, String> state = stateAction.getFirst();
            HAction<Long, String> action = stateAction.getSecond();

            featuresBuffer.put(stateAction.getSecond().isControllable() ? 1.0f : 0.0f);

            Compostate<Long, String> child = this.dcs.compostates.get(this.dcs.getChildStates(state, action));
            featuresBuffer.put((child == null) ? 1.0f : 0.0f);

            if (child != null) {
                featuresBuffer.put(child.isStatus(Status.GOAL) ? 1.0f : -1.0f);
                featuresBuffer.put(child.isStatus(Status.ERROR) ? 1.0f : -1.0f);
                featuresBuffer.put(child.isStatus(Status.NONE) ? 1.0f : -1.0f);
                featuresBuffer.put(child.marked ? 1.0f : -1.0f);
                featuresBuffer.put((float) child.getTransitions().size());
                if (child.getTransitions().size() > 0) {
                    featuresBuffer.put(((float) child.uncontrollableTransitions) / child.getTransitions().size());
                    featuresBuffer.put(((float) child.unexploredTransitions) / child.getTransitions().size());
                } else {
                    featuresBuffer.put(0.0f);
                    featuresBuffer.put(0.0f);
                }
            } else {
                featuresBuffer.put(0.0f);
                featuresBuffer.put(0.0f);
                featuresBuffer.put(0.0f);
                featuresBuffer.put(0.0f);
                featuresBuffer.put(0.0f); // si no está explorado, asumimos 0 transiciones
                featuresBuffer.put(1.0f); // asumimos todas no controlables
                featuresBuffer.put(1.0f); // todas no exploradas
            }
            featuresBuffer.put((float) state.getDepth());
            featuresBuffer.put(((float) state.unexploredTransitions) / state.getTransitions().size());
            featuresBuffer.put((float) this.n);
            featuresBuffer.put((float) this.k);
        }
        return featuresBuffer;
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
        // This main is for testing purposes
        DCSForPython env = new DCSForPython();
        env.startSynthesis("AT", 1, 1, "../../../");
        while(!env.isFinished()){
            env.expandAction(0);
        }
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
}
