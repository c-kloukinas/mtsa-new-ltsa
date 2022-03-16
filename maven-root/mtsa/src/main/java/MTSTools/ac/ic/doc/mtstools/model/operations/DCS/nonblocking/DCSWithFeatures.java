package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HEstimate;

import java.nio.FloatBuffer;
import java.util.LinkedList;
import java.util.List;

public class DCSWithFeatures<State, Action> {

    FloatBuffer input_buffer;
    DirectedControllerSynthesisNonBlocking<State, Action> dcs;
    public static int maxRecommendations = 3;

    DCSWithFeatures(DirectedControllerSynthesisNonBlocking<State, Action> dcs){
        this.dcs = dcs;
    }

    public void setFeaturesBuffer(FloatBuffer featuresBuffer){
        this.input_buffer = featuresBuffer;
    }

    public void setHeuristic(ExplorationHeuristic<State, Action> heuristic){
        this.dcs.heuristic = heuristic;
    }

    public void clearBuffer(){
        this.input_buffer.clear();
    }

    private static float toFloat(boolean b) {
        return b ? 1.0f : 0.0f;
    }

    public boolean isFinished(){
        return this.dcs.isFinished();
    }

    public static int getNumberOfFeatures(){
        return 12;
    }

    public void getActionFeatures(Pair<Compostate<State, Action>, HAction<State, Action>> stateAction,
                                  LinkedList<Pair<HEstimate<State, Action>, Pair<Compostate<State, Action>, HAction<State, Action>>>> bestActionsRA){
        Compostate<State, Action> state = stateAction.getFirst();
        HAction<State, Action> action = stateAction.getSecond();

        List<State> childStates = this.dcs.getChildStates(state, action);
        Compostate<State, Action> child = this.dcs.compostates.get(childStates);

        boolean childMarked = true;
        for (int lts = 0; childMarked && lts < this.dcs.ltssSize; ++lts)
            childMarked = this.dcs.defaultTargets.get(lts).contains(childStates.get(lts));

        float rank = maxRecommendations;
        for(Pair<HEstimate<State, Action>, Pair<Compostate<State, Action>, HAction<State, Action>>> best : bestActionsRA){
            if(stateAction == best.getSecond()){
                this.input_buffer.put(rank);
                break;
            }
            rank -= 1.0f;
        }
        if(rank == 0){
            this.input_buffer.put(rank);
        }

        this.input_buffer.put(toFloat(action.isControllable()));
        this.input_buffer.put(1.0f / ((float) state.getDepth() + 1));
        this.input_buffer.put(((float) state.unexploredTransitions) / state.getTransitions().size());
        this.input_buffer.put(toFloat(state.marked));
        this.input_buffer.put(toFloat(childMarked));

        if (child != null) {
            this.input_buffer.put(toFloat(child.isStatus(Status.GOAL)));
            this.input_buffer.put(toFloat(child.isStatus(Status.ERROR)));
            this.input_buffer.put(toFloat(child.isStatus(Status.NONE)));
            this.input_buffer.put(toFloat(child.getTransitions().size() == 0));
            this.input_buffer.put(((float) child.uncontrollableTransitions) / (child.getTransitions().size()+1));
            this.input_buffer.put(((float) child.unexploredTransitions) / (child.getTransitions().size()+1));
        } else {
            this.input_buffer.put(0.0f);
            this.input_buffer.put(0.0f);
            this.input_buffer.put(0.0f);
            this.input_buffer.put(0.0f); // we assume that it is not deadlock
            this.input_buffer.put(0.5f); // we assume that half of the actions are controllable
            this.input_buffer.put(1.0f); // all actions are unexplored
        }
    }

    public FloatBuffer getAvailableActions(int n){
        this.input_buffer.position(0);
        this.input_buffer.limit(n*getNumberOfFeatures());
        return this.input_buffer.slice();
    }
}
