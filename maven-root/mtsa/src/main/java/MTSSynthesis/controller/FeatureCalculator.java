package MTSSynthesis.controller;

import MTSSynthesis.controller.gr.GRGameSolver;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSSynthesis.controller.model.Rank;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.lts.CompactState;
import ltsa.ui.EnvConfiguration;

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
    private final String[] header;

    private List<String> features = new ArrayList<>();

    public FeatureCalculator(MTS<S, A> plant_mts, ControllerGoal<A> goal, GRGameSolver<S> grSolver) {
        this.plant = (MTSImpl<S, A>) plant_mts;
        this.goal = goal;
        this.grSolver = grSolver;

        this.plantStatesToComponentsSubmachines = plant.statesToComponentsSubmachines;
        this.plantComponents = plant.components;
        this.plantStatesToComponentStates = plant.statesToComponentStates;

        // add plantStatesToComponentStates for state "-1" (deadlock) to avoid null pointer exceptions
        int cant = plantStatesToComponentStates.get(plant.getInitialState().hashCode()).length;
        int[] deadlock = new int[cant];
        Arrays.fill(deadlock, -1);
        this.plantStatesToComponentStates.put(-1, deadlock);

        // queremos armar una tabla
        // | state | action | child | rank | abstract_state (roles) | abstract_action (no index) | abstract_child (roles) | feature1 | feature2 | ... | featureN |
        List<List<String>> rows = new ArrayList<>();

        header = new String[]{"state", "action", "child",
                "state_rank", "child_rank",
                "abstract_state", "abstract_action", "abstract_child",
                "state_comp_states", "child_comp_states", // this might be counter-productive because it changes when scaling
                "is_controllable_action", "action_has_index",
                "child_is_deadlock", "is_uncontrollable_state", "is_uncontrollable_child",
        };

        for (S state : plant.getStates()){
            if (isDeadlock(state)) rows.add(getDeadlockStateInfo(state));

            for (Pair<A, S> transition : plant.getTransitions(state, MTS.TransitionType.REQUIRED)) {
                A action = transition.getFirst();
                S child = transition.getSecond();
                rows.add(getTransitionInfo(state, action, child));
            }
        }

        this.outputInfo = rows;
    }

    private List<String> getTransitionInfo(S state, A action, S child) {
        List<String> row = new ArrayList<>();
        row.add(state.toString()); // state
        row.add(action.toString());
        row.add(child.toString());

        row.add(getRanksInfo(state)); // state rank para el RankingBasedAbstraction
        row.add(getRanksInfo(child)); // child rank para ML

        // Abstractions:
        String[] stateRoles = plantStatesToComponentsSubmachines.get(state.hashCode());
        row.add("\""+Arrays.toString(stateRoles)+"\""); // abstract_state (ROLES)

        String actionWithoutIndex = action.toString().replaceAll("\\d", "");
        row.add(actionWithoutIndex); // abstract_action (no index)

        String[] childRoles = plantStatesToComponentsSubmachines.get(child.hashCode());
        row.add("\""+Arrays.toString(childRoles)+"\""); // abstract_child (ROLES)

        // "extra" features:
        row.add("\""+Arrays.toString(plantStatesToComponentStates.get(((Long) state).intValue()))+"\""); // state_comp_states
        row.add("\""+Arrays.toString(plantStatesToComponentStates.get(((Long) child).intValue()))+"\""); // child_comp_states

        row.add(goal.getControllableActions().contains(action) ? "true" : "false"); // is controllable action
        row.add(action.toString().matches(".*\\d.*") ? "true" : "false"); // action has index

        row.add(isDeadlock(child) ? "true" : "false"); // child is deadlock
        row.add(grSolver.getGame().isUncontrollable(state) ? "true" : "false"); // is uncontrollable state
        row.add(grSolver.getGame().isUncontrollable(child) ? "true" : "false"); // is uncontrollable child

        return row;
    }

    private List<String> getDeadlockStateInfo(S state){
        List<String> row = new ArrayList<>();
        row.add(state.toString());
        row.add("null"); // action //TODO create a row class/dict or a way to resolve this nulls automatically when adding new columns
        row.add("null"); // child
        row.add(getRanksInfo(state)); // state_rank
        row.add("null"); // child_rank
        String[] stateRoles = plantStatesToComponentsSubmachines.get(state.hashCode());
        row.add("\""+Arrays.toString(stateRoles)+"\"");
        row.add("null"); // abstract_action
        row.add("null"); // abstract_child
        row.add("\""+Arrays.toString(plantStatesToComponentStates.get(state.hashCode()))+"\"");
        row.add("null"); // child_comp_states
        row.add("null"); // is controllable action
        row.add("null"); // action has index
        row.add("null"); // child is deadlock
        row.add("null"); // is uncontrollable state //deadlock is uncontrollable?
        row.add("null"); // is uncontrollable child
        return row;
    }

    private String getRanksInfo(S state) {
        ArrayList<Rank> ranks = grSolver.getAllRanks(state);
        if(ranks == null) {
            return "[]";
        }else{
            StringBuilder ranksString = new StringBuilder("[");
            for (Rank rank : ranks) {
                if (rank.isInfinity()){
                    String rankString = rank.toString();
                    // replace its value (the number after 'value:') with -1 (representing infinity)
                    rankString = rankString.replaceAll("value: \\d+", "value: -1");
                    ranksString.append(rankString).append(", ");
                }
            }
            return "\""+ ranks +"\"";
        }
    }

    private boolean isDeadlock(S state) {
        return plant.getTransitions(state, MTS.TransitionType.REQUIRED).isEmpty();
    }

    public void outputCsvWithFeatures() {
        // output to a csv file for now
        String openFileName = EnvConfiguration.getInstance().getOpenFileName().split("\\.")[0];
        try (FileWriter writer = new FileWriter(openFileName + "_features.csv")) {
            writer.append(String.join(",", Arrays.asList(header)));
            writer.write("\n");
            for (List<String> row : outputInfo) {
                writer.write(String.join(",", row));
                writer.write("\n");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
