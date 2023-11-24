package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.*;

import ai.onnxruntime.OrtException;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import org.junit.Test;

import static org.junit.Assert.*;

/** This class can be used from python with jpype */
public class DCSForPython {
    public FeatureBasedExplorationHeuristic<Long, String> heuristic;
    public DirectedControllerSynthesisNonBlocking<Long, String> dcs;
    public FloatBuffer input_buffer;
    public DCSFeatures<Long, String> featureMaker;

    public boolean started_synthesis;
    public DCSForPython(String features_path, String labels_path, int max_frontier, CompositeState ltss_init){

        this.featureMaker = new DCSFeatures<>(features_path, labels_path, max_frontier, ltss_init);
        ByteBuffer bb = ByteBuffer.allocateDirect(featureMaker.n_features*4*max_frontier);
        bb.order(ByteOrder.nativeOrder());
        this.input_buffer = bb.asFloatBuffer();
        this.started_synthesis = false;

    }

    /** restarts synthesis for a given fsp */
    public void startSynthesis(String path) {
        String[] s = path.split("-");
        int n = Integer.parseInt(s[s.length - 2]);
        int k = Integer.parseInt(s[s.length -1].split("\\.")[0]);

        Pair<CompositeState, LTSOutput> c = FeatureBasedExplorationHeuristic.compileFSP(path);

        DirectedControllerSynthesisNonBlocking<Long, String> dcs = TransitionSystemDispatcher.hcsInteractive(c.getFirst(), c.getSecond());
        if(dcs == null) fail("Could not start DCS for the given fsp");

        this.heuristic = new FeatureBasedExplorationHeuristic<>("python", featureMaker, false);
        this.dcs = dcs;
        this.dcs.heuristic = this.heuristic;

        this.heuristic.set_nk(n, k);
        this.heuristic.setFeaturesBuffer(this.input_buffer);

        this.heuristic.startSynthesis(this.dcs);

        this.dcs.setupInitialState();
        this.heuristic.filterFrontier();
        //this.heuristic.computeFeatures();
        this.started_synthesis = false;
    }

    public FloatBuffer getBuffer(){
        return this.input_buffer;
    }

    public double getSynthesisTime(){
        return this.dcs.getStatistics().getElapsed();
    }

    public int getExpandedTransitions(){
        return this.dcs.getStatistics().getExpandedTransitions();
    }

    public boolean isExceededBudget(){
        return this.dcs.getStatistics().isExceededBudget();
    }

    public int getExpandedStates(){
        return this.dcs.getStatistics().getExpandedStates();
    }

    public int frontierSize(){
        return this.heuristic.frontierSize();
    }

    public int getNumberOfFeatures(){
        return featureMaker.n_features;
    }

    public boolean isFinished(){
        return dcs.isFinished();
    }
    public void set_initial_as_none(){
        this.dcs.initial.setStatus(Status.NONE);
        return;
    }
    public void set_compostate_as_none(Compostate c){
        c.setStatus(Status.NONE);
        return;
    }
    public Set<String> all_transition_labels(){
        if(!started_synthesis) System.out.println("Transition labels not computed yet, synthesis pending.");

        return (Set<String>) this.dcs.alphabet.actions;

    }
    public Set<String> all_transition_types(){
        return this.featureMaker.labels_idx.keySet();
    }
    public void expandAction(int idx){

        ActionWithFeatures<Long, String> stateAction = heuristic.removeFromFrontier(idx);
        dcs.expand(stateAction.state, stateAction.action);
        if(!dcs.isFinished() && this.frontierSize()>0){
            this.heuristic.filterFrontier();
            //this.heuristic.computeFeatures();
        }
        this.heuristic.lastExpandedStateAction = stateAction;
    }
    public void expandActionNoSolution(int idx){

        ActionWithFeatures<Long, String> stateAction = heuristic.removeFromFrontier(idx);
        dcs.expandNoSolution(stateAction.state, stateAction.action);
        if(!dcs.isFinished() && this.frontierSize()>0){
            this.heuristic.filterFrontier();
            //this.heuristic.computeFeatures();
        }
        this.heuristic.lastExpandedStateAction = stateAction;
    }

    public int[] lastExpandedHashes(){
        int[] hashes= {this.heuristic.lastExpandedFrom.hashCode(),
                this.heuristic.lastExpandedStateAction.action.hashCode(),
                this.heuristic.lastExpandedTo.hashCode(),
                this.heuristic.lastExpandedTo.marked? 1:0,
                this.heuristic.lastExpandedStateAction.action.isControllable()? 1:0
        };

        return hashes;
    }
    public String[] lastExpandedStringIdentifiers(){
        String[] hashes= {this.heuristic.lastExpandedFrom.toString(),
                this.heuristic.lastExpandedStateAction.action.toString(),
                this.heuristic.lastExpandedTo.toString(),
                this.heuristic.lastExpandedTo.marked? "1":"0",
                this.heuristic.lastExpandedStateAction.action.isControllable()? "1":"0"};

        return hashes;
    }

    public static void main(String[] args) throws OrtException {
        String problem = "AT";
        String FSP_path = String.format("/home/marco/Desktop/Learning-Synthesis/fsp/%s/%s-2-2.fsp", problem,problem);
        // This main is for testing purposes only
        CompositeState ltss_init = FeatureBasedExplorationHeuristic.compileFSP(FSP_path).getFirst();

        DCSForPython env = new DCSForPython("/home/marco/Desktop/MTSApy/src/deleteme_featureset.txt", String.format("/home/marco/Desktop/MTSApy/fsp/labels/%s.txt",problem),10000, ltss_init);
        env.startSynthesis(String.format("/home/marco/Desktop/MTSApy/fsp/%s/%s-2-2.fsp", problem,problem));
        env.heuristic.debugging = false;
        env.set_initial_as_none();
        int j = 0;
        while (env.frontierSize()>0){
            env.set_initial_as_none();
            if (j>=75){
                int o = 0;
            }
            env.expandActionNoSolution(0);
            var nonfront = env.heuristic.allActionsWFNoFrontier;
            var lastexp = env.heuristic.lastExpandedStateAction;
            j++;
            System.out.println(j);
            env.set_compostate_as_none(lastexp.state);



        }
        Random rand = new Random();

        for(int i = 0; i < 10; i++){
            env.startSynthesis(FSP_path);
            while (!env.isFinished()) {
                /*for(ActionWithFeatures<Long, String> action : env.heuristic.explorationFrontier){
                    System.out.println(action);
                }*/
                env.expandAction(rand.nextInt(env.frontierSize()));
            }
        }
    }
}


