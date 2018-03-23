package MTSSynthesis.controller.game.utils;

import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.gr.time.model.Activity;
import MTSSynthesis.controller.gr.time.model.ActivityDefinitions;
import MTSSynthesis.controller.gr.time.model.Choice;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGame;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGoal;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import com.google.common.collect.Sets;

import java.util.*;

/**
 * Created by ezecastellano on 7/20/17.
 */
public class MockupUtils {

    public static Strategy<Integer,Integer> parseStrategy(String strategy){
        Strategy<Integer,Integer> result = new Strategy<>();
        if(!strategy.equals("{}")){
            String[] pairs = strategy.substring(1, strategy.length()-1).replaceAll("\\s+","").replace("],<","]+<").split("\\+");
            for(int i = 0; i < pairs.length; i++){
                String[] pair = pairs[i].split("=");
                StrategyState<Integer,Integer> state = parseStrategyState(pair[0]);
                Set<StrategyState<Integer,Integer>> successors = parseStrategyStateSet(pair[1]);
                result.addSuccessors(state,successors);
            }
        }
        return result;
    }

    private static Set<StrategyState<Integer,Integer>> parseStrategyStateSet(String successors) {
        Set<StrategyState<Integer,Integer>> result = new HashSet<>();
        if(!successors.equals("[]")){
            String[] parts = successors.substring(1,successors.length()-1).replaceAll("\\s+","").replace(">,<",">+<").split("\\+");
            for(int i = 0; i< parts.length;i++){
                result.add(parseStrategyState(parts[i]));
            }
        }
        return result;
    }

    private static StrategyState<Integer,Integer> parseStrategyState(String state) {
        String[] parts = state.substring(1,state.length()-1).split(",");
        return new StrategyState<Integer, Integer>(Integer.parseInt(parts[0]),Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));
    }


    /**
     * @author ezecastellano
     * This method assumes that the initial state is 0.
     */
    public static LTS<Integer,String> parseDeterministicLTS(String lts, String alphabet){
        LTS<Integer,String> result = new LTSImpl<>();
        result.setInitialState(0);
        if(!lts.equals("{}")){
            Set<String> actions = parseStringSet(alphabet);
            result.addActions(actions);
            Map<Integer, Map<String, Integer>> transitions = new HashMap<>();
            String[] pairs = lts.substring(1, lts.length()-1).replaceAll("\\s+","").replace("},","}+").split("\\+");
            for(int i = 0; i < pairs.length; i++){
                String[] pair = pairs[i].replaceAll(":\\{", "={").split("=");
                Integer state = Integer.parseInt(pair[0]);
                Map<String, Integer> successors = parseStringMapInteger(pair[1]);
                transitions.put(state,successors);
            }
            result.addStates(transitions.keySet());
            for(Integer state: transitions.keySet()){
                for(String label: transitions.get(state).keySet()){
                    result.addTransition(state,label, transitions.get(state).get(label));
                }
            }
        }

        return result;


    }

    private static Map<String,Integer> parseStringMapInteger(String map) {
        Map<String,Integer> result = new HashMap<>();
        if(!map.equals("{}")){
            String[] elements = map.substring(1, map.length()-1).split(",");
            for(int j= 0; j < elements.length; j++){
                String[] element = elements[j].split(":");
                String key = element[0];
                Integer value = Integer.parseInt(element[1]);
                result.put(key,value);
            }
        }
        return result;
    }

    public static ReachabilityGame<Integer> parseGame(String controllable, String uncontrollable, String finalStates, String initialStates){
        Map<Integer, List<Integer>> controllableSuccessors = parseIntegerMapIntegerList(controllable);
        Map<Integer, List<Integer>> uncontrollableSuccessors = parseIntegerMapIntegerList(uncontrollable);
        Set<Integer> initialStatesSet  = parseIntegerSet(initialStates);
        Set<Integer> finalStatesSet = parseIntegerSet(finalStates);
        Sets.SetView<Integer> states = Sets.union(controllableSuccessors.keySet(),uncontrollableSuccessors.keySet());

        ReachabilityGoal<Integer> reachabilityGoal = new ReachabilityGoal<Integer>(finalStatesSet);
        ReachabilityGame<Integer> reachabilityGame = new ReachabilityGame<Integer>(initialStatesSet,states,reachabilityGoal);

        for(Integer state:  states){
            if(controllableSuccessors.containsKey(state)){
                for(Integer succ: controllableSuccessors.get(state)){
                    reachabilityGame.addControllableSuccessor(state,succ);
                }
            }
            if(uncontrollableSuccessors.containsKey(state)){
                for(Integer succ: uncontrollableSuccessors.get(state)){
                    reachabilityGame.addUncontrollableSuccessor(state,succ);
                }
            }
        }
        return reachabilityGame;
    }

    public static Set<Integer> parseIntegerSet(String set) {
        Set<Integer> result = new HashSet<>();
        parseIntegerCollection(set, result);
        return result;
    }

    public static Set<String> parseStringSet(String set) {
        Set<String> result = new HashSet<>();
        parseStringCollection(set, result);
        return result;
    }

    private static Map<Integer, List<Integer>> parseIntegerMapIntegerList(String graph) {
        Map<Integer, List<Integer>> result = new HashMap<Integer, List<Integer>>();
        if(!graph.equals("{}")){
            String[] pairs = graph.substring(1,graph.length()-1).replace("], ","]+").split("\\+");
            for (int i=0;i<pairs.length;i++) {
                String[] pair = pairs[i].split("=|:");
                Integer state = Integer.parseInt(pair[0]);
                List<Integer> successors = parseList(pair[1]);
                result.put(state,successors);
            }
        }
        return result;
    }

    private static List<Integer> parseList(String list) {
        List<Integer> result = new ArrayList<Integer>();
        parseIntegerCollection(list, result);
        return result;
    }


    //TODO: (REFACTOR) Change to Java 8 and pass the parsing function of the elements as parameter.
    private static void parseIntegerCollection(String collection, Collection<Integer> result) {
        String s = collection.substring(1,collection.length()-1).replaceAll("\\s+","");
        if(!s.isEmpty()){
            String[] successors = s.split(",");
            for (int i=0;i<successors.length;i++) {
                result.add(Integer.parseInt(successors[i]));
            }
        }
    }

    private static void parseStringCollection(String collection, Collection<String> result) {
        String s = collection.substring(1,collection.length()-1).replaceAll("\\s+","");
        if(!s.isEmpty()){
            String[] successors = s.split(",");
            for (int i=0;i<successors.length;i++) {
                result.add(successors[i]);
            }
        }
    }

    public static ActivityDefinitions<String> parseActivityDefinitions(String activities) {
        Set<Activity<String>> activitySet = new HashSet<>();
        if(!activities.equals("{}")){
            String[] elements = activities.substring(1, activities.length()-1).replaceAll("\\s+","").replace("),(",")+(").split("\\+");
            for(int i = 0; i < elements.length; i++){
                Activity<String> activity = parseActivity(elements[i]);
                activitySet.add(activity);
            }
        }
        return new ActivityDefinitions<>(activitySet);

    }

    private static Activity<String> parseActivity(String activity) {
        String[] elements = activity.substring(1, activity.length()-1).replace(",{","+{").split("\\+");;
        return new Activity<>(elements[0],parseStringSet(elements[1]),parseStringSet(elements[2]));
    }

    public static Map<Integer,List<Choice<String>>> parseChoices(String choices) {
        Map<Integer,List<Choice<String>>> result = new HashMap<>();
        if(!choices.equals("{}")){
            String[] elements = choices.substring(1, choices.length()-1).replaceAll("\\s+","").replace("],", "]+").split("\\+");
            for(String element: elements){
                String[] pair = element.split(":");
                Integer state = Integer.parseInt(pair[0]);
                List<Choice<String>> stateChoices  = parseChoicesList(pair[1]);
                result.put(state,stateChoices);
            }
        }
        return result;
    }

    private static List<Choice<String>> parseChoicesList(String choices) {
        List<Choice<String>> choicesList = new ArrayList<>();
        if(!choices.equals("[]")){
            String[] elements = choices.substring(1, choices.length()-1).replace("),", ")+").split("\\+");
            for(String element: elements){
                Choice<String> choice = parseChoice(element);
                choicesList.add(choice);
            }
        }
        return choicesList;
    }

    private static Choice<String> parseChoice(String choice) {
        String[] pair = choice.substring(1, choice.length()-1).replace("},{","}+{").split("\\+");
        return new Choice<>(new ArrayList<>(parseStringSet(pair[0])), parseStringSet(pair[1]));
    }
}
