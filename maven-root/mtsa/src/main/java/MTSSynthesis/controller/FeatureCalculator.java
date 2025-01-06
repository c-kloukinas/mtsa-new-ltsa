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
import java.util.AbstractMap.SimpleEntry;

public class FeatureCalculator<S, A> {

    private final MTSImpl<S, A> plant;
    private final ControllerGoal<A> goal;
    private final CompactState[] plantComponents;
    private final HashMap<AbstractMap.SimpleEntry<Integer, Integer>, int[]> plantStatePlusActionToComponentStates;
    public HashMap<Integer, int[]> plantStateToComponentStates;
    private final List<List<String>> outputInfo;
    private final GRGameSolver<S> grSolver;
    private final String[] header;

    private List<String> features = new ArrayList<>();

    public FeatureCalculator(MTS<S, A> plant_mts, ControllerGoal<A> goal, GRGameSolver<S> grSolver) {
        this.plant = (MTSImpl<S, A>) plant_mts;
        this.goal = goal;
        this.grSolver = grSolver;

        this.plantComponents = plant.getComponents();
        this.plantStatePlusActionToComponentStates = plant.getStatePlusActionToComponentStates();
        this.plantStateToComponentStates = plant.getStateToComponentStates();

        // queremos armar una tabla
        // | state | action | child | rank | abstract_state (roles) | abstract_action (no index) | abstract_child (roles) | feature1 | feature2 | ... | featureN |
        List<List<String>> rows = new ArrayList<>();

        header = new String[]{"state", "action", "child",
                "state_rank", "child_rank",
                "abstract_state", "action", "abstract_child",
                "state_comp_states", "child_comp_states",
                "is_controllable_action", "action_has_index",
                "child_is_deadlock", "is_uncontrollable_state", "is_uncontrollable_child",
        };

        for (S state : plant.getStates()){
//            if (isDeadlock(state)) rows.add(getDeadlockStateInfo(state));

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
        String[] stateRoles = getRolesForState(state);
        row.add("\""+Arrays.toString(stateRoles)+"\""); // abstract_state (ROLES)

        // String actionWithoutIndex = action.toString().replaceAll("\\d", ""); // abstract_action (no index)
        row.add(action.toString()); // action

        String[] childRoles = getRolesForChild(state, action, child);
        row.add("\""+Arrays.toString(childRoles)+"\""); // abstract_child (ROLES)

        // "extra" features:
        row.add("\""+Arrays.toString(plantStatePlusActionToComponentStates.get(((Long) state).intValue()))+"\""); // state_comp_states
        row.add("\""+Arrays.toString(plantStatePlusActionToComponentStates.get(((Long) child).intValue()))+"\""); // child_comp_states

        row.add(goal.getControllableActions().contains(action) ? "true" : "false"); // is controllable action
        row.add(action.toString().matches(".*\\d.*") ? "true" : "false"); // action has index

        row.add(isDeadlock(child) ? "true" : "false"); // child is deadlock
        row.add(grSolver.getGame().isUncontrollable(state) ? "true" : "false"); // is uncontrollable state
        row.add(grSolver.getGame().isUncontrollable(child) ? "true" : "false"); // is uncontrollable child

        return row;
    }

    private String[] getRolesForChild(S state, A action, S child) {
        int[] componentStates;
        // if child is a deadlock state get the component states from the plantStatePlusActionToComponentStates
        if (isDeadlock(child)) {
            SimpleEntry<Integer, Integer> key = new SimpleEntry<>((Integer) state, (Integer) action);
            componentStates = plantStatePlusActionToComponentStates.get(key);
        } else {
            componentStates = plantStateToComponentStates.get((Integer) child);
        }
        assert componentStates != null;
        return getRolesForComponentStates(componentStates);
    }

    private String[] getRolesForState(S state) {
        int[] componentStates = plantStateToComponentStates.get((Integer) state);
        assert componentStates != null;
        return getRolesForComponentStates(componentStates);
    }

    private String[] getRolesForComponentStates(int[] componentStates) {
        List<String> roles = new ArrayList<>();
        for (int i = 0; i < componentStates.length; i++) {
            CompactState component = plantComponents[i];
            int state = componentStates[i];
            if (component.getStateToSubmachine() != null) {
                roles.add(component.getStateToSubmachine().get(state));
            } else {
                System.err.println("WARNING: stateToSubmachine for component " + component.name + " is null.");
            }
        }
        return roles.toArray(new String[0]);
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
