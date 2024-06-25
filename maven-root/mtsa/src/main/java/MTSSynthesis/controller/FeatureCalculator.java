package MTSSynthesis.controller;

import MTSSynthesis.controller.gr.GRRank;
import MTSSynthesis.controller.gr.StrategyState;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;

import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

public class FeatureCalculator<S, A> {

    private final MTS<S, A> plant;
    private final ControllerGoal<A> goal;
    private final HashMap<StrategyState<S, Integer>, GRRank> rankMap;
    private final Set<StrategyState<S, Integer>> states;

    private List<String> features = new ArrayList<>();

    public FeatureCalculator(MTS<S, A> plant, ControllerGoal<A> goal, HashMap<StrategyState<S, Integer>, GRRank> rankMap) {
        this.plant = plant;
        this.goal = goal;
        this.rankMap = rankMap;
        this.states = rankMap.keySet();

        // queremos armar una tabla
        // | state | action | child | rank | abstract_state (roles) | abstract_action (no index) | abstract_succ (roles) | feature1 | feature2 | ... | featureN |
        List<List<String>> rows = new ArrayList<>();
        for (StrategyState<S, Integer> state : states) {
            List<String> row = new ArrayList<>();
            for (Pair<A, S> transition : plant.getTransitions(state.getState(), MTS.TransitionType.REQUIRED)) {
                A action = transition.getFirst();
                S child = transition.getSecond();

                GRRank rank = rankMap.get(state);
            }
            rows.add(row);
        }

    }

    public void outputCsvWithFeatures() {
        // output to a file for now
        try (FileWriter writer = new FileWriter("out/ranking.csv")) { // TODO nombre temporal
            writer.append("state;rank\n");
            for (Map.Entry<StrategyState<S, Integer>, GRRank> entry : rankMap.entrySet()) {
                StrategyState<S, Integer> state = entry.getKey();
                GRRank rank = entry.getValue();
                writer.append(state.getState().toString())
                        .append(';')
                        .append(rank.toString())
                        .append('\n');
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
