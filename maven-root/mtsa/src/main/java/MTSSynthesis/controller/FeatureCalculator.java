package MTSSynthesis.controller;

import MTSSynthesis.controller.gr.GRRank;
import MTSSynthesis.controller.gr.StrategyState;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.CompactState;

import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

public class FeatureCalculator<S, A> {

    private final MTS<S, A> plant;
    private final ControllerGoal<A> goal;
    private final Map<Integer, String[]> plantStatesToComponentsSubmachines;
    private final CompactState[] plantComponents;
    private final Map<Integer, int[]> plantStatesToComponentStates;
    private final HashMap<S, GRRank> plantStatesToRanking;
    private final List<List<String>> outputInfo;

    private List<String> features = new ArrayList<>();

    public FeatureCalculator(MTS<S, A> plant, ControllerGoal<A> goal, HashMap<StrategyState<S, Integer>, GRRank> rankMap, CompactState controller) {
        this.plant = plant;
        this.goal = goal;

        this.plantStatesToRanking = new HashMap<>();
        for (StrategyState<S, Integer> strategyState : rankMap.keySet()) {
            this.plantStatesToRanking.put(strategyState.getState(), rankMap.get(strategyState));
        }

        assert controller.components.length > 0; // controller should have at least one component
        //controller.components[0] == "Plant"
        CompactState plant_compactState = controller.components[0];
        this.plantStatesToComponentsSubmachines = plant_compactState.statesToComponentsSubmachines;
        this.plantComponents = plant_compactState.components;
        this.plantStatesToComponentStates = plant_compactState.statesToComponentStates;

        // queremos armar una tabla
        // | state | action | child | rank | abstract_state (roles) | abstract_action (no index) | abstract_child (roles) | feature1 | feature2 | ... | featureN |
        List<List<String>> rows = new ArrayList<>();

        for (S state : plant.getStates()){
            for (Pair<A, S> transition : plant.getTransitions(state, MTS.TransitionType.REQUIRED)) {
                List<String> row = new ArrayList<>();
                row.add(state.toString());

                A action = transition.getFirst();
                S child = transition.getSecond();
                row.add(action.toString());
                row.add(child.toString());

                GRRank rank = plantStatesToRanking.get(state);
                row.add("\""+rank.toString()+"\"");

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
