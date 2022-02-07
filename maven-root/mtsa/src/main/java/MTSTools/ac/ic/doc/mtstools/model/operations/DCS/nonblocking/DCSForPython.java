package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Random;

import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.ui.StandardOutput;

import static java.lang.Integer.max;
import static org.junit.Assert.*;

/** This class can be used from python with jpype */
class DCSForPython extends FrontierListExplorationHeuristic<Long, String> {

    int n;
    int k;
    String problem;

    int propagations = 0;

    public DCSForPython(){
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

        this.explorationFrontier = new ArrayList<>();
        this.dcs = dcs;
        dcs.heuristic = this;
        dcs.setupInitialState();
        this.getActions();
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

    public void getActions(){
        fail("Subclass responsibility");
    }

    public static int getNumberOfFeatures(){
        return 11;
    }

    public int getPropagations() {
        return propagations;
    }

    public static byte toByte(boolean b) {
        return (byte) (b ? 1:0);
    }

    public static float toFloat(boolean b){
        return b ? -1.0f : 1.0f;
    }

    public Pair<Compostate<Long, String>, HAction<Long, String>> getNextAction(){
        fail("Should not be used");
        return null;
    }

    public void expandAction(int idx){
        propagations = 0;
    }

    public boolean isFinished(){
        return dcs.isFinished();
    }

    public void notifyStateSetErrorOrGoal(Compostate<Long, String> state) {
        super.notifyStateSetErrorOrGoal(state);
        propagations++;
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


