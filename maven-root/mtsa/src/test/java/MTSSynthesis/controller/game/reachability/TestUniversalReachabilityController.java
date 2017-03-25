package MTSSynthesis.controller.game.reachability;

import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.gr.time.GameSCCView;
import MTSSynthesis.controller.gr.time.UniversalControllerBuilder;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGame;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGameBuilder;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGoal;
import com.google.common.collect.Sets;
import org.junit.Test;

import java.util.*;

import static junit.framework.TestCase.assertTrue;

/**
 * Created by ezecastellano on 3/14/17.
 *
 * Mockup Tests for the unrolling reachability algorithm.
 */
public class TestUniversalReachabilityController {
    private static UniversalControllerBuilder<Integer> universalControllerBuilder = new UniversalControllerBuilder<>();

    @Test
    public void runall(){
        System.out.println("Test 1");
        testGraph1();
        System.out.println("Test 2");
        testGraph2();
        System.out.println("Test 3");
        testGraph3();
        System.out.println("Test 4");
        testGraph4();
        System.out.println("Test 5");
        testGraph5();
        System.out.println("Test 6");
        testGraph6();
        System.out.println("Test 7");
        testGraph7();
        System.out.println("Test Removing Controllable Loops To The Initial State");
        removingControllableLoopsToTheInitialState();
        System.out.println("Test Controllable Unused SCC To The Initial State");
        removingControllablUnusedSCCToTheInitialState();
        removingUncontrollableLoopsToTheInitialState();
        removingUncontrollablUnusedSCCToTheInitialState();
        removingLoopToTheInitialStateAndNotReachingFinalState();
    }


    @Test
    public void  testGraph1(){
        String controllable = "{0:[1, 3], 1:[2], 2:[1, 5], 3:[4], 4:[5, 3], 5:[6], 6:[7, 8], 7:[6], 8:[8]}";
        String uncontrollable = "{}";
        String finalStates = "[8]";
        String initialStates = "[0]";
        String expectedStrategy = "{<1, 1, 0>=[<2, 1, 0>], <5, 1, 0>=[<6, 1, 0>], <0, 1, 0>=[<1, 1, 0>, <3, 1, 0>], <8, 1, 0>=[], <3, 1, 0>=[<4, 1, 0>], <4, 1, 0>=[<5, 1, 0>], <6, 1, 0>=[<8, 1, 0>], <2, 1, 0>=[<5, 1, 0>]}";
        genericFullTest(controllable, uncontrollable, finalStates, initialStates, expectedStrategy);
    }

    @Test
    public void  testGraph2(){
        String controllable = "{0:[1], 1:[2, 3], 2:[4], 3:[4, 6], 4:[5, 3], 5:[6], 6:[6]}";
        String uncontrollable = "{}";
        String finalStates = "[6]";
        String initialStates = "[0]";
        String expectedStrategy ="{<4, 2, 0>=[<5, 1, 0>, <3, 1, 0>], <3, 2, 0>=[<4, 1, 0>, <6, 1, 0>], <1, 1, 0>=[<3, 2, 0>, <2, 1, 0>], <5, 1, 0>=[<6, 1, 0>], <0, 1, 0>=[<1, 1, 0>], <3, 1, 0>=[<6, 1, 0>], <4, 1, 0>=[<5, 1, 0>], <6, 1, 0>=[], <2, 1, 0>=[<4, 2, 0>]}";
        genericFullTest(controllable, uncontrollable, finalStates, initialStates, expectedStrategy);
    }

    @Test
    public void  testGraph3(){
        String controllable = "{0:[1], 1:[5, 3], 2:[5, 1], 3:[4], 4:[5, 3], 5:[6, 2], 6:[6]}";
        String uncontrollable = "{}";
        String finalStates = "[6]";
        String initialStates = "[0]";
        String expectedStrategy ="{<1, 1, 0>=[<5, 1, 0>, <3, 1, 0>], <5, 1, 0>=[<6, 1, 0>], <0, 1, 0>=[<1, 1, 0>], <3, 1, 0>=[<4, 1, 0>], <4, 1, 0>=[<5, 1, 0>], <6, 1, 0>=[]}";
        genericFullTest(controllable, uncontrollable, finalStates, initialStates, expectedStrategy);

    }
    @Test
    public void  testGraph4(){
        String controllable = "{0:[1], 1:[5, 3], 2:[5, 1, 4], 3:[4], 4:[5, 3], 5:[6, 2], 6:[6]}";
        String uncontrollable = "{}";
        String finalStates = "[6]";
        String initialStates = "[0]";
        String expectedStrategy = "{<1, 1, 0>=[<5, 1, 0>, <3, 1, 0>], <5, 1, 0>=[<6, 1, 0>], <0, 1, 0>=[<1, 1, 0>], <4, 1, 0>=[<5, 2, 0>], <3, 1, 0>=[<4, 1, 0>], <6, 1, 0>=[], <5, 2, 0>=[<6, 1, 0>]}";
//        String expectedStrategy ="{<1, 1, 0>=[<5, 1, 0>, <3, 1, 0>], <5, 1, 0>=[<6, 1, 0>], <0, 1, 0>=[<1, 1, 0>], <3, 1, 0>=[<4, 1, 0>], <4, 1, 0>=[<5, 1, 0>], <6, 1, 0>=[]}";
        genericFullTest(controllable, uncontrollable, finalStates, initialStates, expectedStrategy);
    }

    @Test
    public void  testGraph5(){
        String controllable = "{0:[1, 3], 1:[5, 3], 2:[5, 1], 3:[4], 4:[5, 3, 2], 5:[6, 2], 6:[6]}";
        String uncontrollable = "{}";
        String finalStates = "[6]";
        String initialStates = "[0]";
        String expectedStrategy ="{<2, 2, 0>=[<5, 2, 0>], <4, 2, 0>=[<5, 1, 0>, <2, 1, 0>], <1, 1, 0>=[<5, 1, 0>], <3, 2, 0>=[<4, 2, 0>], <5, 1, 0>=[<6, 1, 0>], <0, 1, 0>=[<3, 2, 0>, <1, 2, 0>], <3, 1, 0>=[<4, 1, 0>], <4, 1, 0>=[<2, 2, 0>, <5, 2, 0>], <1, 2, 0>=[<3, 1, 0>, <5, 2, 0>], <6, 1, 0>=[], <5, 2, 0>=[<6, 1, 0>], <2, 1, 0>=[<5, 1, 0>, <1, 1, 0>]}";
        genericFullTest(controllable, uncontrollable, finalStates, initialStates, expectedStrategy);
    }

    @Test
    public void  testGraph6(){
        String controllable = "{0:[1, 3], 1:[4, 3], 2:[1], 3:[2], 4:[4]}";
        String uncontrollable = "{}";
        String finalStates = "[4]";
        String initialStates = "[0]";
        String expectedStrategy ="{<1, 1, 0>=[<4, 1, 0>], <0, 1, 0>=[<1, 1, 0>, <3, 1, 0>], <3, 1, 0>=[<2, 1, 0>], <4, 1, 0>=[], <2, 1, 0>=[<1, 1, 0>]}";
        genericFullTest(controllable, uncontrollable, finalStates, initialStates, expectedStrategy);
    }

    @Test
    public void  testGraph7(){
        String controllable = "{0:[1, 2], 1:[2, 3], 2:[3, 1], 3:[4], 4:[4]}";
        String uncontrollable = "{}";
        String finalStates = "[4]";
        String initialStates = "[0]";
        String expectedStrategy ="{<2, 2, 0>=[<1, 1, 0>, <3, 1, 0>], <1, 1, 0>=[<3, 1, 0>], <0, 1, 0>=[<2, 2, 0>, <1, 2, 0>], <3, 1, 0>=[<4, 1, 0>], <4, 1, 0>=[], <1, 2, 0>=[<3, 1, 0>, <2, 1, 0>], <2, 1, 0>=[<3, 1, 0>]}";
        genericFullTest(controllable, uncontrollable, finalStates, initialStates, expectedStrategy);
    }

    @Test
    public void removingBadStateAndNotReachingFinalState(){
        String controllable = "{0:[1], 1:[2, 5,6], 2:[3,4], 3:[1], 4:[8], 5:[7], 6:[7, 4], 7:[8], 8:[8]}";
        String uncontrollable = "{4:[0]}";
        String finalStates = "[8]";
        String initialStates = "[0]";
        String scc = "[1,2,3,4,5,6,7]";
        String sccFinalStates = "[4,7]";
        ReachabilityGame<Integer> game = parseGame(controllable,uncontrollable,finalStates,initialStates);
        GameSCCView<Integer> view = new GameSCCView<>(game);
        view.setup(parseSet(scc), 1,parseSet(sccFinalStates));
        System.out.println(view.getStates().toString());

        ReachabilityGame<Integer> rGame = reachabilityGameBuilder.buildReachabilityGame(game, parseSet(finalStates),game.getStates());
        universalControllerBuilder.unrollIntoDAG(rGame);
        Strategy<Integer,Integer> strategy = universalControllerBuilder.buildStrategy();

        System.out.println(strategy);
    }


    @Test
    public void removingLoopToTheInitialStateOfAnSCCAndNotReachingFinalState(){
        String controllable = "{0:[1], 1:[2, 5,6], 2:[3,4], 3:[1], 4:[8], 5:[7], 6:[7, 4], 7:[8], 8:[8]}";
        String uncontrollable = "{4:[1]}";
        String finalStates = "[8]";
        String initialStates = "[0]";
        String expectedStrategy = "{<1, 1, 0>=[<5, 1, 0>, <6, 1, 0>], <5, 1, 0>=[<7, 1, 0>], <8, 1, 0>=[], <0, 1, 0>=[<1, 1, 0>], <6, 1, 0>=[<7, 1, 0>], <7, 1, 0>=[<8, 1, 0>]}";
        genericFullTest(controllable,uncontrollable,finalStates,initialStates,expectedStrategy);
    }


    @Test
    public void removingLoopToTheInitialStateAndNotReachingFinalState(){
        String controllable = "{0:[1], 1:[2, 5,6], 2:[3,4], 3:[1], 4:[8], 5:[7], 6:[7, 4], 7:[8], 8:[8]}";
        String uncontrollable = "{4:[0]}";
        String finalStates = "[8]";
        String initialStates = "[0]";
        String expectedStrategy = "{<1, 1, 0>=[<5, 1, 0>, <6, 1, 0>], <5, 1, 0>=[<7, 1, 0>], <8, 1, 0>=[], <0, 1, 0>=[<1, 1, 0>], <6, 1, 0>=[<7, 1, 0>], <7, 1, 0>=[<8, 1, 0>]}";
        genericFullTest(controllable,uncontrollable,finalStates,initialStates,expectedStrategy);
    }

    private static ReachabilityGameBuilder<Integer> reachabilityGameBuilder = new ReachabilityGameBuilder<>(true);


    @Test
    public void removingUncontrollableLoopsToTheInitialState(){
        String controllable = "{0:[1, 2], 1:[3], 3:[3]}";
        String uncontrollable = "{2:[0]}";
        String finalStates = "[3]";
        String initialStates = "[0]";

        String expectedUncontrollable = "{}";
        String expectedControllable = "{0:[1], 1:[3], 3:[]}";
        ReachabilityGame<Integer> expected = parseGame(expectedControllable,expectedUncontrollable,finalStates,initialStates);

        ReachabilityGame<Integer> game = parseGame(controllable,uncontrollable,finalStates,initialStates);
        ReachabilityGame<Integer> game2 = reachabilityGameBuilder.buildReachabilityGame(game,game.getGoal().getFinalStates(),game.getStates());
        assertTrue(expected.equals(game2));
    }

    @Test
    public void removingControllableLoopsToTheInitialState(){
        String controllable = "{0:[1, 2], 1:[3], 2:[0], 3:[3]}";
        String uncontrollable = "{}";
        String finalStates = "[3]";
        String initialStates = "[0]";

        String expectedControllable = "{0:[1], 1:[3], 3:[]}";
        ReachabilityGame<Integer> expected = parseGame(expectedControllable,uncontrollable,finalStates,initialStates);

        ReachabilityGame<Integer> game = parseGame(controllable,uncontrollable,finalStates,initialStates);
        ReachabilityGame<Integer> game2 = reachabilityGameBuilder.buildReachabilityGame(game,game.getGoal().getFinalStates(),game.getStates());
        assertTrue(expected.equals(game2));
    }


    @Test
    public void removingUncontrollablUnusedSCCToTheInitialState(){
        String controllable = "{0:[1, 2], 1:[3], 2:[4, 5], 3:[3], 4:[5, 2], 5:[4, 2]}";
        String uncontrollable = "{2:[0]}";
        String finalStates = "[3]";
        String initialStates = "[0]";

        String expectedControllable = "{0:[1], 1:[3], 3:[]}";
        String expectedUncontrollable = "{}";
        ReachabilityGame<Integer> expected = parseGame(expectedControllable,expectedUncontrollable,finalStates,initialStates);

        ReachabilityGame<Integer> game = parseGame(controllable,uncontrollable,finalStates,initialStates);
        ReachabilityGame<Integer> game2 = reachabilityGameBuilder.buildReachabilityGame(game,game.getGoal().getFinalStates(),game.getStates());
        assertTrue(expected.equals(game2));
    }

    //It's not propagating correctly.
    //Also in the case in which they are all controllable I am not considering it as bad, should I?
    @Test
    public void removingControllablUnusedSCCToTheInitialState(){
        String controllable = "{0:[1, 2], 1:[3], 2:[0, 4, 5], 3:[3], 4:[5, 2], 5:[4, 2]}";
        String uncontrollable = "{}";
        String finalStates = "[3]";
        String initialStates = "[0]";

        String expectedControllable = "{0:[1], 1:[3], 3:[]}";
        String expectedUncontrollable = "{}";
        ReachabilityGame<Integer> expected = parseGame(expectedControllable,expectedUncontrollable,finalStates,initialStates);

        ReachabilityGame<Integer> game = parseGame(controllable,uncontrollable,finalStates,initialStates);
        ReachabilityGame<Integer> game2 = reachabilityGameBuilder.buildReachabilityGame(game,game.getGoal().getFinalStates(),game.getStates());
        assertTrue(expected.equals(game2));
    }


    private void genericFullTest(String controllable1, String uncontrollable, String finalStates, String initialStates, String expectedStrategy){
        ReachabilityGame<Integer> game = parseGame(controllable1, uncontrollable, finalStates, initialStates);
        ReachabilityGame<Integer> rGame = reachabilityGameBuilder.buildReachabilityGame(game, parseSet(finalStates),game.getStates());
        universalControllerBuilder.unrollIntoDAG(rGame);
        Strategy<Integer,Integer> strategy = universalControllerBuilder.buildStrategy();
        Strategy<Integer,Integer> expected = parseStrategy(expectedStrategy);
        assertTrue(expected.equals(strategy));
    }

    private void genericUnrollingTest(String controllable1, String uncontrollable, String finalStates, String initialStates, String expectedStrategy) {
        ReachabilityGame<Integer> game = parseGame(controllable1, uncontrollable, finalStates, initialStates);
        universalControllerBuilder.unrollIntoDAG(game);
        Strategy<Integer,Integer> strategy = universalControllerBuilder.buildStrategy();
        Strategy<Integer,Integer> expected = parseStrategy(expectedStrategy);
        assertTrue(expected.equals(strategy));
    }

    private static Strategy<Integer,Integer> parseStrategy(String strategy){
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

    private static ReachabilityGame<Integer> parseGame(String controllable, String uncontrollable, String finalStates, String initialStates){
        Map<Integer, List<Integer>> controllableSuccessors = parseMap(controllable);
        Map<Integer, List<Integer>> uncontrollableSuccessors = parseMap(uncontrollable);
        Set<Integer> initialStatesSet  = parseSet(initialStates);
        Set<Integer> finalStatesSet = parseSet(finalStates);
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

    private static Set<Integer> parseSet(String set) {
        Set<Integer> result = new HashSet<>();
        parseCollection(set, result);
        return result;
    }

    private static Map<Integer, List<Integer>> parseMap(String graph) {
        Map<Integer, List<Integer>> result = new HashMap<Integer, List<Integer>>();
        if(!graph.equals("{}")){
            String[] pairs = graph.substring(1,graph.length()-1).replace("], ","]+").split("\\+");
            for (int i=0;i<pairs.length;i++) {
                  String[] pair = pairs[i].split(":");
                  Integer state = Integer.parseInt(pair[0]);
                  List<Integer> successors = parseList(pair[1]);
                  result.put(state,successors);
            }
        }
        return result;
    }

    private static List<Integer> parseList(String list) {
        List<Integer> result = new ArrayList<Integer>();
        parseCollection(list, result);
        return result;
    }

    private static void parseCollection(String list, Collection<Integer> result) {
        String s = list.substring(1,list.length()-1).replaceAll("\\s+","");
        if(!s.isEmpty()){
            String[] successors = s.split(",");
            for (int i=0;i<successors.length;i++) {
                result.add(Integer.parseInt(successors[i]));
            }
        }
    }
}