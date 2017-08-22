package MTSSynthesis.controller.game.time;

import MTSSynthesis.controller.game.utils.MockupUtils;
import MTSSynthesis.controller.gr.time.model.schedulers.ControllerChoicesBuilder;
import MTSSynthesis.controller.gr.time.model.schedulers.SchedulerChoicesBuilder;
import MTSSynthesis.controller.gr.time.model.ActivityDefinitions;
import MTSSynthesis.controller.gr.time.model.Choice;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static junit.framework.TestCase.assertTrue;

/**
 * Created by ezecastellano on 7/20/17.
 */
public class TestChoicesGenerators {
    private LTS<Integer, String> lts;
    private Set<String> controllableActions;
    private ActivityDefinitions<String> activitiesDefinition;
    private Set<Integer> finalStates;


    private void initalizeSimpleLTS() {
        String mockupLTS = "{0: {a: 1, b: 2}, 1: {finish_a: 3}, 2:{finish_b: 3}, 3 : {}}";
        String alphabet = "{a, b, finish_a, finish_b}";
        String controllable = "{a,b}";
        String activities = "{(A, {a}, {finish_a}), (B, {b}, {finish_b})}";
        String goal = "{3}";
        finalStates = MockupUtils.parseIntegerSet(goal);
        lts = MockupUtils.parseDeterministicLTS(mockupLTS, alphabet);
        controllableActions = MockupUtils.parseStringSet(controllable);
        activitiesDefinition = MockupUtils.parseActivityDefinitions(activities);
    }


    private void initializeSimpleLTSWithUncontrollableAction(){
        String mockupLTS = "{0: {a: 1, u: 2}, 1: {finish_a: 4}, 2:{b: 3}, 3 : {finish_b_ok: 4, finish_b_failure: 4}, 4:{}}";
        String alphabet = "{a, b, finish_a, finish_b_ok, finish_b_failure, u}";
        String controllable = "{a,b}";
        String activities = "{(A, {a}, {finish_a}), (B, {b}, {finish_b_ok, finish_b_failure})}";
        String goal = "{4}";
        finalStates = MockupUtils.parseIntegerSet(goal);
        lts = MockupUtils.parseDeterministicLTS(mockupLTS, alphabet);
        controllableActions = MockupUtils.parseStringSet(controllable);
        activitiesDefinition = MockupUtils.parseActivityDefinitions(activities);
    }

    private void initializeSimpleLTSWithTwoUncontrollableAction(){
        String mockupLTS = "{0: {a: 1, u: 2}, 1: {finish_a: 4}, 2:{b: 3}, 3 : {finish_b_ok: 4, finish_b_failure: 4, r: 5}, 4:{}, 5: {finish_b_ok: 4, finish_b_failure: 4}}";
        String alphabet = "{a, b, finish_a, finish_b_ok, finish_b_failure, u, r}";
        String controllable = "{a,b}";
        String activities = "{(A, {a}, {finish_a}), (B, {b}, {finish_b_ok, finish_b_failure})}";
        String goal = "{4}";
        finalStates = MockupUtils.parseIntegerSet(goal);
        lts = MockupUtils.parseDeterministicLTS(mockupLTS, alphabet);
        controllableActions = MockupUtils.parseStringSet(controllable);
        activitiesDefinition = MockupUtils.parseActivityDefinitions(activities);
    }


    private void initializeSimpleLTSWithTwoActivitiesRunningWithDifferentEnd(){
        String mockupLTS = "{0: {start_a: 1, u: 2}, 1: {finish_a: 2, start_b: 3}, 2:{start_b: 5}, 3: {finish_b_ok: 4, finish_b_failure: 6, finish_a: 5}, 4:{finish_a: 6 }, 5: {finish_b_ok: 6, finish_b_failure: 6}, 6:{}}";
        String alphabet = "{start_a, start_b, finish_a, finish_b_ok, finish_b_failure, u}";
        String controllable = "{start_a,start_b}";
        String activities = "{(A, {start_a}, {finish_a}), (B, {start_b}, {finish_b_ok, finish_b_failure})}";
        String goal = "{6}";
        finalStates = MockupUtils.parseIntegerSet(goal);
        lts = MockupUtils.parseDeterministicLTS(mockupLTS, alphabet);
        controllableActions = MockupUtils.parseStringSet(controllable);
        activitiesDefinition = MockupUtils.parseActivityDefinitions(activities);
    }



    @Test
    public void testSchedulerChoicesBuilderSimpleLTS() {
        initalizeSimpleLTS();
        String expectedSchedulerChoices = "{0: [({b,a},{})], 1: [({finish_a},{})], 2:[({finish_b},{})], 3: [({},{})]}";
        genericSchedulerChoicesBuilder(expectedSchedulerChoices);
    }

    @Test
    public void testSchedulerChoicesBuilderLTSWithUncontrollableAction(){
        initializeSimpleLTSWithUncontrollableAction();
        String expectedSchedulerChoices = "{0: [({a},{u}),({u},{})], 1: [({finish_a},{})], 2:[({b},{})], 3: [({finish_b_ok},{}),({finish_b_failure},{})], 4: [({},{})]}";;
        genericSchedulerChoicesBuilder(expectedSchedulerChoices);
    }

    @Test
    public void testSchedulerChoicesBuilderLTSWithTwoUncontrollableAction(){
        initializeSimpleLTSWithTwoUncontrollableAction();
        String expectedSchedulerChoices = "{0: [({a},{u}),({u},{})], 1: [({finish_a},{})], 2:[({b},{})], 3: [({finish_b_failure},{}),({finish_b_ok},{}),({r},{})], 4: [({},{})], 5: [({finish_b_failure},{}),({finish_b_ok},{})]}";
        genericSchedulerChoicesBuilder(expectedSchedulerChoices);
    }

    @Test
    public void testSchedulerChoicesBuilderLTSWithTwoActivitiesRunningWithDifferentEnd(){
        initializeSimpleLTSWithTwoActivitiesRunningWithDifferentEnd();
        String expectedSchedulerChoices = "{0: [({start_a},{u}),({u},{})], 1: [({finish_a},{}),({start_b},{finish_a})], 2:[({start_b},{})], 3:[({finish_b_ok, finish_a},{}),({finish_b_failure, finish_a},{})], 4: [({finish_a},{})], 5: [({finish_b_failure},{}),({finish_b_ok},{})], 6:[({},{})]}";;
        genericSchedulerChoicesBuilder(expectedSchedulerChoices);
    }


    private void genericSchedulerChoicesBuilder(String expectedSchedulerChoices) {
        SchedulerChoicesBuilder<Integer, String> builder = new SchedulerChoicesBuilder<>(lts, controllableActions, activitiesDefinition);
        Map<Integer, List<Choice<String>>> schedulerChoices = builder.getAllChoices();
        Map<Integer, List<Choice<String>>> expectedOutputScheduler = MockupUtils.parseChoices(expectedSchedulerChoices);
        assertTrue("Expected: \n" + expectedOutputScheduler.toString() +"\nBut produced: \n"+ schedulerChoices.toString() , sameChoices(schedulerChoices, expectedOutputScheduler));
    }


    @Test
    public void testControllerChoicesBuilderSimpleLTS(){
        initalizeSimpleLTS();
        String expectedControllerChoices = "{0: [({b},{}),({a},{})], 1: [({finish_a},{})], 2:[({finish_b},{})], 3: [({},{})]}";
        genericTestControllerChoicesBuilder(expectedControllerChoices);
    }

    @Test
    public void testControllerChoicesBuilderLTSWithUncontrollableAction(){
        initializeSimpleLTSWithUncontrollableAction();
        String expectedControllerChoices = "{0: [({a,u},{}),({u},{})], 1: [({finish_a},{})], 2:[({b},{})], 3: [({finish_b_ok, finish_b_failure},{})], 4: [({},{})]}";
        genericTestControllerChoicesBuilder(expectedControllerChoices);
    }

    @Test
    public void testControllerChoicesBuilderLTSWithTwoUncontrollableAction(){
        initializeSimpleLTSWithTwoUncontrollableAction();
        String expectedControllerChoices = "{0: [({a,u},{}),({u},{})], 1: [({finish_a},{})], 2:[({b},{})], 3: [({finish_b_ok, finish_b_failure, r},{})], 4: [({},{})], 5: [({finish_b_ok, finish_b_failure},{})]}";
        genericTestControllerChoicesBuilder(expectedControllerChoices);
    }

    @Test
    public void testControllerChoicesBuilderLTSWithTwoActivitiesRunningWithDifferentEnd(){
        initializeSimpleLTSWithTwoActivitiesRunningWithDifferentEnd();
        String expectedControllerChoices = "{0: [({start_a,u},{}),({u},{})], 1: [({finish_a},{}),({start_b,finish_a},{})], 2:[({start_b},{})], 3:[({finish_b_ok, finish_b_failure, finish_a},{})], " +
                "4: [({finish_a},{})], 5: [({finish_b_failure, finish_b_ok},{})], 6:[({},{})]}";;
        genericTestControllerChoicesBuilder(expectedControllerChoices);
    }

    private void genericTestControllerChoicesBuilder(String expectedControllerChoices) {
        ControllerChoicesBuilder<Integer, String> controllerChoicesBuilder = new ControllerChoicesBuilder<>(lts, controllableActions, finalStates);
        controllerChoicesBuilder.getAllChoices();
        Map<Integer, List<Choice<String>>> controllerChoices = controllerChoicesBuilder.getAllChoices();
        Map<Integer, List<Choice<String>>> expectedOutputController = MockupUtils.parseChoices(expectedControllerChoices);
        assertTrue("Expected: \n" + expectedOutputController.toString() +"\nBut produced: \n"+ controllerChoices.toString() ,sameChoices(controllerChoices,expectedOutputController));
    }


    private boolean sameChoices( Map<Integer, List<Choice<String>>> choices,  Map<Integer, List<Choice<String>>> expected){
        if(!choices.keySet().equals(expected.keySet())) {
            return false;
        }
        for(Integer state: choices.keySet()){
            if(!new HashSet<>(choices.get(state)).equals(new HashSet<Choice<String>>(expected.get(state)))){
                return false;
            }
        }
        return true;
    }

}
