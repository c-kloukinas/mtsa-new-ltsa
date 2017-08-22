package MTSSynthesis.controller.game.utils;

import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.Set;

/**
 * Created by ezecastellano on 7/27/17.
 */
public  class MockupObjetsFarm {
    private static String oneActivityAlphabet = "{start_a, finish_a}";
    private static String twoActivitiesAlphabet = "{start_a, start_b, finish_a, finish_b}";
    private static String twoActivitiesAlphabetWithEnvironmentChoice = "{start_a, start_b, finish_a, finish_b, make_simple, make_complex, ready}";


    public static LTS<Integer, String> getTwoSimpleActivitiesEnvironment(){
        String mockupLTS = "{0: {start_a: 1, start_b: 2}, 1: {start_b: 3, finish_a: 0}, 2:{finish_b: 0, start_a: 3}, 3 : {finish_b: 1, finish_a: 2}}";
        LTS<Integer, String> lts = MockupUtils.parseDeterministicLTS(mockupLTS, twoActivitiesAlphabet);
        return lts;
    }

    public static LTS<Integer, String>  getLTSWithTwoActivitiesConcurrent(){
        String mockupLTS = "{0: {start_a: 1}, 1: {start_b: 2, finish_a: 3}, 2:{finish_b: 5, finish_a: 4}, 3 : {start_b: 4}, 4: {finish_b: 100}, 5: {finish_a: 100}, 100: {}}";
        LTS<Integer, String> lts = MockupUtils.parseDeterministicLTS(mockupLTS, twoActivitiesAlphabet);
        return lts;
    }

    public static LTS<Integer, String>  getLTSWithTwoActivitiesSequential(){
        String mockupLTS = "{0: {start_a: 11}, 11: {finish_a: 13}, 13 : {start_b: 14}, 14: {finish_b: 100}, 100: {}}";
        LTS<Integer, String> lts = MockupUtils.parseDeterministicLTS(mockupLTS, twoActivitiesAlphabet);
        return lts;
    }

    public static LTS<Integer, String>  getLTSWithOneActivity(){
        String mockupLTS = "{0: {start_a: 1}, 1: {finish_a: 100}, 100: {}}";
        LTS<Integer, String> lts = MockupUtils.parseDeterministicLTS(mockupLTS, oneActivityAlphabet);
        return lts;
    }


    public static LTS<Integer, String> getTwoSimpleActivitiesWithUncontrollableWaitEnvironment(){
        String mockupLTS = "{0:{make_complex: 4, make_simple: 4}, 4: {start_a: 1, start_b: 2, ready: 0}, 1: {start_b: 3, finish_a: 4}, 2:{finish_b: 4, start_a: 3}, 3 : {finish_b: 1, finish_a: 2}}";
        LTS<Integer, String> lts = MockupUtils.parseDeterministicLTS(mockupLTS, twoActivitiesAlphabetWithEnvironmentChoice);
        return lts;
    }

    public static LTS<Integer, String> getLTSWithTwoActivitiesAndUncontrollableWaitSequential(){
        String mockupLTS = "{0:{make_complex: 16, make_simple: 1}, 16: {start_a: 11}, 11: {finish_a: 12}, 12 : {start_b: 13}, 13: {finish_b: 14}, 14: {ready: 100},  100: {}, " +
                "1: {start_a: 2}, 2: {finish_a: 14}}";
        LTS<Integer, String> lts = MockupUtils.parseDeterministicLTS(mockupLTS, twoActivitiesAlphabetWithEnvironmentChoice);
        return lts;
    }

    public static LTS<Integer, String> getLTSWithTwoActivitiesAndUncontrollableWaitConcurrent(){
        String mockupLTS = "{0:{make_complex: 16,  make_simple: 7}, 16: {start_a: 1}, 1: {start_b: 2, finish_a: 3}, 2:{finish_b: 5, finish_a: 4}, 3 : {start_b: 4}, 4: {finish_b: 14}, 5:{finish_a: 14}, 14: {ready: 100},  100: {}," +
                "7: {start_a: 8}, 8: {finish_a: 14}}";
        LTS<Integer, String> lts = MockupUtils.parseDeterministicLTS(mockupLTS, twoActivitiesAlphabetWithEnvironmentChoice);
        return lts;
    }



    public static Set<String>  getControllableActions(){
        Set<String> controllableActions = MockupUtils.parseStringSet("{start_a, start_b, start_c, start_d, ready}");
        return controllableActions;
    }


}
