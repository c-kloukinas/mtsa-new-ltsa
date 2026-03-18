package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.partialOrderReduction.generalization;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MarkedWithIllegalLTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedWithIllegalLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Statistics;
import org.junit.Test;

import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;

import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.partialOrderReduction.generalization.IsomorphismCalculator.*;
import static org.junit.Assert.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class PartialOrderReductionGeneralizationTests {


    /// Strings del caso de los aviones

    private String approach(int i){
        return parametrizedString("approach",i);
    }

    private String land(int i){
        return parametrizedString("land",i);
    }

    private String landAll(){
        return "land.all";
    }

    final String crash() { return "crash"; }

    private String landCrash() { return "land.crash"; }

    private String airCrash(int height){ return parametrizedString("air.crash", height); }

    private String requestLand(int plane){
        return parametrizedString("requestLand", plane);
    }

    private String descend(int plane, int height){
        if(height == -1)
            return approach(plane);
        return doubleParametrizedString("descend", plane, height);
    }

    private String parametrizedString(String s, int i){
        return s + "."+i;
    }

    private String doubleParametrizedString(String s, int i, int j) { return parametrizedString(parametrizedString(s, i), j); }

    /// LTSS DEL CASO DE LOS AVIONES

    private MarkedWithIllegalLTS<Integer, String> plane(Integer planeId, Integer amountOfHeights){
        var plane = new MarkedWithIllegalLTSImpl<Integer,String>(0);
        plane.mark(0);
        for (int i = 0; i < amountOfHeights + 3; i++){
            plane.addState(i+1);
            plane.mark(i+1);
        }
        plane.addAction(requestLand(planeId));
        plane.addTransition(0, requestLand(planeId), 1);

        for (int i = 0; i < amountOfHeights + 1; i++){
            plane.addAction(descend(planeId, amountOfHeights - 1 - i));
            plane.addTransition(1,descend(planeId, amountOfHeights - 1 - i), i+2);
            plane.addTransition(i+1, descend(planeId, amountOfHeights - 1 - i), i + 2);
        }

        plane.addAction(land(planeId));
        plane.addTransition(amountOfHeights + 2, land(planeId), amountOfHeights + 3);

        plane.addAction(landAll());
        plane.addTransition(amountOfHeights + 3, landAll(), 0);

        return plane;
    }

    private MarkedWithIllegalLTS<Integer, String> rampMonitor(Integer amountOfPlanes){
        var rampMonitor = new MarkedWithIllegalLTSImpl<Integer,String>(0);
        rampMonitor.mark(0);
        rampMonitor.addState(-1);
        rampMonitor.makeIllegal(-1);

        for(int i = 1; i <= amountOfPlanes + 1; i ++){
            rampMonitor.addState(i);
            rampMonitor.mark(i);
        }

        rampMonitor.addAction(landCrash());
        for(int i = 0; i < amountOfPlanes; i++){
            rampMonitor.addAction(approach(i));
            rampMonitor.addTransition(0, approach(i), 1);
            rampMonitor.addAction(land(i));
            rampMonitor.addTransition(1, land(i), 0);
            rampMonitor.addTransition(1, approach(i), i + 2);
            rampMonitor.addTransition(i+2, landCrash(), -1);
        }

        return rampMonitor;
    }

    private MarkedWithIllegalLTS<Integer, String> heightMonitor(Integer heightMonitorId, Integer amountOfPlanes){
        var heightMonitor = new MarkedWithIllegalLTSImpl<Integer,String>(0);
        heightMonitor.mark(0);

        heightMonitor.addState(-1);
        heightMonitor.makeIllegal(-1);

        for (int i = 0; i < amountOfPlanes*amountOfPlanes; i++){
            heightMonitor.addState(i+1);
            heightMonitor.mark(i+1);
        }

        heightMonitor.addAction(airCrash(heightMonitorId));

        for(int i = 0; i < amountOfPlanes; i++){
            heightMonitor.addAction(descend(i, heightMonitorId));
            heightMonitor.addAction(descend(i, heightMonitorId - 1));
            heightMonitor.addTransition(0, descend(i, heightMonitorId - 1), 0);
        }

        for (int i = 0; i < amountOfPlanes; i++){
            int base = amountOfPlanes*i + 1;
            heightMonitor.addTransition(0, descend(i, heightMonitorId), base);
            heightMonitor.addTransition(base, descend(i, heightMonitorId-1), 0);
            for(int j = 0; j < amountOfPlanes; j++){
                if(j < i){
                    heightMonitor.addTransition(base, descend(j, heightMonitorId), base + j + 1);
                    heightMonitor.addTransition(base + j + 1, airCrash(heightMonitorId), -1);
                }
                if(j > i){
                    heightMonitor.addTransition(base, descend(j, heightMonitorId), base + j);
                    heightMonitor.addTransition(base + j, airCrash(heightMonitorId), -1);
                }
            }
        }

        return heightMonitor;
    }

    private MarkedWithIllegalLTS<Integer, String> ATGoal(int planes, int heights){
        var goal = new MarkedWithIllegalLTSImpl<Integer,String>(0);
        goal.addState(1);
        goal.mark(1);

        goal.addAction(landAll());
        goal.addTransition(0, landAll(), 1);

        for(int p = 0; p < planes; p++){
            goal.addAction(land(p));
            goal.addTransition(0, land(p), 0);
            goal.addTransition(1, land(p), 0);

            for(int h = 0; h < heights + 1; h++){
                goal.addAction(descend(p, h-1));
                goal.addTransition(0, descend(p, h-1), 0);
                goal.addTransition(1, descend(p, h-1), 0);
            }

        }
        return goal;
    }

    private ArrayList<MarkedWithIllegalLTS<Integer, String>> ATComponents(int planes, int heights){

        var components = new ArrayList<MarkedWithIllegalLTS<Integer, String>>(List.of());

        for(int i = 0; i < planes; i++)
            components.add(plane(i, heights));
        for(int i = 0; i < heights; i++)
            components.add(heightMonitor(i, planes));

        components.add(ATGoal(planes, heights));
        components.add(rampMonitor(planes));

        return components;
    }

    private Set<String> ATControllables(int planes, int heights){
        HashSet<String> controllables = new HashSet<>();
        for(int i = 0; i < planes; i++){
            controllables.add(land(i));
            controllables.add(approach(i));
            for(int j = 0; j < heights; j++){
                controllables.add(descend(i, j));
            }
        }
        return controllables;
    }

    /// LTSS PARA EJEMPLOS MÁS SIMPLES
    private MarkedWithIllegalLTSImpl<Integer, String> simplePlane(int i){
        var plane = new MarkedWithIllegalLTSImpl<Integer,String>(0);
        plane.addState(1);
        plane.addState(2);

        plane.addActions(List.of(approach(i),land(i),landAll()));

        plane.addTransition(0,approach(i),1);
        plane.addTransition(1,land(i),2);
        plane.addTransition(2,landAll(),0);

        plane.mark(0);
        plane.mark(1);
        plane.mark(2);

        return plane;
    }

    private MarkedWithIllegalLTSImpl<Integer, String> simpleAirPort(){
        var airPort = new MarkedWithIllegalLTSImpl<Integer, String>(0);
        airPort.addStates(List.of(1,2,3,4,5,6));
        airPort.addActions(List.of(approach(0),approach(1),land(0),land(1),crash()));

        airPort.addTransition(0,approach(0),1);
        airPort.addTransition(1,land(0),0);
        airPort.addTransition(1,approach(1),2);
        airPort.addTransition(2,crash(),3);

        airPort.addTransition(0,approach(1),4);
        airPort.addTransition(4,land(1),0);
        airPort.addTransition(4,approach(0),5);
        airPort.addTransition(5,crash(),6);

        airPort.mark(0);
        airPort.mark(1);
        airPort.mark(2);
        airPort.mark(4);
        airPort.mark(5);

        airPort.makeIllegal(3);
        airPort.makeIllegal(6);

        return airPort;
    }

    private ArrayList<MarkedWithIllegalLTS<Integer, String>> twoPlanesAndAirPort(){
        return new ArrayList<>(List.of(simplePlane(0), simplePlane(1), simpleAirPort()));
    }

    private MarkedWithIllegalLTSImpl<Integer,String> parametrizedVShapedLTS(int parameter){

        var vShapedLTS = new MarkedWithIllegalLTSImpl<Integer,String>(0);
        vShapedLTS.addState(1);
        vShapedLTS.addState(2);

        vShapedLTS.addAction("0to1.[" + parameter + "]");
        vShapedLTS.addAction("1to0.[" + parameter + "]");
        vShapedLTS.addAction("0to2.[" + parameter + "]");
        vShapedLTS.addAction("2to0.[" + parameter + "]");

        return vShapedLTS;
    }

    //Creo 2 ltss, uno con forma de V y otro con forma de ciclo y veo que no son isomorfos de manera clásica
    @Test
    public void sameLTSSAreIsomorphic(){

        var aLTS =  parametrizedVShapedLTS(0);
        var anEqualLTS = parametrizedVShapedLTS(0);

        assertTrue(areIsomorphicWithoutContext(anEqualLTS,aLTS,new HashSet<>()).isPresent());
    }

    @Test
    public void sameShapeButDifferentNameOfActionsLTSAreIsomorphic(){

        var aLTS =  parametrizedVShapedLTS(0);
        var anEqualLTS = parametrizedVShapedLTS(1);

        assertTrue(areIsomorphicWithoutContext(anEqualLTS,aLTS,new HashSet<>()).isPresent());
    }

    @Test
    public void sameShapeButDifferentInitialStates(){

        var anLTS =  parametrizedVShapedLTS(0);
        var otherLTSWithDifferentInitialState = parametrizedVShapedLTS(1);

        otherLTSWithDifferentInitialState.setInitialState(1);

        assertFalse(areIsomorphicWithoutContext(anLTS,otherLTSWithDifferentInitialState,new HashSet<>()).isPresent());
    }

    @Test
    public void sameShapeButDifferentMarkedStates(){

        var anLTS =  parametrizedVShapedLTS(0);
        var otherLTSWithMarkedState = parametrizedVShapedLTS(1);

        otherLTSWithMarkedState.mark(1);

        assertFalse(areIsomorphicWithoutContext(anLTS,otherLTSWithMarkedState,new HashSet<>()).isPresent());
    }

    @Test
    public void sameShapeButDifferentIllegalStates(){

        var anLTS =  parametrizedVShapedLTS(0);
        var otherLTSWithIllegalState = parametrizedVShapedLTS(1);

        otherLTSWithIllegalState.makeIllegal(1);

        assertFalse(areIsomorphicWithoutContext(anLTS,otherLTSWithIllegalState,new HashSet<>()).isPresent());
    }

    @Test
    public void differentShapedLTSAreNotIsomorphic(){

        var anLTS = parametrizedVShapedLTS(0);
        var otherLTS = parametrizedVShapedLTS(1);

        //A ambos le agrego una acción más que les cambia la forma
        anLTS.addAction("0to0");
        otherLTS.addAction("1to2");

        anLTS.addTransition(0,"0to0",0);
        otherLTS.addTransition(1,"1to2",2);

        //Pruebo de las dos maneras para asegurarme que el orden de los factores no altere al producto
        assertFalse(areIsomorphicWithoutContext(anLTS,otherLTS,new HashSet<>()).isPresent());
        assertFalse(areIsomorphicWithoutContext(otherLTS,anLTS,new HashSet<>()).isPresent());
    }

    @Test
    public void sameShapedLTSSharingActionInSamePlaceAreIsomorphic(){
        var plane0 = plane(0, 1);
        var plane1 = plane(1, 1);

        var f_a = areIsomorphicWithoutContext(plane0,plane1,new HashSet<>());

        assertTrue(f_a.isPresent());

        f_a.ifPresent(f_a_p->{

            assertEquals(land(1),f_a_p.apply(land(0)));
            assertEquals(land(0),f_a_p.apply(land(1)));

            assertEquals(landAll(),f_a_p.apply(landAll()));

            assertEquals(approach(1),f_a_p.apply(approach(0)));
            assertEquals(approach(0),f_a_p.apply(approach(1)));

            assertEquals(requestLand(1), f_a_p.apply(requestLand(0)));
            assertEquals(requestLand(0), f_a_p.apply(requestLand(1)));

            assertEquals(descend(1, 0), f_a_p.apply(descend(0,0)));
            assertEquals(descend(0, 0), f_a_p.apply(descend(1,0)));
        });
    }

    @Test
    public void sameShapedLTSSharingActionInDifferentPlaceAreNotIsomorphic(){
        var plane0 = new MarkedWithIllegalLTSImpl<Integer,String>(0);
        plane0.addState(1);
        plane0.addState(2);

        var plane1 = new MarkedWithIllegalLTSImpl<Integer,String>(0);
        plane1.addState(1);
        plane1.addState(2);

        plane0.addActions(List.of("approach.0","land.0","land.all"));
        plane1.addActions(List.of("approach.1","land.1","land.all"));

        plane0.addTransition(0,"approach.0",1);
        plane0.addTransition(1,"land.0",2);
        plane0.addTransition(2,"land.all",0);

        plane1.addTransition(0,"approach.1",1);
        plane1.addTransition(1,"land.all",2);
        plane1.addTransition(2,"land.1",0);

        assertFalse(areIsomorphicWithoutContext(plane0,plane1,new HashSet<>()).isPresent());
    }

    @Test
    public void airPortCantDifferBetweenPlanesWithSameBehavior(){
        var plane0 = simplePlane(0);
        var plane1 = simplePlane(1);

        var f_a =  areIsomorphicWithoutContext(plane0,plane1,new HashSet<>()).get();

        var airPort = new MarkedWithIllegalLTSImpl<Integer, String>(0);
        airPort.addStates(List.of(1,2,3,4,5,6));
        airPort.addActions(List.of(approach(0),approach(1),land(0),land(1),crash()));

        airPort.addTransition(0,approach(0),1);
        airPort.addTransition(1,land(0),0);
        airPort.addTransition(1,approach(1),2);
        airPort.addTransition(2,crash(),3);

        airPort.addTransition(0,approach(1),4);
        airPort.addTransition(4,land(1),0);
        airPort.addTransition(4,approach(0),5);
        airPort.addTransition(5,crash(),6);

        Optional<Function<Integer, Integer>> f_s = cantDifferBetween(airPort,plane0,plane1,f_a);

        assertTrue(f_s.isPresent());
        f_s.ifPresent(f_s_value -> {
            assertEquals((Integer) 0,f_s_value.apply(0));
            assertEquals((Integer) 1,f_s_value.apply(4));
            assertEquals((Integer) 2,f_s_value.apply(5));
            assertEquals((Integer) 3,f_s_value.apply(6));
            assertEquals((Integer) 4,f_s_value.apply(1));
            assertEquals((Integer) 5,f_s_value.apply(2));
            assertEquals((Integer) 6,f_s_value.apply(3));
        });
    }

    @Test
    public void airPortCanDifferBetweenPlanesWithSameBehaviourButDifferentOutcomes() {
        var plane0 = simplePlane(0);
        var plane1 = simplePlane(1);

        var f_a =  areIsomorphicWithoutContext(plane0,plane1,new HashSet<>()).get();

        var airPort = new MarkedWithIllegalLTSImpl<Integer, String>(0);
        airPort.addStates(List.of(1,2,3,4,5,6));
        airPort.addActions(List.of(approach(0),approach(1),land(0),land(1),"Muerte","Viven todos"));

        airPort.addTransition(0,approach(0),1);
        airPort.addTransition(1,land(0),0);
        airPort.addTransition(1,approach(1),2);
        airPort.addTransition(2,"Muerte",3);

        airPort.addTransition(0,approach(1),4);
        airPort.addTransition(4,land(1),0);
        airPort.addTransition(4,approach(0),5);
        airPort.addTransition(5,"Viven todos",6);

        Optional<Function<Integer, Integer>> f_s = cantDifferBetween(airPort,plane0,plane1,f_a);

        assertFalse(f_s.isPresent());
    }

    @Test
    public void airPortCanDifferBetweenPlanesWithDifferentBehaviour() {
        var plane0 = simplePlane(0);
        var plane1 = simplePlane(1);

        var f_a =  areIsomorphicWithoutContext(plane0,plane1,new HashSet<>()).get();

        var airPort = new MarkedWithIllegalLTSImpl<Integer, String>(0);
        airPort.addStates(List.of(1,2,4,5,6));
        airPort.addActions(List.of(approach(0),approach(1),land(0),land(1),crash()));

        airPort.addTransition(0,approach(0),1);
        airPort.addTransition(1,land(0),0);
        airPort.addTransition(1,approach(1),2);
        airPort.addTransition(2,approach(1),2);

        airPort.addTransition(0,approach(1),4);
        airPort.addTransition(4,land(1),0);
        airPort.addTransition(4,approach(0),5);
        airPort.addTransition(5,crash(),6);

        Optional<Function<Integer, Integer>> f_s = cantDifferBetween(airPort,plane0,plane1,f_a);

        assertFalse(f_s.isPresent());
    }

    @Test
    public void computeIsomorphismsIsEmptyWhenThereAroNoIsomorphs() {

        var plane0 = simplePlane(0);
        var plane1 = simplePlane(1);
        var airPort = simpleAirPort();

        ArrayList<MarkedWithIllegalLTS<Integer, String>> ltss = new ArrayList<>(List.of(plane0,plane1,airPort));

        List<IsomorphicGroup<Integer, String>> isomorphismGroups = computeIsomorphisms(ltss, Set.of(approach(0)));

        assertEquals(0, isomorphismGroups.size());
    }

    @Test
    public void computeIsomorphismsHasIsomorphismGroups() {

        var ltss = ATComponents(3, 3);

        var isomorphicGroups = computeIsomorphisms(ltss, ATControllables(3, 3));

        assertEquals(1, isomorphicGroups.size());
        var group = isomorphicGroups.get(0);

        assertTrue(group.getMembers().containsAll(Set.of(0,1,2)));

        //No voy a probar todo porque puedo estar una vida, chequeo solo para el rampMonitor que es el más "difícil" y uno de los aviones distinto a los otro sdos
        BiFunction<Integer, Integer, Integer> fs1_2 = (k, e) -> group.getEquivalentState(1,2,k,e);

        var plane0 = plane(0,0);

        for(Integer e : plane0.getStates()){
            assertEquals(e, fs1_2.apply(0, e));
        }

        Function<Integer, Integer> fs_rampMonitor = (e) -> fs1_2.apply(7, e);

        assertEquals((Integer) 0, fs_rampMonitor.apply(0));
        assertEquals((Integer) 1, fs_rampMonitor.apply(1));
        assertEquals((Integer) (-1), fs_rampMonitor.apply(-1));

        assertEquals((Integer) 3, fs_rampMonitor.apply(4));
        assertEquals((Integer) 4, fs_rampMonitor.apply(3));
    }

    @Test
    public void compositionalStateCacheComputesTransitionsCorrectly(){

        var ltss = twoPlanesAndAirPort();

        var stateCache = new CompositionalStateCache<>(ltss,Set.of());

        var transitions = stateCache.getTransitions(new ArrayList<>(List.of(0,0,0)));

        assertEquals(2, transitions.size());
        assertHasTransition(transitions, approach(0), List.of(1,0,1));
        assertHasTransition(transitions, approach(1), List.of(0,1,4));

        transitions = stateCache.getTransitions(new ArrayList<>(List.of(1,0,1)));
        assertEquals(2, transitions.size());
        assertHasTransition(transitions, approach(1), List.of(1,1,2));
        assertHasTransition(transitions, land(0), List.of(2,0,0));

        transitions = stateCache.getTransitions(new ArrayList<>(List.of(1,1,2)));
        assertEquals(1, transitions.size());
        assertHasTransition(transitions, crash(), List.of(1,1,3));

        transitions = stateCache.getTransitions( new ArrayList<>(List.of(2,0,0)));
        assertEquals(1, transitions.size());
        assertHasTransition(transitions, approach(1), List.of(2,1,4));

        transitions = stateCache.getTransitions(new ArrayList<>(List.of(2,1,4)));
        assertEquals(1, transitions.size());
        assertHasTransition(transitions, land(1), List.of(2,2,0));

        transitions = stateCache.getTransitions(new ArrayList<>(List.of(2,2,0)));
        assertEquals(1, transitions.size());
        assertHasTransition(transitions, landAll(), List.of(0,0,0));

        transitions = stateCache.getTransitions(new ArrayList<>(List.of(0,1,4)));
        assertEquals(2, transitions.size());
        assertHasTransition(transitions, approach(0), List.of(1,1,5));
        assertHasTransition(transitions, land(1), List.of(0,2,0));

        transitions = stateCache.getTransitions(new ArrayList<>(List.of(1,1,5)));
        assertEquals(1, transitions.size());
        assertHasTransition(transitions, crash(), List.of(1,1,6));

        transitions = stateCache.getTransitions(new ArrayList<>(List.of(0,2,0)));
        assertEquals(1, transitions.size());
        assertHasTransition(transitions, approach(0), List.of(1,2,1));

        transitions = stateCache.getTransitions(new ArrayList<>(List.of(1,2,1)));
        assertEquals(1, transitions.size());
        assertHasTransition(transitions, land(0), List.of(2,2,0));
    }

    public <State, Action> void assertHasTransition(ArrayList<Pair<Action, ArrayList<State>>> transitions, Action l, List<State> destination){
        assertTrue(transitions.stream().anyMatch(pair -> pair.getFirst().equals(l) && pair.getSecond().equals(destination)));
    }

    @Test
    public void compositionalStateCacheComputesRepresentative(){
        var ltss = new ArrayList<>(twoPlanesAndAirPort());

        var stateCache = new CompositionalStateCache<>(ltss, Set.of());

        assertEquals(List.of(0,0,0), stateCache.getRepresentative(new ArrayList<>(List.of(0,0,0))));

        assertEquals(List.of(0,1,4), stateCache.getRepresentative(new ArrayList<>(List.of(1,0,1))));
        assertEquals(List.of(0,1,4), stateCache.getRepresentative(new ArrayList<>(List.of(0,1,4))));

        assertEquals(List.of(1,1,2), stateCache.getRepresentative((new ArrayList<>(List.of(1,1,2)))));
        assertEquals(List.of(1,1,2), stateCache.getRepresentative((new ArrayList<>(List.of(1,1,5)))));

        assertEquals(List.of(1,1,3), stateCache.getRepresentative((new ArrayList<>(List.of(1,1,3)))));
        assertEquals(List.of(1,1,3), stateCache.getRepresentative((new ArrayList<>(List.of(1,1,6)))));

        assertEquals(List.of(0,2,0), stateCache.getRepresentative((new ArrayList<>(List.of(2,0,0)))));
        assertEquals(List.of(0,2,0), stateCache.getRepresentative((new ArrayList<>(List.of(0,2,0)))));

        assertEquals(List.of(1,2,1), stateCache.getRepresentative((new ArrayList<>(List.of(2,1,4)))));
        assertEquals(List.of(1,2,1), stateCache.getRepresentative((new ArrayList<>(List.of(1,2,1)))));

        assertEquals(List.of(2,2,0), stateCache.getRepresentative((new ArrayList<>(List.of(2,2,0)))));

    }

    public void assertHaveTheSameTransitions(MarkedWithIllegalLTS<Long, String> expected, MarkedWithIllegalLTS<Long, String> actual) {

        Map<Long, Long> expectedToActual = new HashMap<>();
        ArrayDeque<Pair<Long, Long>> queue = new ArrayDeque<>();

        Long initExpected = expected.getInitialState();
        Long initActual = actual.getInitialState();
        expectedToActual.put(initExpected, initActual);
        queue.add(new Pair<>(initExpected, initActual));

        while (!queue.isEmpty()) {
            var pair = queue.poll();
            var eExpected = pair.getFirst();
            var eActual = pair.getSecond();

            BinaryRelation<String, Long> transExpected = expected.getTransitions(eExpected);
            Set<String> labelsExpected = transExpected.stream()
                    .map(Pair::getFirst)
                    .collect(Collectors.toSet());
            BinaryRelation<String, Long> transActual = actual.getTransitions(eActual);
            Set<String> labelsActual = transActual.stream()
                    .map(Pair::getFirst)
                    .collect(Collectors.toSet());

            assertEquals(labelsExpected, labelsActual);

            for (var transition : transExpected) {

                var l = transition.getFirst();

                Set<Long> destinationsExpected = transExpected.getImage(l);
                Set<Long> destinationsActual = transActual.getImage(l);

                assertEquals(destinationsExpected.size(), destinationsActual.size());

                //Asumo que solo tiene un destino o ninguno
                if(destinationsExpected.isEmpty())
                    continue;

                Long dExpected = destinationsExpected.iterator().next();
                Long dActual = destinationsActual.iterator().next();

                assertEquals(expected.isMarked(dExpected), actual.isMarked(dActual));
                assertEquals(expected.isIllegal(dExpected), actual.isIllegal(dActual));

                //Si ya lo vimos no lo agrego a la cola
                if (expectedToActual.containsKey(dExpected)) {
                    assertEquals(expectedToActual.get(dExpected), dActual);
                } else {
                    expectedToActual.put(dExpected, dActual);
                    queue.add(new Pair<>(dExpected, dActual));
                }
            }
        }
    }


    @Test
    public void createCompactPlantWorksCorrectly(){
        var dcs = new PORControllerSynthesizer<>(twoPlanesAndAirPort(), Set.of(), new Statistics());

        var compactPlant = dcs.createCompactPlant();

        var expectedCompactPlant = new MarkedWithIllegalLTSImpl<Long, String>(0L);
        expectedCompactPlant.addStates(Set.of(1L, 2L, 3L, 4L, 5L, 6L));
        expectedCompactPlant.addActions(Set.of(approach(0), approach(1), land(0), land(1), landAll(), crash()));

        expectedCompactPlant.addTransition(0L, approach(0), 1L);
        expectedCompactPlant.addTransition(0L, approach(1), 1L);

        expectedCompactPlant.addTransition(1L, approach(0), 2L);
        expectedCompactPlant.addTransition(2L, crash(), 3L);

        expectedCompactPlant.addTransition(1L, land(1), 4L);
        expectedCompactPlant.addTransition(4L, approach(0), 5L);
        expectedCompactPlant.addTransition(5L, land(0), 6L);
        expectedCompactPlant.addTransition(6L, landAll(), 0L);

        expectedCompactPlant.mark(0L);
        expectedCompactPlant.mark(1L);
        expectedCompactPlant.mark(2L);
        expectedCompactPlant.mark(4L);
        expectedCompactPlant.mark(5L);
        expectedCompactPlant.mark(6L);

        expectedCompactPlant.makeIllegal(3L);

        assertHaveTheSameTransitions(expectedCompactPlant, compactPlant);
    }


}
