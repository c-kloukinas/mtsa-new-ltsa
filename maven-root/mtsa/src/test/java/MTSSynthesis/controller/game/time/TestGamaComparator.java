package MTSSynthesis.controller.game.time;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import MTSSynthesis.controller.game.utils.MockupObjetsFarm;
import MTSSynthesis.controller.game.utils.MockupUtils;
import MTSSynthesis.controller.gr.time.comparator.GamaComparator;
import MTSSynthesis.controller.gr.time.comparator.Gamma;
import MTSSynthesis.controller.gr.time.comparator.ResultCounter;
import MTSSynthesis.controller.gr.time.comparator.SchedulerByComparator;
import MTSSynthesis.controller.gr.time.model.*;
import MTSSynthesis.controller.gr.time.model.schedulers.GenericChooser;
import MTSSynthesis.controller.gr.time.model.schedulers.SchedulerGenerator;
import MTSSynthesis.controller.gr.time.utils.LatencyUtils;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;
import org.junit.Assert;
import org.junit.Test;

import java.util.*;

/**
 * Created by ezecastellano on 7/26/17.
 */
public class TestGamaComparator {
    String activities = "{(A, {start_a}, {finish_a}), (B, {start_b}, {finish_b}), (C, {start_c}, {finish_c}), (D, {start_d}, {finish_d, fail_d})}";
    ActivityDefinitions<String> activityDefinitions = MockupUtils.parseActivityDefinitions(activities);
    Set<Integer> finalStates = MockupUtils.parseIntegerSet("{100}");
    ActivityRelations activityRelations = new ActivityRelations(new ArrayList<LogicExpression>(), new HashMap<String, Fluent>());
    LatencyUtils<Integer, String> utils = new LatencyUtils<>();
    ComparatorPool<String,Integer> comparatorPool = new ComparatorPool<>(1,activityDefinitions,activityRelations);
    GamaComparator<String, Integer> comparator = comparatorPool.getComparator(0);

    @Test
    public void testComparator(){

        LTS<Integer, String> concurrentLTS = MockupObjetsFarm.getLTSWithTwoActivitiesConcurrent();
        LTS<Integer, String> environment = MockupObjetsFarm.getTwoSimpleActivitiesEnvironment();
        LTS<Integer, String> sequentialLTS = MockupObjetsFarm.getLTSWithTwoActivitiesSequential();
        Set<String> controllableActions = MockupObjetsFarm.getControllableActions();

        Set<Fluent> fluents = fluentsFromActivities(activityDefinitions.getActivities());

        //TODO: Use schedulers for this tests ? I don't really need to schedule the environment in this case.

        comparingWithoutSchedulers(concurrentLTS, environment, sequentialLTS, controllableActions, fluents, Result.BETTER);
    }

    private void comparingWithoutSchedulers(LTS<Integer, String> concurrentLTS, LTS<Integer, String> environment, LTS<Integer, String> sequentialLTS, Set<String> controllableActions, Set<Fluent> fluents, Result expectedResult) {
        LTS<Pair<Integer,Integer>, String> concurrentComposed = utils.transformToReachability1(environment,concurrentLTS,finalStates);
        LTS<Pair<Integer,Integer>, String> sequentialComposed = utils.transformToReachability1(environment,sequentialLTS,finalStates);
        Set<Pair<Integer,Integer>> finalStatesPairs = new HashSet<>();
        finalStatesPairs.add(new Pair<Integer, Integer>(0,100));

        TimedAutomata<Pair<Integer, Integer>, String> timedAutomataConcurrent = getTimedAutomata(controllableActions, fluents, concurrentComposed, finalStatesPairs);

        TimedAutomata<Pair<Integer, Integer>, String> timedAutomataSequential = getTimedAutomata(controllableActions, fluents, sequentialComposed, finalStatesPairs);

        Gamma concurrentGama =comparator.calculateGamma(concurrentComposed, timedAutomataConcurrent);
        Gamma sequentialGama = comparator.calculateGamma(sequentialComposed, timedAutomataSequential);

        Result result = comparator.compareControllers(concurrentGama, sequentialGama);

        Assert.assertTrue(result.equals(expectedResult));
    }

    private TimedAutomata<Pair<Integer, Integer>, String> getTimedAutomata(Set<String> controllableActions, Set<Fluent> fluents, LTS<Pair<Integer, Integer>, String> sequentialComposed, Set<Pair<Integer, Integer>> finalStatesPairs) {
        FluentStateValuation<Pair<Integer,Integer>> valuationSequential = FluentUtils.getInstance().buildValuation(new MTSAdapter<>(sequentialComposed), fluents);
        return new TimedAutomata<>(sequentialComposed,activityDefinitions,finalStatesPairs, controllableActions, valuationSequential);
    }


    private void comparingWithSchedulers(LTS<Integer, String> concurrentLTS, LTS<Integer, String> environment, LTS<Integer, String> sequentialLTS, Set<String> controllableActions, Set<Fluent> fluents, Result expectedResult) {
        LTS<Pair<Integer,Integer>, String> concurrentComposed = utils.transformToReachability1(environment,concurrentLTS,finalStates);
        LTS<Pair<Integer,Integer>, String> sequentialComposed = utils.transformToReachability1(environment,sequentialLTS,finalStates);
        Set<Pair<Integer,Integer>> finalStatesPairs = new HashSet<>();
        finalStatesPairs.add(new Pair<Integer, Integer>(0,100));

        ResultCounter stats = new ResultCounter();
        Result result = null;

        SchedulerByComparator<Integer, String> schedulerByComparator = new SchedulerByComparator<Integer, String>(stats,result,comparatorPool, concurrentComposed,finalStatesPairs,sequentialComposed,finalStatesPairs, 1, controllableActions, fluents, activityDefinitions);
        SchedulerGenerator<Integer,String> schedulerGenerator = new SchedulerGenerator<>(environment,controllableActions,activityDefinitions);

        GenericChooser<Integer,String,Pair<Integer,Integer>> scheduler = schedulerGenerator.getScheduler();

        while(scheduler != null){
            schedulerByComparator.compare(scheduler, comparator);
            scheduler = schedulerGenerator.getScheduler();
        }

        if(result == null){
            result = Result.getResult(stats);
        }

        Assert.assertTrue(result.equals(expectedResult));
    }


    @Test
    public void testComparatorWithChoices(){
        LTS<Integer, String> concurrentLTS = MockupObjetsFarm.getLTSWithTwoActivitiesAndUncontrollableWaitConcurrent();
        LTS<Integer, String> sequentialLTS = MockupObjetsFarm.getLTSWithTwoActivitiesAndUncontrollableWaitSequential();
        LTS<Integer, String> environment = MockupObjetsFarm.getTwoSimpleActivitiesWithUncontrollableWaitEnvironment();
        Set<String> controllableActions    = MockupObjetsFarm.getControllableActions();

        Set<Fluent> fluents = fluentsFromActivities(activityDefinitions.getActivities());

        comparingWithoutSchedulers(concurrentLTS,environment,sequentialLTS,controllableActions,fluents, Result.INCOMPARABLES);
        comparingWithSchedulers(concurrentLTS,environment,sequentialLTS,controllableActions,fluents, Result.BETTER);

    }


    @Test
    public void testCalculateGammaOfOneActivityLTS(){
        LTS<Integer, String> sequentialLTS = MockupObjetsFarm.getLTSWithOneActivity();
        Set<String> controllableActions = MockupObjetsFarm.getControllableActions();
        Set<Fluent> fluents = fluentsFromActivities(activityDefinitions.getActivities());
        LTS<Pair<Integer,Integer>, String> sequentialComposed = utils.transformToReachability1(sequentialLTS,sequentialLTS,finalStates);
        Set<Pair<Integer,Integer>> finalStatesPairs = new HashSet<>();
        finalStatesPairs.add(new Pair<Integer, Integer>(100,100));
        TimedAutomata<Pair<Integer,Integer>,String> timedAutomata = getTimedAutomata(controllableActions,fluents,sequentialComposed,finalStatesPairs);

        Gamma gamma = comparator.calculateGamma(sequentialComposed, timedAutomata);

        Result res = comparator.compareControllers(gamma,gamma);

        Assert.assertTrue(res.equals(Result.EQUALLYGOOD));
    }


    @Test
    public void testConcurrentLTStoTA(){
        LTS<Integer, String> concurrentLTS = MockupObjetsFarm.getLTSWithTwoActivitiesConcurrent();
        Set<String> controllableActions = MockupObjetsFarm.getControllableActions();
        Set<Activity<String>> activities = activityDefinitions.getActivities();
        genericTestLTStoTA(concurrentLTS, controllableActions, activities);
    }

    @Test
    public void testSequentialLTStoTA(){
        LTS<Integer, String> sequentialLTS = MockupObjetsFarm.getLTSWithTwoActivitiesSequential();
        Set<String> controllableActions = MockupObjetsFarm.getControllableActions();
        Set<Activity<String>> activities = activityDefinitions.getActivities();
        genericTestLTStoTA(sequentialLTS, controllableActions, activities);
    }

    private void genericTestLTStoTA(LTS<Integer, String> lts, Set<String> controllableActions, Set<Activity<String>> activities) {
        Set<Fluent> fluents = fluentsFromActivities(activities);
        FluentStateValuation<Integer> valuation = FluentUtils.getInstance().buildValuation(new MTSAdapter<>(lts), fluents);
        TimedAutomata<Integer,String> automaton = new TimedAutomata<>(lts,activityDefinitions, finalStates, controllableActions, valuation);

        Assert.assertTrue(invariant(lts, automaton,finalStates, controllableActions, valuation));
    }


    private boolean invariant(LTS<Integer,String> lts, TimedAutomata<Integer,String> automaton, Set<Integer> finalStates , Set<String> controllableActions, FluentStateValuation<Integer> valuation){
        Map<Integer, TimedState<Integer,String>> indexedCopies = indexCopies(automaton);
        for(Integer state: lts.getStates()){
            TimedState<Integer,String> copy = indexedCopies.get(state);
            if (!validateUrgent(lts, controllableActions, state, copy, finalStates)){
                return false;
            }
            if (!validateRunningActivities(valuation, state, copy)) {
                return false;
            }

            if (validateTransitions(lts, automaton, indexedCopies, state, copy)){
                return false;
            }
            if(finalStates.contains(state)){
                if(!automaton.getFinalStates().contains(copy)){
                    return false;
                }
            }
        }
        return true;
    }

    private boolean validateTransitions(LTS<Integer, String> lts, TimedAutomata<Integer, String> automaton, Map<Integer, TimedState<Integer, String>> indexedCopies, Integer state, TimedState<Integer, String> copy) {
        if(lts.getTransitions(state).size() != automaton.getNumberOfTransitions(copy)){
            return true;
        }
        for(Pair<String, Integer> transition: lts.getTransitions(state)){
            boolean valid = false;
            TimedState<Integer,String> sink = indexedCopies.get(transition.getSecond());
            for(TimedTransition<Integer,String> timedTransition : automaton.getTransitions(copy,sink)){
                valid = timedTransition.getLabel().equals(transition.getFirst());
                break;
            }
            if(!valid)
                return true;
        }
        return false;
    }

    private boolean validateUrgent(LTS<Integer, String> lts, Set<String> controllableActions, Integer state, TimedState<Integer, String> copy, Set<Integer> finalStates) {
        boolean urgent = false;
        if(finalStates.contains(state)){
            urgent = true;
        }else{
            for(Pair<String,Integer> transition : lts.getTransitions(state)){
                if(controllableActions.contains(transition.getFirst())){
                    urgent = true;
                    break;
                }
            }
        }
        return urgent == copy.isUrgent();
    }

    private boolean validateRunningActivities(FluentStateValuation<Integer> valuation, Integer state, TimedState<Integer, String> copy) {
        if(copy.getRunningActivities().size() != valuation.getFluentsFromState(state).size()){
            return false;
        }
        for(Fluent fluent : valuation.getFluentsFromState(state)){
            boolean activityFound = false;
            for(Activity<String> activity: copy.getRunningActivities()){
                if(fluent.getName().equals(activity.getName())){
                    activityFound = true;
                    break;
                }
            }
            if(!activityFound){
                return false;
            }
        }
        return true;
    }

    private Map<Integer, TimedState<Integer,String>> indexCopies(TimedAutomata<Integer, String> automaton) {
        Map<Integer, TimedState<Integer,String>> indexedCopies = new HashMap<>();
        for (TimedState<Integer,String> timedState: automaton.getStates()){
            indexedCopies.put(timedState.getId(), timedState);
        }
        return indexedCopies;
    }


    private Set<Fluent> fluentsFromActivities(Set<Activity<String>>  activities){
        Set<Fluent> fluents = new HashSet<>();
        for (Activity<String> activity: activities){
            fluents.add(new FluentImpl (activity.getName(),stringsToSymbols(activity.getInitiatingActions()), stringsToSymbols(activity.getTerminatingActions()), false));
        }
        return fluents;
    }

    private Set<Symbol> stringsToSymbols(Set<String> events){
        Set<Symbol> symbols = new HashSet<>();
        for(String event : events){
            symbols.add(new SingleSymbol(event));
        }
        return symbols;
    }




}
