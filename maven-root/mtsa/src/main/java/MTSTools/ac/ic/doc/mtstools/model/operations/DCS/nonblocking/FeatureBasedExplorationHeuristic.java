package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.*;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import jargs.gnu.CmdLineParser;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.ui.StandardOutput;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.*;

import static java.util.Collections.emptyList;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class FeatureBasedExplorationHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {

    /** Wrapper of DCS NonBlocking with feature calculation **/
    public final DCSWithFeatures<State, Action> dcs;

    /** List of actions available for expanding **/
    public final ArrayList<ActionWithFeatures<State, Action>> explorationFrontier;

    ReadyAbstraction<State, Action> ra;

    /** Environment for running the neural network of the agent **/
    OrtSession session;
    OrtEnvironment ortEnv;

    /** Path to the saved neural network **/
    public static String model_path = "mock";

    public static boolean debugging = false;

    /** Only used with mock agent (random agent) **/
    Random rand = new Random();

    public static double compfeatures_time = 0;
    public static double getchild_time = 0;
    public static double getmax_time = 0;
    public static double evalnet_time = 0;
    public static double filterfrontier_time = 0;

    FeatureBasedExplorationHeuristic(DirectedControllerSynthesisNonBlocking<State, Action> dcs) {

        this.dcs = new DCSWithFeatures<>(dcs, this);

        if(DCSWithFeatures.using_ra_feature)
            this.ra = new ReadyAbstraction<>(dcs.ltss, dcs.defaultTargets, dcs.alphabet);

        if(model_path.equals("python")){ // the buffer is created from python
            this.session = null;
            this.ortEnv = null;
        } else {
            ByteBuffer bb = ByteBuffer.allocateDirect(getNumberOfFeatures()*4*100000);
            bb.order(ByteOrder.nativeOrder());
            this.dcs.setFeaturesBuffer(bb.asFloatBuffer());

            if(!model_path.equals("mock")) {
                this.ortEnv = OrtEnvironment.getEnvironment();
                try {
                    OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
                    opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT);
                    this.session = ortEnv.createSession(model_path, opts);
                } catch (OrtException e) {
                    e.printStackTrace();
                }
            }
        }
        this.explorationFrontier = new ArrayList<>();
    }

    public int frontierSize(){
        return explorationFrontier.size();
    }

    void filterFrontier(){
        for(int i = 0; i < explorationFrontier.size();) {
            if (!explorationFrontier.get(i).state.isStatus(Status.NONE)) {
                removeFromFrontier(i);
            } else {
                i++;
            }
        }
    }

    public void setFeaturesBuffer(FloatBuffer input_buffer){
        this.dcs.setFeaturesBuffer(input_buffer);
    }

    public void printFeatures(){
        System.out.println("--------------------------");
        System.out.println(explorationFrontier.size()+" "+getNumberOfFeatures());
        FloatBuffer availableActions = dcs.getActionsAt(0, explorationFrontier.size());
        for (ActionWithFeatures<State, Action> stateAction : explorationFrontier) {
            System.out.print(stateAction.action + " ");
            for (int j = 0; j < getNumberOfFeatures(); j++) {
                System.out.print(availableActions.get());
                System.out.print(" ");
            }
            System.out.println();
        }
    }

    void printFrontier(){
        System.out.println("Frontier: ");
        for(ActionWithFeatures<State, Action> action : explorationFrontier){
            System.out.println(action);
        }
    }

    void printValues(float[][] values){
        for(int i = 0; i < explorationFrontier.size(); i++){
            System.out.println(values[i][0]);
        }
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        assertTrue(explorationFrontier.size() > 0);

        // printFrontier();

        double time = System.currentTimeMillis();
        filterFrontier();
        filterfrontier_time += System.currentTimeMillis() - time;
        ActionWithFeatures<State, Action> stateAction;

        if(Objects.equals(model_path, "mock")){
            if(debugging) dcs.computeFeatures();
            int selected = rand.nextInt(explorationFrontier.size());
            if(debugging) {
                for (int i = 0; i < explorationFrontier.size(); i++) System.out.print("0 ");
                System.out.println();
                System.out.println(selected);
            }
            stateAction = removeFromFrontier(selected);
        } else {
            time = System.currentTimeMillis();
            dcs.computeFeatures();
            compfeatures_time += System.currentTimeMillis() - time;
            FloatBuffer availableActions = dcs.getActionsAt(0, explorationFrontier.size());
            float[][] values = null;
            try {
                time = System.currentTimeMillis();
                OnnxTensor t = OnnxTensor.createTensor(this.ortEnv, availableActions, new long[]{explorationFrontier.size(), getNumberOfFeatures()});
                OrtSession.Result results = session.run(Collections.singletonMap("X", t));

                values = (float[][]) results.get(0).getValue();
                evalnet_time += System.currentTimeMillis()-time;
            } catch (OrtException e) {
                e.printStackTrace();
            }
            if(debugging) printValues(values);

            time = System.currentTimeMillis();
            int best = 0;
            for(int i = 0; i < explorationFrontier.size(); i++){
                assert values != null;
                if(values[i][0] > values[best][0]){
                    best = i;
                }
            }
            getmax_time += System.currentTimeMillis() - time;
            if(debugging) System.out.println(best);
            stateAction = removeFromFrontier(best);
        }
        return new Pair<>(stateAction.state, stateAction.action);
    }

    public void newState(Compostate<State, Action> state, Compostate<State, Action> parent) {
        if (parent != null)
            state.setTargets(parent.getTargets());

        if (state.marked) {
            state.addTargets(state);
            if(DCSWithFeatures.using_context_features){
                dcs.marked_states_found ++;
            }
        }

        if(DCSWithFeatures.using_ra_feature)
            ra.evalForHeuristic(state, this);

        if(state.isStatus(Status.NONE))
            addTransitionsToFrontier(state);
    }

    private void addTransitionsToFrontier(Compostate<State, Action> state){
        state.unexploredTransitions = 0;
        state.uncontrollableUnexploredTransitions = 0;
        for(HAction<State, Action> action : state.getTransitions()){
            if(!DCSWithFeatures.using_ra_feature || !state.getEstimate(action).isConflict()) {
                state.actionChildStates.put(action, dcs.dcs.getChildStates(state, action));
                state.unexploredTransitions ++;
                if(!action.isControllable()){
                    state.uncontrollableUnexploredTransitions ++;
                }
            }
        }

        if(DCSWithFeatures.using_context_features){
            dcs.known_transitions += state.unexploredTransitions;
        }
        if(DCSWithFeatures.using_ra_feature && state.uncontrollableUnexploredTransitions > 0){
            state.controlled = false;
        }
        state.uncontrollableTransitions = state.uncontrollableUnexploredTransitions;

        for(HAction<State, Action> action : state.getTransitions()){
            if(!DCSWithFeatures.using_ra_feature || !state.getEstimate(action).isConflict()) {
                explorationFrontier.add(new ActionWithFeatures<>(state, action, dcs));
            }
        }
    }

    public void notifyExpandingState(Compostate<State, Action> parent, HAction<State, Action> action, Compostate<State, Action> state) {
        if(state.wasExpanded()){ // todo: understand this, i am copying the behavior of the code pre refactor
            state.setTargets(parent.getTargets());
            if (state.marked)
                state.addTargets(state);
        }
        if(DCSWithFeatures.using_state_labels){
            String label = action.toString().replaceAll("[^a-zA-Z]", "");
            state.arrivingTransitions.set(DCSWithFeatures.labels_idx.get(label), true);
        }
    }

    public boolean somethingLeftToExplore() {
        return !explorationFrontier.isEmpty();
    }

    public void updateUnexploredTransitions(Compostate<State, Action> state, HAction<State, Action> action) {
        state.unexploredTransitions--;
        if(!action.isControllable())
            state.uncontrollableUnexploredTransitions--;
    }


    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        if(DCSWithFeatures.using_ra_feature)
            state.live = false;
        state.uncontrollableUnexploredTransitions = 0;
        state.unexploredTransitions = 0;
        if(DCSWithFeatures.using_context_features && state.isStatus(Status.GOAL)){
            dcs.goals_found++;
        }
    }

    public void setInitialState(Compostate<State, Action> state) {
        if(DCSWithFeatures.using_ra_feature)
            open(state);
    }

    public void notifyStateIsNone(Compostate<State, Action> state) {
        if(DCSWithFeatures.using_ra_feature)
            if(!fullyExplored(state))
                open(state);
    }

    public void expansionDone(Compostate<State, Action> state, HAction<State, Action> action, Compostate<State, Action> child) {
        if(DCSWithFeatures.using_ra_feature)
            if (state.isControlled() && state.isStatus(Status.NONE) && !fullyExplored(state)) {
                open(state);
            }
    }

    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<State, Action> action, Compostate<State, Action> child) {
        if(DCSWithFeatures.using_ra_feature)
            if (!child.isLive() && !fullyExplored(child)) {
                open(child);
            }
    }

    /** Adds this state to the open queue (reopening it if was previously closed). */
    public void open(Compostate<State,Action> state) {
        // System.err.println("opening" + state);
        state.live = true;
        if (!state.inOpen) {
            if (!state.hasStatusChild(Status.NONE)) {
                state.inOpen = true;
            } else { // we are reopening a state, thus we reestablish it's exploredChildren instead
                boolean openedChild = false;
                for (Pair<HAction<State, Action>,Compostate<State, Action>> transition : state.getExploredChildren()) {
                    Compostate<State, Action> child = transition.getSecond();
                    if (!child.isLive() && child.isStatus(Status.NONE) && !fullyExplored(child)) { // !isGoal(child)
                        open(child);
                        openedChild = true;
                    }
                }
                if (!openedChild || state.isControlled()){
                    state.inOpen = true;
                }
            }
        }
    }

    public boolean fullyExplored(Compostate<State, Action> state) {
        return state.unexploredTransitions == 0;
    }

    public boolean hasUncontrollableUnexplored(Compostate<State, Action> state) {
        return state.uncontrollableUnexploredTransitions > 0;
    }

    public void initialize(Compostate<State, Action> state) {
        if(DCSWithFeatures.using_ra_feature){
            state.live = false;
            state.inOpen = false;
            state.controlled = true;
        }
        if(DCSWithFeatures.using_state_labels){
            state.arrivingTransitions = new ArrayList<>();
            for(int i = 0; i < DCSWithFeatures.labels_idx.size(); i++) state.arrivingTransitions.add(false);
        }

        state.actionChildStates = new HashMap<>();
        state.estimates = new HashMap<>();
        state.targets = emptyList();
    }

    public void notifyClosedPotentiallyWinningLoop() {
        dcs.closed_potentially_winning_loops ++;
    }

    public ActionWithFeatures<State, Action> removeFromFrontier(int idx) {
        ActionWithFeatures<State, Action> stateAction = efficientRemove(idx);

        if(stateAction.state.isStatus(Status.NONE))
            this.updateUnexploredTransitions(stateAction.state, stateAction.action);

        assert stateAction.state.unexploredTransitions >= 0;

        stateAction.state.inOpen = false;
        return stateAction;
    }

    private ActionWithFeatures<State, Action> efficientRemove(int idx) {
        // removing last element is more efficient
        ActionWithFeatures<State, Action> stateAction = explorationFrontier.get(idx);
        explorationFrontier.set(idx, explorationFrontier.get(explorationFrontier.size()-1));
        explorationFrontier.remove(explorationFrontier.size()-1);
        return stateAction;
    }

    public void addRecommendation(Compostate<State, Action> state, HAction<State, Action> action, HEstimate<State, Action> estimate) {
        boolean controllableAction = action.isControllable();

        if(!controllableAction && estimate.isConflict()){
            state.heuristicStronglySuggestsIsError = true;
        }
        state.addEstimate(action, estimate);
    }

    public int getNumberOfFeatures(){
        return DCSWithFeatures.getNumberOfFeatures();
    }


    public static void synthesize(String filename, String model_path, String labels_path, boolean ra_feature, boolean context_features, boolean state_labels, boolean debug){
        Pair<CompositeState, LTSOutput> c = compileFSP(filename);

        DirectedControllerSynthesisNonBlocking.mode = DirectedControllerSynthesisNonBlocking.HeuristicMode.TrainedAgent;
        FeatureBasedExplorationHeuristic.model_path = model_path;
        DCSWithFeatures.readLabels(labels_path);
        FeatureBasedExplorationHeuristic.debugging = debug;
        DCSWithFeatures.using_ra_feature = ra_feature;
        DCSWithFeatures.using_context_features = context_features;
        DCSWithFeatures.using_state_labels = state_labels;

        TransitionSystemDispatcher.hcs(c.getFirst(), new LTSOutput() {
            public void out(String str) {System.out.print(str);}
            public void outln(String str) { System.out.println(str);}
            public void clearOutput() {}
        }, false);
        /*System.out.println("Evalnet "+evalnet_time);
        System.out.println("Getmax "+getmax_time);
        System.out.println("Features "+compfeatures_time);
        System.out.println("Filter frontier "+filterfrontier_time);*/
    }

    public static Pair<CompositeState, LTSOutput> compileFSP(String filename){
        String currentDirectory = null;
        try {
            currentDirectory = (new File(".")).getCanonicalPath();
        } catch (IOException e) {
            e.printStackTrace();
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
        CmdLineParser.Option model_path = cmdParser.addStringOption('m', "model");
        CmdLineParser.Option labels_path = cmdParser.addStringOption('l', "labels");
        CmdLineParser.Option ra_feature = cmdParser.addBooleanOption('r', "ra_feature");
        CmdLineParser.Option context_features = cmdParser.addBooleanOption('c', "context_features");
        CmdLineParser.Option state_labels = cmdParser.addBooleanOption('s', "state_labels");
        CmdLineParser.Option debug = cmdParser.addBooleanOption('d', "debug");

        try {
            cmdParser.parse(args);
        } catch (CmdLineParser.OptionException e) {
            System.out.println("Invalid option: " + e.getMessage() + "\n");
            System.exit(0);
        }

        String filenameValue = (String)cmdParser.getOptionValue(filename);
        String model_pathValue = (String)cmdParser.getOptionValue(model_path);
        String labels_pathValue = (String)cmdParser.getOptionValue(labels_path);
        Boolean ra_featureValue = (Boolean)cmdParser.getOptionValue(ra_feature);
        Boolean context_featuresValue = (Boolean)cmdParser.getOptionValue(context_features);
        Boolean state_labelsValue = (Boolean)cmdParser.getOptionValue(state_labels);
        Boolean debugValue = (Boolean)cmdParser.getOptionValue(debug);

        assert filenameValue != null;
        assert model_pathValue != null;
        assert labels_pathValue != null;
        synthesize(filenameValue, model_pathValue, labels_pathValue,
                ra_featureValue != null && ra_featureValue,
                context_featuresValue != null && context_featuresValue,
                state_labelsValue != null && state_labelsValue,
                debugValue != null && debugValue);
    }
}

