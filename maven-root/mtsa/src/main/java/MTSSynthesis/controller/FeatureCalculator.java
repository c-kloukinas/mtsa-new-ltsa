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
    private final HashMap<StrategyState<S, Integer>, GRRank> rankMap;
    private final Set<StrategyState<S, Integer>> states;
    private final Map<Integer, String[]> plantStatesToComponentsSubmachines;
    private final CompactState[] plantComponents;
    private final Map<Integer, int[]> plantStatesToComponentStates;

    private List<String> features = new ArrayList<>();

    public FeatureCalculator(MTS<S, A> plant, ControllerGoal<A> goal, HashMap<StrategyState<S, Integer>, GRRank> rankMap, CompactState controller) {
        this.plant = plant;
        this.goal = goal;
        this.rankMap = rankMap;
        this.states = rankMap.keySet(); // TODO encontrar la manera de relacionar StrategyState con estados de la planta

        assert controller.components.length > 0; // controller should have at least one component
        //controller.components[0] == "Plant"
        this.plantStatesToComponentsSubmachines = controller.components[0].statesToComponentsSubmachines;
        this.plantComponents = controller.components;
        this.plantStatesToComponentStates = controller.statesToComponentStates;

        // queremos armar una tabla
        // | state | action | child | rank | abstract_state (roles) | abstract_action (no index) | abstract_succ (roles) | feature1 | feature2 | ... | featureN |
        List<List<String>> rows = new ArrayList<>();
        for (StrategyState<S, Integer> state : states) { // TODO ojo, state tiene que ser estado de la planta, no de la estrategia?
            for (Pair<A, S> transition : plant.getTransitions(state.getState(), MTS.TransitionType.REQUIRED)) {
                List<String> row = new ArrayList<>();
                row.add(state.getState().toString());

                A action = transition.getFirst();
                S child = transition.getSecond();
                row.add(action.toString());
                row.add(child.toString());

                GRRank rank = rankMap.get(state); // TODO es el ranking del state o del child? como obtenemos el StrategyState del child?
                row.add(rank.toString());
                rows.add(row);

                // TODO ROLES, para obtener los roles necesitamos que sea desde un estado de la planta, no de la estrategia
            }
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
