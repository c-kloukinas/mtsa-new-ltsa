package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.*;

import java.util.PriorityQueue;
import java.util.Queue;

import static java.util.Collections.emptyList;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.FileReader;

import jargs.gnu.CmdLineParser;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSInput;
import ltsa.lts.LTSInputString;
import ltsa.lts.LTSOutput;
import ltsa.ui.StandardOutput;

public class ReadyAbstractionHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {

    Queue<Compostate<State, Action>> states;
    ReadyAbstraction<State, Action> abstraction;

    DirectedControllerSynthesisNonBlocking<State, Action> dcs;

    public ReadyAbstractionHeuristic(DirectedControllerSynthesisNonBlocking<State, Action> dcs) {
        this.dcs = dcs;
        this.abstraction = new ReadyAbstraction<>(dcs.ltss, dcs.defaultTargets, dcs.alphabet);
        this.states = new PriorityQueue<>(new ReadyAbstraction.CompostateRanker<>());
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        Compostate<State, Action> state = states.remove();
        while (fullyExplored(state) || !state.isLive()) {
            state = states.remove();
        }
        Recommendation<State, Action> recommendation = state.nextRecommendation();

        // Re-queue state
        if (!fullyExplored(state) && state.isLive()) {
            addToQueue(state);
        }

        return new Pair<>(state, recommendation.getAction());
    }

    public boolean somethingLeftToExplore() {
        return !states.isEmpty();
    }

    public void setInitialState(Compostate<State, Action> state) {
        newState(state, null);
    }

    public void newState(Compostate<State, Action> state, Compostate<State, Action> parent) {
        if (parent != null) {
            state.setTargets(parent.getTargets());
        }
        if (state.marked)
            state.addTargets(state);
        abstraction.eval(state);
        addToQueue(state);
    }

    public void notifyExpandingState(Compostate<State, Action> parent, HAction<State, Action> action,
            Compostate<State, Action> state) {
        if (state.wasExpanded()) { // todo: understand this, i am copying the behavior of the code pre refactor
            state.setTargets(parent.getTargets());
            if (state.marked)
                state.addTargets(state);
        }
    }

    public void notifyStateIsNone(Compostate<State, Action> state) {
        // NO-OP
    }

    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.live = false;
        state.clearRecommendations();
        while (!states.isEmpty() &&
            (fullyExplored(states.peek()) || !states.peek().isLive())) {
            states.remove();
        }
    }

    public void expansionDone(Compostate<State, Action> state, HAction<State, Action> action,
            Compostate<State, Action> child) {
        // NO-OP
    }

    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<State, Action> action,
            Compostate<State, Action> child) {
        // NO-OP
    }

    public boolean fullyExplored(Compostate<State, Action> state) {
        return state.recommendations == null || state.recommendation == null;
    }

    public boolean hasUncontrollableUnexplored(Compostate<State, Action> state) {
        return state.recommendation != null && !state.recommendation.getAction().isControllable();
    }

    public void initialize(Compostate<State, Action> state) {
        state.live = false;
        // we assume the state is controlled until an uncontrollable recommendation is
        // obtained
        state.controlled = true;
        state.targets = emptyList();
    }

    private boolean addToQueue(Compostate<State, Action> state) {
        state.live = true;  
        return states.add(state);
    }

    public static void synthesize(String filename){
        Pair<CompositeState, LTSOutput> c = compileFSP(filename);

        DirectedControllerSynthesisNonBlocking.mode = DirectedControllerSynthesisNonBlocking.HeuristicMode.PlainReadyAbstraction;
        TransitionSystemDispatcher.hcs(c.getFirst(), new LTSOutput() {
            public void out(String str) {System.out.print(str);}
            public void outln(String str) { System.out.println(str);}
            public void clearOutput() {}
        });
    }

    public static Pair<CompositeState, LTSOutput> compileFSP(String filename){
        String currentDirectory = null;
        try {
            currentDirectory = (new File(".")).getCanonicalPath();
        } catch (IOException e) {            
            e.printStackTrace();
            System.exit(1);
        }

        LTSInput input = new LTSInputString(readFile(filename));
        LTSOutput output = new StandardOutput();

        LTSCompiler compiler = new LTSCompiler(input, output, currentDirectory);
        compiler.compile();
        CompositeState c = compiler.continueCompilation("DirectedController");

        TransitionSystemDispatcher.parallelComposition(c, output);

        return new Pair<>(c, output);
    }

    public static String readFile(String filename) {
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

    public static void main(String[] args) {
        CmdLineParser cmdParser= new CmdLineParser();
        CmdLineParser.Option filename = cmdParser.addStringOption('i', "file");

        try {
            cmdParser.parse(args);
        } catch (Exception e) {
            System.out.println("Invalid option: " + e.getMessage() + "\n");
            System.exit(1);
        }

        String filenameValue = (String)cmdParser.getOptionValue(filename);

        assert filenameValue != null;
        synthesize(filenameValue);
    }
}
