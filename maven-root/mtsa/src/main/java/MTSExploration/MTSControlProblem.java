package MTSExploration;

import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.LTSOutput;

import java.util.ArrayList;
import java.util.List;

public interface MTSControlProblem {
    public MTSControlProblemAnswer solve(MTS<Long, String> mts, GRControllerGoal<String> goal, List<String> currentTrace);
}
