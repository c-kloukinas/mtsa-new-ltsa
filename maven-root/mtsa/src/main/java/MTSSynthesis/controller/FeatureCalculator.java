package MTSSynthesis.controller;

import MTSSynthesis.controller.gr.GRGameSolver;
import MTSSynthesis.controller.gr.GRRank;
import MTSSynthesis.controller.gr.StrategyState;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSSynthesis.controller.model.Rank;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.lts.CompactState;

import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

public class FeatureCalculator<S, A> {

    private final MTSImpl<S, A> plant;
    private final ControllerGoal<A> goal;
    private final Map<Integer, String[]> plantStatesToComponentsSubmachines;
    private final CompactState[] plantComponents;
    private final Map<Integer, int[]> plantStatesToComponentStates;
    private final List<List<String>> outputInfo;
    private final GRGameSolver<S> grSolver;

    private List<String> features = new ArrayList<>();

    public FeatureCalculator(MTS<S, A> plant_mts, ControllerGoal<A> goal, GRGameSolver<S> grSolver, CompactState controller) {
        this.plant = (MTSImpl<S, A>) plant_mts;
        this.goal = goal;
        this.grSolver = grSolver;

        this.plantStatesToComponentsSubmachines = plant.statesToComponentsSubmachines;
        this.plantComponents = plant.components;
        this.plantStatesToComponentStates = plant.statesToComponentStates;

        // queremos armar una tabla
        // | state | action | child | rank | abstract_state (roles) | abstract_action (no index) | abstract_child (roles) | feature1 | feature2 | ... | featureN |
        List<List<String>> rows = new ArrayList<>();

        for (S state : plant.getStates()){

            if (plant.getTransitions(state, MTS.TransitionType.REQUIRED).isEmpty()) { // deadlock states
                // TODO make a method to create a row
                List<String> row = new ArrayList<>();
                row.add(state.toString());
                row.add("null"); // action
                row.add("null"); // child
                ArrayList<Rank> ranks = grSolver.getAllRanks(state);
                if(ranks == null) {
                    row.add("[]");
                }else{
                    row.add("\""+ ranks +"\"");
                }
                String[] stateRoles = plantStatesToComponentsSubmachines.get(state.hashCode());
                row.add("\""+Arrays.toString(stateRoles)+"\"");
                row.add("null"); // abstract_action
                row.add("null"); // abstract_child
                row.add("\""+Arrays.toString(plantStatesToComponentStates.get(state.hashCode()))+"\"");
                row.add("null"); // child_comp_states
                rows.add(row);
            }

            for (Pair<A, S> transition : plant.getTransitions(state, MTS.TransitionType.REQUIRED)) {
                List<String> row = new ArrayList<>();
                row.add(state.toString());

                A action = transition.getFirst();
                S child = transition.getSecond();
                row.add(action.toString());
                row.add(child.toString());

                ArrayList<Rank> ranks = grSolver.getAllRanks(child);;
                if(ranks == null) {
                    row.add("[]");
                }else{
                    row.add("\""+ ranks +"\"");
                }

                String[] stateRoles = plantStatesToComponentsSubmachines.get(state.hashCode());
                row.add("\""+Arrays.toString(stateRoles)+"\"");

                // TODO abstract the action (remove index if any)
                row.add(action.toString());

                String[] childRoles = plantStatesToComponentsSubmachines.get(child.hashCode());
                row.add("\""+Arrays.toString(childRoles)+"\"");

                row.add("\""+Arrays.toString(plantStatesToComponentStates.get(state.hashCode()))+"\"");
                row.add("\""+Arrays.toString(plantStatesToComponentStates.get(child.hashCode()))+"\"");

                rows.add(row);
            }
        }

        this.outputInfo = rows;
    }

    public void outputCsvWithFeatures() {
        // output to a csv file for now
        try (FileWriter writer = new FileWriter("features.csv")) {
            writer.append("state,action,child,rank,abstract_state,abstract_action,abstract_child," +
                    "state_comp_states,child_comp_states\n");
            for (List<String> row : outputInfo) {
                writer.write(String.join(",", row));
                writer.write("\n");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
