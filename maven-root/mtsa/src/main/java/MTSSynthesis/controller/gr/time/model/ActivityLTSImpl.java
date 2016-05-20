package MTSSynthesis.controller.gr.time.model;

import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;

import java.util.*;

/**
 * Created by ezecastellano on 19/05/16.
 */
public class ActivityLTSImpl<S,A> extends LTSImpl<S,A> implements ActivityLTS<S,A> {
    ActivityDefinitions<A> activityDefinitions;
    Map<S,Set<Activity<A>>> runningActivities;


    protected ActivityLTSImpl(ActivityDefinitions<A> activityDefinitions){
        this.activityDefinitions = activityDefinitions;
        this.runningActivities = new HashMap<S,Set<Activity<A>>>();
    }

    public ActivityLTSImpl(S initialState,ActivityDefinitions<A> activityDefinitions){
        super(initialState);
        this.activityDefinitions = activityDefinitions;
        this.runningActivities = new HashMap<S,Set<Activity<A>>>();
    }

    public Set<Activity<A>> getRunningActivitiesFrom(S state){
        if(runningActivities.get(state)!=null)
            return runningActivities.get(state);
        else
            return new HashSet<Activity<A>>();
    }

    public boolean setRunningActivities(S state, Set<Activity<A>> activities){
        if(activityDefinitions.getActivities().containsAll(activities)){
            runningActivities.put(state,activities);
            return true;
        }
        return false;
    }

    public boolean addState(S state, Set<Activity<A>> activities){
        if(activityDefinitions.getActivities().containsAll(activities)){
            super.addState(state);
            runningActivities.put(state,activities);
            return true;
        }
        return false;
    }

    @Override
    protected void removeStates(Collection<S> unreachableStates) {
        this.removeTransitions(unreachableStates);
        this.removeRunningActivities(unreachableStates);
        this.getInternalState().removeAll(unreachableStates);
    }

    protected void removeRunningActivities(Collection<S> unreachableStates){
        for(S state: unreachableStates){
            runningActivities.remove(state);
        }
    }
}
