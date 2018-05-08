package MTSExploration;

import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.LTSOutput;

import java.util.ArrayList;
import java.util.List;

public interface MTSControlProblem {

    LTS<Long, String> solve(MTS<Long, String> mts, GRControllerGoal<String> goal);

    LTS<Long, String> solveAllProblem(MTS<Long, String> mts, GRControllerGoal<String> goal);

    LTS<Long, String> solveNoneProblem(MTS<Long, String> mts, GRControllerGoal<String> goal);

    MTS<Long, String> getPlant(MTS<Long, String> mts, GRControllerGoal<String> goal);


}
