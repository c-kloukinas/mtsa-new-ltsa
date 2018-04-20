package MTSExploration;

import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.LTSOutput;

import java.util.ArrayList;
import java.util.List;

public interface MTSControlProblem {
    //MTSControlProblemAnswer solve(MTS<State, Action> mts, GRControllerGoal<Action> goal);

    LTS<Long, String> solve(MTS<Long, String> mts, GRControllerGoal<String> goal);
}
