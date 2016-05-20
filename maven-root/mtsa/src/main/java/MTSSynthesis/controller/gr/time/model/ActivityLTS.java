package MTSSynthesis.controller.gr.time.model;

import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.Set;

/**
 * Created by ezecastellano on 20/05/16.
 */
public interface ActivityLTS<S,A> extends LTS<S,A> {
    boolean setRunningActivities(S state, Set<Activity<A>> activities);
    Set<Activity<A>> getRunningActivitiesFrom(S state);
    boolean addState(S s, Set<Activity<A>> activities);
}
