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

    private final FloatBuffer featuresBuffer;

    public DCSForPythonFF(FloatBuffer featuresBuffer) {
        super();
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

            featuresBuffer.put((byte) (stateAction.getSecond().isControllable() ? 1 : 0));

            Compostate<Long, String> child = this.dcs.compostates.get(this.dcs.getChildStates(state, action));

            if (child != null) {
                featuresBuffer.put(toByte(child.isStatus(Status.GOAL)));
                featuresBuffer.put(toByte(child.isStatus(Status.ERROR)));
                featuresBuffer.put(toByte(child.isStatus(Status.NONE)));
                featuresBuffer.put(toByte(child.marked));
                featuresBuffer.put(toByte(child.getTransitions().size() > 0));
                if (child.getTransitions().size() > 0) {
                    featuresBuffer.put(((float) child.uncontrollableTransitions) / child.getTransitions().size());
                    featuresBuffer.put(((float) child.unexploredTransitions) / child.getTransitions().size());
                } else {
                    featuresBuffer.put(0.0f);
                    featuresBuffer.put(0.0f);
                }
            } else {
                featuresBuffer.put((byte) 0);
                featuresBuffer.put((byte) 0);
                featuresBuffer.put((byte) 0);
                featuresBuffer.put((byte) 0);
                featuresBuffer.put((byte) 1); // si no está explorado, asumimos que no es deadlock
                featuresBuffer.put(1.0f); // asumimos todas no controlables
                featuresBuffer.put(1.0f); // todas no exploradas
            }
            featuresBuffer.put(1.0f / ((float) state.getDepth() + 1));
            featuresBuffer.put(((float) state.unexploredTransitions) / state.getTransitions().size());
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
        DCSForPythonFF env = new DCSForPythonFF(ByteBuffer.allocateDirect(10 * 4 * 10000).asFloatBuffer());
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
