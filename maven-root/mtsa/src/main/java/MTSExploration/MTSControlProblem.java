package MTSExploration;

import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.LTSOutput;

import java.util.ArrayList;
import java.util.List;

public interface MTSControlProblem {

    MTS<Long, String> solve(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output);

    MTS<Long, String> solveAllProblem(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output);

    MTS<Long, String> solveNoneProblem(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output);

    MTS<Long, String> getPlant(MTS<Long, String> mts, GRControllerGoal<String> goal);

    MTS<Long, String> getAllPlant(MTS<Long, String> mts, GRControllerGoal<String> goal);


}
