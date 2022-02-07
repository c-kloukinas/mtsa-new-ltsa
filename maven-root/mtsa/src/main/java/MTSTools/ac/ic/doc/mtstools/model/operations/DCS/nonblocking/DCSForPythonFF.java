package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;

import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.Random;

import static org.junit.Assert.assertTrue;

/**
 * This class can be used from python with jpype
 */
public class DCSForPythonFF extends DCSForPython {

    private FloatBuffer featuresBuffer;

    public DCSForPythonFF() {
        super();
    }

    public void setFeaturesBuffer(FloatBuffer featuresBuffer){
        this.featuresBuffer = featuresBuffer;
    }

    public void getActions() {
        assertTrue(this.explorationFrontier.size() > 0);
        for (int i = 0; i < explorationFrontier.size();) {
            if (!explorationFrontier.get(i).getFirst().isStatus(Status.NONE)) {
                removeFromFrontier(i);
            } else {
                i++;
            }
        }
        featuresBuffer.clear();
        getFeatures();
    }

    public void getFeatures() {
        for(Pair<Compostate<Long, String>, HAction<Long, String>> stateAction : explorationFrontier) {

            Compostate<Long, String> state = stateAction.getFirst();
            HAction<Long, String> action = stateAction.getSecond();

            Compostate<Long, String> child = this.dcs.compostates.get(this.dcs.getChildStates(state, action));

            // parent features
            featuresBuffer.put(toFloat(action.isControllable()));
            featuresBuffer.put(((1.0f / ((float) state.getDepth() + 1)) - 0.5f)*2);
            featuresBuffer.put(((((float) state.unexploredTransitions) / state.getTransitions().size()) - 0.5f)*2);
            featuresBuffer.put(toFloat(state.marked));

            if (child != null) {
                featuresBuffer.put(toFloat(child.isStatus(Status.GOAL)));
                featuresBuffer.put(toFloat(child.isStatus(Status.ERROR)));
                featuresBuffer.put(toFloat(child.isStatus(Status.NONE)));
                featuresBuffer.put(toFloat(child.marked));
                featuresBuffer.put(toFloat(child.getTransitions().size() > 0));
                if (child.getTransitions().size() > 0) {
                    featuresBuffer.put(((((float) child.uncontrollableTransitions) / child.getTransitions().size()) - 0.5f)*2);
                    featuresBuffer.put(((((float) child.unexploredTransitions) / child.getTransitions().size()) - 0.5f)*2);
                } else {
                    featuresBuffer.put(0.0f);
                    featuresBuffer.put(0.0f);
                }
            } else {
                featuresBuffer.put(0.0f);
                featuresBuffer.put(0.0f);
                featuresBuffer.put(0.0f);
                featuresBuffer.put(0.0f);
                featuresBuffer.put(0.0f);
                featuresBuffer.put(0.0f);
                featuresBuffer.put(0.0f);
            }
        }
    }

    public void expandAction(int idx) {
        super.expandAction(idx);
        Pair<Compostate<Long, String>, HAction<Long, String>> stateAction = removeFromFrontier(idx);
        dcs.expand(stateAction.getFirst(), stateAction.getSecond());
        if (this.dcs.isFinished()) {
            dcs.statistics.end();
        } else {
            getActions();
        }
    }

    public static void main(String[] args) {
        // This main is for testing purposes only
        DCSForPythonFF env = new DCSForPythonFF();
        env.setFeaturesBuffer(ByteBuffer.allocateDirect(getNumberOfFeatures() * 4 * 10000).asFloatBuffer());
        Random rand = new Random();

        for(int i = 0; i < 10; i++){
            env.startSynthesis("AT", 2, 2, "../../../learningsynthesis/");
            // System.out.println(env.getPropagations());
            while (!env.isFinished()) {
                env.expandAction(rand.nextInt(env.frontierSize()));
                // System.out.println(env.getPropagations());
            }
        }
    }
}
