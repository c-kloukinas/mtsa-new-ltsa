package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.*;
import ai.onnxruntime.*;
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

    /** If true, prints features observed and values of the model at each step **/
    public static boolean debugging = false;

    /** Only used with mock agent (random agent) **/
    Random rand = new Random();

    FeatureBasedExplorationHeuristic(DirectedControllerSynthesisNonBlocking<State, Action> dcs) {
        dcs.analyzeReachability();

        this.dcs = new DCSWithFeatures<>(dcs, this);

        if(DCSWithFeatures.using_ra_feature)
            this.ra = new ReadyAbstraction<>(dcs.ltss, dcs.defaultTargets, dcs.alphabet);

        if(model_path.equals("python")){ // the buffer is created from python
            this.session = null;
            this.ortEnv = null;
        } else {
            ByteBuffer bb = ByteBuffer.allocateDirect(ActionWithFeatures.nfeatures*4*1000000);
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
                explorationFrontier.get(i).state.actionsWithFeatures.clear();
                removeFromFrontier(i);
            } else {
                i++;
            }
        }
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        assertTrue(explorationFrontier.size() > 0);

        filterFrontier();
        ActionWithFeatures<State, Action> stateAction;

        if(Objects.equals(model_path, "mock")){
            if(debugging) dcs.computeFeatures();
            int selected = rand.nextInt(explorationFrontier.size());
            if(debugging) {
                for (int i = 0; i < explorationFrontier.size(); i++) System.out.print("0 ");
                System.out.println();
                System.out.println(selected);
            }
            stateAction = removeFromFrontier(0);
        } else {
            dcs.computeFeatures();
            FloatBuffer availableActions = dcs.getActionsAt(0, explorationFrontier.size());
            FloatBuffer values = null;
            try {
                OnnxTensor t = OnnxTensor.createTensor(this.ortEnv, availableActions, new long[]{explorationFrontier.size(), ActionWithFeatures.nfeatures});
                OrtSession.Result results = session.run(Collections.singletonMap("X", t));
                OnnxTensor v = (OnnxTensor) results.get(0);
                values = v.getFloatBuffer();
            } catch (OrtException e) {
                e.printStackTrace();
            }
            assert values != null;

            int best = 0;
            float bestValue = values.get();
            for(int i = 1; i < explorationFrontier.size(); i++){
                float v = values.get();
                if(v > bestValue){
                    best = i;
                    bestValue = v;
                }
            }
            if(debugging) {
                printValues(values);
                System.out.println(best);
            }
            stateAction = removeFromFrontier(best);
        }
        return new Pair<>(stateAction.state, stateAction.action);
    }

    public void newState(Compostate<State, Action> state, Compostate<State, Action> parent, List<State> childStates) {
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

        for(ActionWithFeatures<State, Action> action : explorationFrontier){
            if(action.child == null && action.childStates.equals(childStates)){
                action.child = state;
            }
        }
    }

    private void addTransitionsToFrontier(Compostate<State, Action> state){
        state.unexploredTransitions = 0;
        state.uncontrollableUnexploredTransitions = 0;
        state.actionsWithFeatures = new HashMap<>();
        for(HAction<State, Action> action : state.getTransitions()){
            List<State> childStates = dcs.dcs.getChildStates(state, action);
            // assertTrue(!dcs.dcs.canReachMarkedFrom(childStates) == state.getEstimate(action).isConflict());
            if(dcs.dcs.canReachMarkedFrom(childStates)) {
                state.actionChildStates.put(action, childStates);
                state.unexploredTransitions ++;
                if(!action.isControllable()){
                    state.uncontrollableUnexploredTransitions ++;
                }
            } else {
                // action is uncontrollable since we have removed controllable conflicts
                state.heuristicStronglySuggestsIsError = true;
                return;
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
            ActionWithFeatures<State, Action> actionWF = new ActionWithFeatures<>(state, action, dcs);
            explorationFrontier.add(actionWF);
            state.actionsWithFeatures.put(action, actionWF);
        }
    }

    public void notifyExpandingState(Compostate<State, Action> parent, HAction<State, Action> action, Compostate<State, Action> state) {
        if(state.wasExpanded()){ // todo: understand this, i am copying the behavior of the code pre refactor
            state.setTargets(parent.getTargets());
            if (state.marked)
                state.addTargets(state);
        }
        dcs.addActionLabelToState(state, action);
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
        dcs.lastExpandedTo = child;
        dcs.lastExpandedFrom = state;
        state.actionsWithFeatures.remove(action);
        if(DCSWithFeatures.using_visits_feature){
            dcs.addVisit(child);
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
                addStateToOpen(state);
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
                    addStateToOpen(state);
                }
            }
        }
    }

    private void addStateToOpen(Compostate<State, Action> state){
        state.inOpen = true;
        for(ActionWithFeatures<State, Action> action : state.actionsWithFeatures.values()){
            action.setOpen(1.0f);
        }
    }

    public void removeStateFromOpen(Compostate<State, Action> state) {
        state.inOpen = false;
        for (ActionWithFeatures<State, Action> action : state.actionsWithFeatures.values()) {
            action.setOpen(0.0f);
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

        state.actionChildStates = new HashMap<>();
        state.estimates = new HashMap<>();
        state.targets = emptyList();
    }

    public void notifyClosedPotentiallyWinningLoop(Set<Compostate<State, Action>> loop) {
        dcs.closed_potentially_winning_loops ++;

        if(DCSWithFeatures.using_prop_feature) {
            int fng_calls = (int) dcs.dcs.statistics.getFindNewGoalsCalls();
            Queue<Compostate<State, Action>> q = new LinkedList<>();
            for(Compostate<State, Action> s : loop){
                s.inLoop = fng_calls;
                if(dcs.dcs.forcedByEnvironmentToLeave(s, loop)){
                    s.forcedToLeaveInFindNewGoals = fng_calls;
                    if(!hasUncontrollableUnexplored(s)){
                        s.inExploredUncontrollableClausure = fng_calls;
                        q.add(s);
                    }
                }
            }
            while(!q.isEmpty()) {
                Compostate<State, Action> s = q.poll();
                if (s.uncontrollableTransitions == 0){
                    Set<Compostate<State, Action>> controllable_children = s.getChildrenExploredThroughControllable();
                    for (Compostate<State, Action> t : controllable_children) {
                        if (t.inExploredUncontrollableClausure != fng_calls && t.isStatus(Status.NONE)) {
                            q.add(t);
                            t.inExploredUncontrollableClausure = fng_calls;
                        }
                    }
                }
                Set<Compostate<State, Action>> uncontrollable_children = s.getChildrenExploredThroughUncontrollable();
                for (Compostate<State, Action> t : uncontrollable_children) {
                    if(t.inExploredUncontrollableClausure != fng_calls && t.isStatus(Status.NONE)){
                        q.add(t);
                        t.inExploredUncontrollableClausure = fng_calls;
                    }
                }
            }
        }
    }

    public ActionWithFeatures<State, Action> removeFromFrontier(int idx) {
        ActionWithFeatures<State, Action> stateAction = efficientRemove(idx);

        if(stateAction.state.isStatus(Status.NONE))
            this.updateUnexploredTransitions(stateAction.state, stateAction.action);

        assert stateAction.state.unexploredTransitions >= 0;

        removeStateFromOpen(stateAction.state);
        return stateAction;
    }

    private ActionWithFeatures<State, Action> efficientRemove(int idx) {
        // removing last element is more efficient
        ActionWithFeatures<State, Action> stateAction = explorationFrontier.get(idx);
        explorationFrontier.set(idx, explorationFrontier.get(explorationFrontier.size()-1));
        explorationFrontier.remove(explorationFrontier.size()-1);
        return stateAction;
    }

    public static void synthesize(String filename, String model_path, String labels_path){
        Pair<CompositeState, LTSOutput> c = compileFSP(filename);

        DirectedControllerSynthesisNonBlocking.mode = DirectedControllerSynthesisNonBlocking.HeuristicMode.TrainedAgent;
        FeatureBasedExplorationHeuristic.model_path = model_path;
        DCSWithFeatures.readLabels(labels_path);

        TransitionSystemDispatcher.hcs(c.getFirst(), new LTSOutput() {
            public void out(String str) {System.out.print(str);}
            public void outln(String str) { System.out.println(str);}
            public void clearOutput() {}
        }, false);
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

    public void printFeatures(){
        System.out.println("--------------------------");
        System.out.println(explorationFrontier.size()+" "+ActionWithFeatures.nfeatures);
        for (ActionWithFeatures<State, Action> stateAction : explorationFrontier) {
            System.out.println(stateAction.toString());
        }
    }

    void printValues(FloatBuffer values){
        values.position(0);
        for(int i = 0; i < values.limit(); i++){
            System.out.println(values.get());
        }
    }

    void printFrontier(){
        System.out.println("Frontier: ");
        for(ActionWithFeatures<State, Action> action : explorationFrontier){
            System.out.println(action);
        }
    }

    private static boolean optToBool(CmdLineParser cmdParser, CmdLineParser.Option opt){
        Boolean b = (Boolean)cmdParser.getOptionValue(opt);
        return b != null && b;
    }

    public static void main(String[] args) {
        CmdLineParser cmdParser= new CmdLineParser();
        CmdLineParser.Option filename = cmdParser.addStringOption('i', "file");
        CmdLineParser.Option model_path = cmdParser.addStringOption('m', "model");
        CmdLineParser.Option labels_path = cmdParser.addStringOption('l', "labels");
        CmdLineParser.Option ra_feature = cmdParser.addBooleanOption('r', "ra_feature");
        CmdLineParser.Option context_features = cmdParser.addBooleanOption('c', "context_features");
        CmdLineParser.Option state_labels = cmdParser.addBooleanOption('s', "state_labels");
        CmdLineParser.Option just_explored_feature = cmdParser.addBooleanOption('j', "just_explored");
        CmdLineParser.Option debug = cmdParser.addBooleanOption('d', "debug");
        CmdLineParser.Option nk_feature = cmdParser.addBooleanOption('n', "nk");
        CmdLineParser.Option prop_feature = cmdParser.addBooleanOption('p', "prop");
        CmdLineParser.Option visits_feature = cmdParser.addBooleanOption('v', "visits_feature");

        try {
            cmdParser.parse(args);
        } catch (CmdLineParser.OptionException e) {
            System.out.println("Invalid option: " + e.getMessage() + "\n");
            System.exit(0);
        }

        String filenameValue = (String)cmdParser.getOptionValue(filename);
        String model_pathValue = (String)cmdParser.getOptionValue(model_path);
        String labels_pathValue = (String)cmdParser.getOptionValue(labels_path);

        DCSWithFeatures.using_ra_feature = optToBool(cmdParser, ra_feature);
        DCSWithFeatures.using_context_features = optToBool(cmdParser, context_features);
        DCSWithFeatures.using_state_labels = optToBool(cmdParser, state_labels);
        DCSWithFeatures.using_je_feature = optToBool(cmdParser, just_explored_feature);
        DCSWithFeatures.using_nk_feature = optToBool(cmdParser, nk_feature);
        DCSWithFeatures.using_prop_feature = optToBool(cmdParser, prop_feature);
        DCSWithFeatures.using_visits_feature = optToBool(cmdParser, visits_feature);
        DCSWithFeatures.set_features();
        FeatureBasedExplorationHeuristic.debugging = optToBool(cmdParser, debug);

        if(DCSWithFeatures.using_nk_feature){
            String[] s = filenameValue.split("-");
            int n = Integer.parseInt(s[s.length - 2]);
            int k = Integer.parseInt(s[s.length -1].split("\\.")[0]);
            DCSWithFeatures.problem_n = n;
            DCSWithFeatures.problem_k = k;
        }

        assert filenameValue != null;
        assert model_pathValue != null;
        assert labels_pathValue != null;
        try {
            synthesize(filenameValue, model_pathValue, labels_pathValue);
        } catch (OutOfMemoryError e){
            System.out.println("OutOfMem error during exploration");
        }
    }
}

