package MTSSynthesis.controller;

import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.model.condition.NotFormula;
import MTSSynthesis.ar.dc.uba.util.FormulaToMarkedLTS;
import MTSSynthesis.controller.gr.GRGameSolver;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSSynthesis.controller.model.Rank;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.TraceInclusionClosure;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import ltsa.lts.CompactState;
import ltsa.ui.EnvConfiguration;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Alphabet;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.ReadyAbstraction;
import java.util.List;

import java.io.FileWriter;
import java.io.IOException;
import java.util.*;
import java.util.AbstractMap.SimpleEntry;

public class MonolithicFeatureCalculator<S, A> {
    public static String delimiterForComponentsRole = "--";

    private MTSImpl<S, A> plant;
    private ControllerGoal<A> goal;
    private GRGameSolver<S> grSolver;

    private CompactState[] plantComponents;
    private List<Map<Long, Integer>> markedDistances;
    private HashMap<AbstractMap.SimpleEntry<Integer, String>, int[]> plantStatePlusActionToComponentStates;
    public HashMap<Integer, int[]> plantStateToComponentStates;
    private List<List<String>> outputInfo;
    private String[] header;

    private HashMap<Integer, String> stateToRoles;
    private List<String> features = new ArrayList<>();

    public MonolithicFeatureCalculator() {
    }

    public void calculateFeatures() {
        if (plant == null || goal == null || grSolver == null) {
            // show a warning instead of throwing an exception
            System.err.println("Warning: Plant, goal, and GR solver must be set before calculating features.");
        }
        this.plantComponents = plant.getComponents();
        this.plantStatePlusActionToComponentStates = plant.getStatePlusActionToComponentStates();
        this.plantStateToComponentStates = plant.getStateToComponentStates();

        // set up RA
        setUpRA();


        // queremos armar una tabla
        // | state | action | successor | rank | abstract_state (roles) | abstract_action (no index) | abstract_successor (roles) | feature1 | feature2 | ... | featureN |
        List<List<String>> rows = new ArrayList<>();

        header = new String[]{"state", "action", "successor",
                "state_rank", "successor_rank",
                "abstract_state", "abstract_successor",
                "state_comp_states", "successor_comp_states",
                "state_comp_marked_distances", "successor_comp_marked_distances",
                "component_names",
                "is_controllable_action", "action_has_index",
                "successor_is_deadlock", "successor_is_error", "is_uncontrollable_state", "is_uncontrollable_successor"
        };

        stateToRoles = new HashMap<>();

        for (S state : plant.getStates()){
//            if (isDeadlock(state)) rows.add(getDeadlockStateInfo(state));

            for (Pair<A, S> transition : plant.getTransitions(state, MTS.TransitionType.REQUIRED)) {
                A actionName = transition.getFirst();
                S successor = transition.getSecond();
                rows.add(getTransitionInfo(state, actionName, successor));
            }
        }

        this.outputInfo = rows;
    }

    private void setUpRA(){
        // create the ltss arraylist by converting the plant components
        ArrayList<LTS<S, A>> ltss = new ArrayList<>();
        Set<A> actions = new HashSet<>();
        for (CompactState automata : plantComponents) {
            if (automata.isComposition()){
                ArrayList<CompactState> compStates = automata.getPrimitiveComponents();
                for (CompactState compState : compStates){
                    MTS<S, A> mts = (MTS<S, A>) AutomataToMTSConverter.getInstance().convert(compState);
                    LTS<S, A> lts = new LTSAdapter<>(mts, MTS.TransitionType.REQUIRED);
                    actions.addAll(lts.getActions());
                    ltss.add(lts);
                }
            } else {
                MTS<S, A> mts = (MTS<S, A>) AutomataToMTSConverter.getInstance().convert(automata);
                LTS<S, A> lts = new LTSAdapter<>(mts, MTS.TransitionType.REQUIRED);
                actions.addAll(lts.getActions());
                ltss.add(lts);
            }
        }

        // build default targets as in DCSGR1
        List<Set<S>> defaultTargets = DirectedControllerSynthesisGR1.buildDefaultTargets(ltss);

        ReadyAbstraction<S, A> ra = new ReadyAbstraction<>(ltss, defaultTargets, dcs.alphabet);

    }

    public MTSImpl<S, A> getPlant() {
        return plant;
    }

    public void setPlant(MTSImpl<S, A> plant) {
        this.plant = plant;
    }

    public ControllerGoal<A> getGoal() {
        return goal;
    }

    public void setGoal(ControllerGoal<A> goal) {
        this.goal = goal;
    }

    public GRGameSolver<S> getGrSolver() {
        return grSolver;
    }

    public void setGrSolver(GRGameSolver<S> grSolver) {
        this.grSolver = grSolver;
    }

    private List<String> getTransitionInfo(S state, A action, S successor) {
        Integer stateInt = castStateToInt(state);
        String actionName = action.toString();
        Integer successorInt = castStateToInt(successor);

        if(stateInt == null || successorInt == null || plantStateToComponentStates == null){
            // TODO check WHEN does this happen and fix
            return new ArrayList<>();
        }

        int[] componentStatesFrom = plantStateToComponentStates.get(stateInt);
        int[] componentStatesTo = getComponentStatesForTo(stateInt, actionName, successorInt);

        List<String> row = new ArrayList<>();
        row.add(state.toString()); // state
        row.add(actionName); // action
        row.add(successor.toString()); // successor

        row.add(getRanksInfo(state)); // state rank para el RankingBasedAbstraction
        row.add(getRanksInfo(successor)); // successor rank para ML

        // Abstractions:
        ArrayList<String> stateRoles = getRolesFor(null, null, componentStatesFrom);
        row.add("\""+stateRoles+"\""); // abstract_state (ROLES)

        ArrayList<String> successorRoles = getRolesFor(componentStatesFrom, actionName, componentStatesTo);
        row.add("\""+successorRoles+"\""); // abstract_successor (ROLES)

        // "extra" features:
        int[] primitiveStatesFrom = getPrimitiveStates(null, null, componentStatesFrom);
        int[] primitiveStatesTo = getPrimitiveStates(componentStatesFrom, actionName, componentStatesTo);
        row.add("\""+Arrays.toString(primitiveStatesFrom)+"\""); // state_comp_states
        row.add("\""+Arrays.toString(primitiveStatesTo)+"\""); // successor_comp_states

        // Per-component distances to marked states for the source and successor
        ArrayList<Integer> stateDistances = new ArrayList<>();
        ArrayList<Integer> successorDistances = new ArrayList<>();
        if (markedDistances != null) {
            for (int i = 0; i < componentStatesFrom.length; i++) {
                long fromKey = componentStatesFrom[i];
                long toKey = componentStatesTo[i];
                Integer dFrom = DirectedControllerSynthesisGR1.INF;
                Integer dTo = DirectedControllerSynthesisGR1.INF;
                if (i < markedDistances.size() && markedDistances.get(i) != null) {
                    Map<Long, Integer> map = markedDistances.get(i);
                    dFrom = map.getOrDefault(fromKey, DirectedControllerSynthesisGR1.INF);
                    dTo = map.getOrDefault(toKey, DirectedControllerSynthesisGR1.INF);
                }
                stateDistances.add(dFrom);
                successorDistances.add(dTo);
            }
        }
        row.add("\"" + stateDistances.toString() + "\"");
        row.add("\"" + successorDistances.toString() + "\"");

        ArrayList<String> componentNames = new ArrayList<>();
        // add the components of the composition first
        CompactState plantFSP = this.getPlantCompactState();
        // if it's a composition:
        if(plantFSP.isComposition()){
            for (CompactState component : plantFSP.getComponents()){
                componentNames.add(component.getName().replace("Plant.", ""));
            }
        } else {
            // otherwise add the plant itself as the only component
            componentNames.add(plantFSP.getName());
        }

        // then the rest of the components
        for (int i = 1; i < plantComponents.length; i++) {
            CompactState component = plantComponents[i];
            componentNames.add(component.getName());
        }
        row.add("\""+String.join(",", componentNames)+"\""); // component names

        row.add(goal.getControllableActions().contains(actionName) ? "true" : "false"); // is controllable action
        row.add(actionName.toString().matches(".*\\d.*") ? "true" : "false"); // action has index

        row.add(isDeadlock(successor) ? "true" : "false"); // successor is deadlock
        row.add(successor.toString().contains("-1") ? "true" : "false"); // successor is error state
        row.add(grSolver.getGame().isUncontrollable(state) ? "true" : "false"); // is uncontrollable state
        row.add(grSolver.getGame().isUncontrollable(successor) ? "true" : "false"); // is uncontrollable successor

        return row;
    }

    private ArrayList<String> getRolesFor(int[] componentStatesFrom, String actionName, int[] componentStatesTo) {
        // Returns the role for state 'To'
        ArrayList<String> roles = new ArrayList<>();

        for (int i = 0; i < plantComponents.length; i++) {
            CompactState component = plantComponents[i];
            Integer componentFromState = componentStatesFrom == null ? null : componentStatesFrom[i];
            int componentToState = componentStatesTo[i];

            ArrayList<String> componentRoles = component.getComponentsRole(componentFromState, actionName, componentToState);
            roles.addAll(componentRoles);
        }

        return roles;
    }

    private Integer castStateToInt(S state) {
        return state == null ? null : ((Long) state).intValue();
    }

    private int[] getPrimitiveStates(int[] componentStatesFrom, String actionName, int[] componentStatesTo) {
        ArrayList<Integer> primitiveStates = new ArrayList<>();

        //
        CompactState fspComposition =  this.getPlantCompactState();

        Integer fspStateFrom = componentStatesFrom == null ? null : componentStatesFrom[0];
        int fspStateTo = componentStatesTo[0];
        int[] fspCompositionComponentStates = fspComposition.getComponentStates(fspStateFrom, actionName, fspStateTo);

        for (int fspCompositionComponentState : fspCompositionComponentStates) {
            primitiveStates.add(fspCompositionComponentState);
        }

        // add the rest as is
        for (int i = 1; i < plantComponents.length; i++) {
            primitiveStates.add(componentStatesTo[i]);
        }

        return primitiveStates.stream().mapToInt(i -> i).toArray();
    }

    private CompactState getPlantCompactState() {
        // we need to "decompose" the "plant" (without the fluent) state into the states of each component
        // if there are multiple components, the first one is the plant composition (without fluents)
        // otherwise the plant itself is the only component
        if (plantComponents.length > 1) {
            return plantComponents[0];
        } else {
            // convert the MTSImpl to CompactState
            CompactState plantAsCompactState = MTSToAutomataConverter.getInstance().convert((MTS<Long, String>) plant,
                    "Plant", true);
            return plantAsCompactState;
        }
    }

    private int[] getComponentStatesForTo(Integer fromState, String actionName, int toState) {
        int[] componentStates;

        // if it's the deadlock state it represents multiple composition states at once
        // we need the action to know which one to return
        if(plantStateToComponentStates.containsKey(toState)){
            componentStates = plantStateToComponentStates.get(toState);
        } else {
            SimpleEntry<Integer, String> key = new SimpleEntry<>(fromState, actionName);
            componentStates = plantStatePlusActionToComponentStates.get(key);
        }
        return componentStates;
    }

    private String getRanksInfo(S state) {
        ArrayList<Rank> ranks = (grSolver == null) ? null : grSolver.getAllRanks(state);
        if (ranks == null || ranks.isEmpty()) {
            return "\"[]\"";
        }

        StringBuilder ranksString = new StringBuilder("[");
        for (int i = 0; i < ranks.size(); i++) {
            Rank rank = ranks.get(i);
            if (rank == null) {
                // TODO make it work for more than one assumption/guarantee
                ranksString.append("[[assume:1, value:-1]]");
            } else {
                String rankString = rank.toString();
                if (rank.isInfinity()) {
                    rankString = rankString.replaceAll("value: \\d+", "value: -1");
                }
                ranksString.append(rankString);
            }
            if (i < ranks.size() - 1) {
                ranksString.append(", ");
            }
        }
        ranksString.append("]");
        return "\"" + ranksString.toString() + "\"";
    }

    private boolean isDeadlock(S state) {
        return plant.getTransitions(state, MTS.TransitionType.REQUIRED).isEmpty();
    }

    public void outputCsvWithFeatures() {
        // output to a csv file for now
        String openFileName = EnvConfiguration.getInstance().getOpenFileName().split("\\.")[0];
        if (openFileName == null || openFileName.isEmpty() || openFileName.equals("*")) {
            openFileName = "default";
        }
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
