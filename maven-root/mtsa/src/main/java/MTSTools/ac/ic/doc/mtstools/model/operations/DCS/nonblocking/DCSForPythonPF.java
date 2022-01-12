package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Random;

import static java.lang.Integer.max;
import static org.junit.Assert.*;

/**
 * This class can be used from python with jpype
 */
public class DCSForPythonPF extends DCSForPython {

    int l;
    int dummyActions;
    public ArrayList<Pair<Compostate<Long, String>, HAction<Long, String>>> actions;
    private final FloatBuffer boxFeaturesBuffer;
    private final ByteBuffer binaryFeaturesBuffer;
    Random rand = new Random();

    public DCSForPythonPF(int l, FloatBuffer boxFeaturesBuffer, ByteBuffer binaryFeaturesBuffer) {
        super();
        this.l = l;
        this.actions = new ArrayList<>(l);
        this.boxFeaturesBuffer = boxFeaturesBuffer;
        this.binaryFeaturesBuffer = binaryFeaturesBuffer;
    }

    public void getActions() {
        assertTrue("Empty frontier", explorationFrontier.size() > 0);
        actions.clear();
        while(actions.size() < l && explorationFrontier.size() > 0){
            int idx = rand.nextInt(explorationFrontier.size());
            if(explorationFrontier.get(idx).getFirst().isStatus(Status.NONE)){
                actions.add(efficientRemove(idx)); // fixme: this should be done more efficiently
            } else {
                removeFromFrontier(idx);
            }
        }
        assertTrue("No good actions found", actions.size() != 0);
        dummyActions = max(this.l - actions.size(), 0);
        for (int i = 0; i < dummyActions; i++) {
            actions.add(actions.get(rand.nextInt(actions.size())));
        }
        assertEquals("Actions size was not l", actions.size(), this.l);
        getFeatures();
    }

    private void getFeatures() {
        boxFeaturesBuffer.clear();
        binaryFeaturesBuffer.clear();
        for (Pair<Compostate<Long, String>, HAction<Long, String>> stateAction : actions) {
            Compostate<Long, String> state = stateAction.getFirst();
            HAction<Long, String> action = stateAction.getSecond();

            binaryFeaturesBuffer.put((byte) (stateAction.getSecond().isControllable() ? 1 : 0));

            Compostate<Long, String> child = this.dcs.compostates.get(this.dcs.getChildStates(state, action));

            if (child != null) {
                binaryFeaturesBuffer.put(toByte(child.isStatus(Status.GOAL)));
                binaryFeaturesBuffer.put(toByte(child.isStatus(Status.ERROR)));
                binaryFeaturesBuffer.put(toByte(child.isStatus(Status.NONE)));
                binaryFeaturesBuffer.put(toByte(child.marked));
                binaryFeaturesBuffer.put(toByte(child.getTransitions().size() > 0));
                if (child.getTransitions().size() > 0) {
                    boxFeaturesBuffer.put(((float) child.uncontrollableTransitions) / child.getTransitions().size());
                    boxFeaturesBuffer.put(((float) child.unexploredTransitions) / child.getTransitions().size());
                } else {
                    boxFeaturesBuffer.put(0.0f);
                    boxFeaturesBuffer.put(0.0f);
                }
            } else {
                binaryFeaturesBuffer.put((byte) 0);
                binaryFeaturesBuffer.put((byte) 0);
                binaryFeaturesBuffer.put((byte) 0);
                binaryFeaturesBuffer.put((byte) 0);
                binaryFeaturesBuffer.put((byte) 1); // si no está explorado, asumimos que no es deadlock
                boxFeaturesBuffer.put(1.0f); // asumimos todas no controlables
                boxFeaturesBuffer.put(1.0f); // todas no exploradas
            }
            boxFeaturesBuffer.put(1.0f / ((float) state.getDepth() + 1));
            boxFeaturesBuffer.put(((float) state.unexploredTransitions) / state.getTransitions().size());
        }
    }

    public void expandAction(int idx) {
        super.expandAction(idx);
        assertTrue("All actions are dummy", dummyActions < this.l);
        Pair<Compostate<Long, String>, HAction<Long, String>> selected = actions.get(idx);
        for (int i = 0; i < this.l - dummyActions; i++) {
            Pair<Compostate<Long, String>, HAction<Long, String>> stateAction = actions.get(i);
            if (stateAction != selected) {
                explorationFrontier.add(stateAction);
            }
        }
        updateUnexploredTransitions(selected.getFirst(), selected.getSecond());
        dcs.expand(selected.getFirst(), selected.getSecond());
        if (dcs.isFinished()) {
            dcs.statistics.end();
        } else {
            getActions();
        }
    }

    public boolean somethingLeftToExplore(){
        fail("Should not be used");
        return false;
    }

    public boolean isFinished() {
        return dcs.isFinished();
    }

    public static void main(String[] args) {
        // This main is for testing purposes only
        int l = 10;
        DCSForPythonPF env = new DCSForPythonPF(l, ByteBuffer.allocateDirect(4 * 4 * l).asFloatBuffer(), ByteBuffer.allocateDirect(6 * l));
        Random rand = new Random();

        for(int i = 0; i < 2000; i++){
            env.startSynthesis("AT", 2, 2, "../../../learningsynthesis/");
            while (!env.isFinished()) {
                env.expandAction(rand.nextInt(l));
            }
        }
    }
}
