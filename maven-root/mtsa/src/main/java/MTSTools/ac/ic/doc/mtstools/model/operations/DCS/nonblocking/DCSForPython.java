package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Objects;
import java.util.Random;

import ai.onnxruntime.OrtException;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;

import static org.junit.Assert.*;

/** This class can be used from python with jpype */
public class DCSForPython {

    private final String inputStartingDirectory;
    int n;
    int k;
    String problem;
    private FeatureBasedExplorationHeuristic<Long, String> heuristic;
    private DirectedControllerSynthesisNonBlocking<Long, String> dcs;
    public FloatBuffer input_buffer;

    public DCSForPython(String inputStartingDirectory, String labels_path, int max_frontier, boolean ra_feature,
                        boolean context_features, int state_labels, boolean je_features, boolean nk_features,
                        boolean prop_feature, boolean visits_feature){
        this.inputStartingDirectory = inputStartingDirectory;
        DCSWithFeatures.using_ra_feature = ra_feature;
        DCSWithFeatures.using_context_features = context_features;
        DCSWithFeatures.state_labels_n = state_labels;
        DCSWithFeatures.using_je_feature = je_features;
        DCSWithFeatures.using_nk_feature = nk_features;
        DCSWithFeatures.using_prop_feature = prop_feature;
        DCSWithFeatures.using_visits_feature = visits_feature;
        FeatureBasedExplorationHeuristic.max_frontier = max_frontier;

        if(Objects.equals(labels_path, "mock"))
            DCSWithFeatures.readLabels("mock");
        else
            DCSWithFeatures.readLabels(inputStartingDirectory + labels_path);

        DCSWithFeatures.set_features();

        ByteBuffer bb = ByteBuffer.allocateDirect(ActionWithFeatures.nfeatures*4*max_frontier);
        bb.order(ByteOrder.nativeOrder());
        this.input_buffer = bb.asFloatBuffer();
    }

    /** restarts synthesis for a given fsp */
    public void startSynthesis(String problem, int n, int k) {
        this.n = n;
        this.k = k;
        this.problem = problem;
        DCSWithFeatures.problem_n = n;
        DCSWithFeatures.problem_k = k;

        String filename = inputStartingDirectory+"fsp/"+problem+"/"+problem+"-"+n+"-"+k+".fsp";

        Pair<CompositeState, LTSOutput> c = FeatureBasedExplorationHeuristic.compileFSP(filename);

        DirectedControllerSynthesisNonBlocking<Long, String> dcs = TransitionSystemDispatcher.hcsInteractive(c.getFirst(), c.getSecond());
        if(dcs == null) fail("Could not start DCS for the given fsp");

        FeatureBasedExplorationHeuristic.model_path = "python";
        this.heuristic = new FeatureBasedExplorationHeuristic<>(dcs);
        this.dcs = dcs;
        this.dcs.heuristic = this.heuristic;

        this.heuristic.dcs.setFeaturesBuffer(this.input_buffer);

        dcs.setupInitialState();
        this.heuristic.filterFrontier();
        this.heuristic.dcs.computeFeatures();
    }

    /*public void setFeaturesBuffer(ByteBuffer input_buffer){
        input_buffer.order(ByteOrder.nativeOrder());
        this.input_buffer = input_buffer.asFloatBuffer();
    }*/
    public FloatBuffer getBuffer(){
        return this.input_buffer;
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
        return this.heuristic.frontierSize();
    }

    public int getNumberOfFeatures(){
        return ActionWithFeatures.nfeatures;
    }

    public boolean isFinished(){
        return dcs.isFinished();
    }

    public void expandAction(int idx){
        ActionWithFeatures<Long, String> stateAction = heuristic.removeFromFrontier(idx);
        dcs.expand(stateAction.state, stateAction.action);
        if(!dcs.isFinished()){
            this.heuristic.filterFrontier();
            this.heuristic.dcs.computeFeatures();
        }
    }

    public static void main(String[] args) throws OrtException {
        // This main is for testing purposes only

        DCSForPython env = new DCSForPython("../../../Learning-Synthesis/", "labels/TA.txt", 10000, false, true, 1, true, false, true, true);
        Random rand = new Random();

        for(int i = 0; i < 10; i++){
            env.startSynthesis("TA", 2, 2);
            while (!env.isFinished()) {
                /*for(ActionWithFeatures<Long, String> action : env.heuristic.explorationFrontier){
                    System.out.println(action);
                }*/
                env.expandAction(rand.nextInt(env.frontierSize()));
            }
        }
    }
}


