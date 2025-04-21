package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;

import java.util.*;

class WeightEdge {
    String target;
    int weight;

    public WeightEdge(String target, int weight) {
        this.target = target;
        this.weight = weight;
    }
}

class WeightGraph {
    private final Map<String, List<WeightEdge>> adjList = new HashMap<>();

    // Add a node (optional in adjacency list model, since edges create nodes)
    public void addNode(String node) {
        adjList.putIfAbsent(node, new ArrayList<>());
    }

    // Add a directed edge with weight
    public void addEdge(String from, String to, int weight) {
        adjList.putIfAbsent(from, new ArrayList<>());
        adjList.get(from).add(new WeightEdge(to, weight));
    }

    // Print the graph
    public String printGraph() {
        StringBuilder result = new StringBuilder();
        for (String node : adjList.keySet()) {
            result.append("Node " + node + " -> ");
            for (WeightEdge edge : adjList.get(node)) {
                result.append("[" + edge.target + ", weight=" + edge.weight + "] ");
            }
            result.append("\n");
        }
        return result.toString();
    }

    // Getter if needed for algorithms
    public Map<String, List<WeightEdge>> getAdjList() {
        return adjList;
    }
}

public class Utils {


    /** this function returns the set of transtaled actions from label**/
    public static Set<String> translateFromOriginal(String label, Vector<HashMap<String, String>> translator){
        Set<String> translatesToAdd = new HashSet<String>();
        HashSet<String> translatedActions = new HashSet<String>(Collections.singleton(label));
        for(HashMap<String,String> translate : translator){
            translatesToAdd.clear();
            for(String toTranslateActions : translatedActions){
                if(translate.values().contains(toTranslateActions)){ /** this translate has a translation for label */
                    translatesToAdd.addAll(getTranslationsForLabel(toTranslateActions, translate));
                }
            }
            translatedActions.addAll(translatesToAdd);
        }
        if(translatedActions.isEmpty())
            translatedActions.add(label);
        return translatedActions;
    }

    public static Set<String> translateFromOriginalSet(Set<String> labels, Vector<HashMap<String, String>> translator){
        Set<String> translatedSet = new HashSet<String>();
        for(String label : labels){
            translatedSet.addAll(translateFromOriginal(label, translator));
        }
        return translatedSet;
    }
    public static Set<String> translateFromOriginalSet(Vector<String> labels, Vector<HashMap<String, String>> translator) {
        Set<String> translatedSet = new HashSet<String>();
        for(String label : labels){
            translatedSet.addAll(translateFromOriginal(label, translator));
        }
        return translatedSet;
    }

    private static Set<String> getTranslationsForLabel(String label, HashMap<String, String> translate) {
        Set<String> translations = new HashSet<String>();
        for(Map.Entry<String, String> eachTranslation : translate.entrySet()){
            if(eachTranslation.getValue().equals(label)){
                translations.add(eachTranslation.getKey());
            }
        }
        return translations;
    }

    public static boolean checkCorrectGoal(ControllerGoal<String> goal) {
        if (!(goal.getGuarantees().isEmpty() ^ goal.getMarking().isEmpty())) {
            System.out.print("Marking or liveness requirements (exactly one of them) are required for heuristic analysis.");
            return true;
        }
        if (!goal.getMarking().isEmpty() && goal.getAssumptions().size() > 1) {
            System.out.print(("Multiple assumptions are not supported by the heuristic analysis when using marking as goals."));
            return true;
        } return false;
    }


    /**
     *
     * @param minimisedEnv
     * @param ignoreActions
     * this method deletes from env the actions that are not being used, except ignoreActions parameter
     */
    public static void removeUnusedActions(MTS<Long, String> minimisedEnv, Set<String> ignoreActions) {

        Set<Long> ltsStates = minimisedEnv.getStates();
        Set<String> ltsActions = minimisedEnv.getActions();
        Set<String> removeActions = new HashSet<>(ltsActions);

        for(Long state : ltsStates){
            BinaryRelation<String, Long> transitions = minimisedEnv.getTransitions(state, MTS.TransitionType.REQUIRED);
            for(Pair<String, Long> transition : transitions){
                removeActions.remove(transition.getFirst());
            }
        }
        removeActions.removeAll(ignoreActions);
        for(String action : removeActions){
            minimisedEnv.removeAction(action);
        }
    }

    public static Integer countTransitions(MTS<Long, String> lts) {

        Integer result = 0;
        for(Long state : lts.getStates()){
            BinaryRelation<String, Long> transitions = lts.getTransitions(state, MTS.TransitionType.REQUIRED);
            result += transitions.size();
        }
        return result;
    }

    public static Set<String> symbolToString(Set<Symbol> actions) {

        Set<String> result = new HashSet<>();
        for(Symbol initAction : actions){
            result.add(initAction.toString());
        }
        return result;
    }

    public static Set<Symbol> stringToSymbol(Set<String> actions) {

        Set<Symbol> result = new HashSet<>();
        for(String action : actions){
            result.add(new SingleSymbol(action));
        }
        return result;
    }

    public static CompositeState getCompositeState(Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> machinesToCompose, LTSOutput output) {
        CompositeState compState = new CompositeState();
        compState.setMachines(machinesToCompose.getFirst());
        compState.setComponentAlphabet(machinesToCompose.getSecond().getFirst());
        compState.compose(output);
        return compState;
    }

    public static String sensePlantArchitecture(CompositeState compositeState) {

        Vector<CompactState> machines = compositeState.getMachines();
        Map<Integer, Map<Integer, Integer>> commonCounts = new HashMap<>();
        Map<Integer, Map<Integer, Set<String>>> commonCountsAlphabet = new HashMap<>();

        WeightGraph graph = new WeightGraph();

        // Compare each machine with every other machine
        for (int i = 0; i < machines.size(); i++) {
            graph.addNode(machines.get(i).getName());
            MTS<Long, String> machineLTS = AutomataToMTSConverter.getInstance().convert(machines.get(i));

            for (int j = 0; j < machines.size(); j++) {
                Set<String> commonAlphabets = new HashSet<>(machines.get(i).getAlphabetV());
                commonAlphabets.retainAll(machines.get(j).getAlphabetV());
                commonAlphabets.remove("tau");
                commonAlphabets.removeIf(s -> s.endsWith("?"));
                for(int k = 0; k<machines.size(); k++){
                    if(k!=j && k !=i){
                        commonAlphabets.removeAll(machines.get(k).getAlphabetV());
                    }
                }
                if(!commonAlphabets.isEmpty())
                    graph.addEdge(machines.get(i).getName(), machines.get(j).getName(), commonAlphabets.size());
            }
        }
        return graph.printGraph();
    }
}
