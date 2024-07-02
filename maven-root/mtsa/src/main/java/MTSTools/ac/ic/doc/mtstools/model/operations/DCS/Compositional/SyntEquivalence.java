package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.lts.LTSOutput;
import org.codehaus.plexus.personality.plexus.lifecycle.phase.Suspendable;
import org.ejml.data.DMatrixRMaj;
import org.javatuples.Triplet;

import java.util.*;

import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.Utils.translateFromOriginal;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class SyntEquivalence {

    private final Vector<HashMap<String, String>> totalTranslator;
    private HashMap<Long, Long> referenceStateToClass;
    private HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel;
    private DMatrixRMaj existUncontrollableLocalPathMatrix;
    private HashSet<Triplet> repeatedTriplets = new HashSet<>();
    private boolean weak = false;
    private Map<Long, Map<Long, Boolean>>  existUncontrollableLocalPath;



    public SyntEquivalence(Vector<HashMap<String, String>> totalTranslator,
                           HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel,
                           DMatrixRMaj existUncontrollableLocalPathMatrix, Map<Long, Map<Long, Boolean>> existUncontrollableLocalPath, LTSOutput output) {
        this.totalTranslator = totalTranslator;
        this.sourceWithLabel = sourceWithLabel;
        this.existUncontrollableLocalPath = existUncontrollableLocalPath;
        this.existUncontrollableLocalPathMatrix = existUncontrollableLocalPathMatrix;
    }

    public HashMap<Long, Long> getReferenceStateToClass() {
        return referenceStateToClass;
    }

    /**
     *
     * @param env
     * @param labels
     * @param controllableActions
     * @param fluents
     * @return
     * @throws Exception
     */
    public List<Pair<Set<Long>, Set<Long>>> WSOE(MTS<Long, String> env,
                                                 Pair<Vector<String>, Vector<String>> labels,
                                                 Set<String> controllableActions,
                                                 Set<Fluent> fluents, LTSOutput output) throws Exception {
        Vector<String> allLabels = labels.getFirst();
        Vector<String> localLabels = labels.getSecond();

        Set<String> uncontrollableLabels = new HashSet<>(allLabels);
        uncontrollableLabels.removeAll(controllableActions);

        HashSet<String> allInitiatingActions = new HashSet<>();
        for(Fluent fluent : fluents) {
            for (Symbol initiatingAction : fluent.getInitiatingActions()) {
                allInitiatingActions.addAll(translateFromOriginal(initiatingAction.toString(), totalTranslator));
                String stringAction = initiatingAction.toString();
                allInitiatingActions.add(stringAction);
            }
        }

        localLabels.removeAll(allInitiatingActions);
        // localLabels.removeAll(uncontrollableLabels);

        // partition = List < (splitlist, states) >
        List<Pair<Set<Long>, Set<Long>>> partition
                = new ArrayList(Collections.singleton(new Pair<Set<Long>, Set<Long>>(new HashSet<>(), (new HashSet<>(env.getStates())))));
        Set<String> alphabet = env.getActions();
        boolean stablePartitionReached = false;

        // map state -> equivalence class
        referenceStateToClass = new HashMap<>();
        // initializing
        for(Long state : env.getStates()){
            referenceStateToClass.put(state, Long.valueOf(0));
        }

        int i = 100;
        while(i>0){
            for(Pair<Set<Long>, Set<Long>> splitter : new ArrayList<>(partition)){
                for(String action : alphabet){
                    stablePartitionReached
                            = SplitOn(env,
                                    partition,
                                    splitter.getSecond(),
                                    action,
                                    alphabet,
                                    controllableActions,
                                    localLabels,
                                    allInitiatingActions);
                }
            }
            i--;
        }


        return partition;
    }

    private boolean SplitOn(MTS<Long, String> env, List<Pair<Set<Long>, Set<Long>>> partition, Set<Long> splitter, String action, Set<String> envActions, Set<String> controllableActions, Vector<String> localLabels, HashSet<String> allInitiatingActions) throws Exception {

        Set<String> uncontrollableActions = new HashSet<>(envActions);
        uncontrollableActions.removeAll(controllableActions);

        boolean isLocalAction = localLabels.contains(action);
        boolean isUncontrollableAction = uncontrollableActions.contains(action);

        if(isUncontrollableAction){
            for(Long end : splitter){
                // lines 3 to 5 algorithm2
                //Set<Long> sourcesByUncontrollableLocalPath = sourceWithLabel.get(end).getOrDefault(action, new HashSet<>());
                Set<Long> sourcesByUncontrollableLocalPath = getSourcesByUncontrollableLocalPath2(end, action, isLocalAction);
                for(Long source : sourcesByUncontrollableLocalPath){
                    // line 4 of algorithm
                    // 4: move src to split list in [src]
                    Pair<Set<Long>, Set<Long>> equivalenceClassOfSrc = partition.get(Math.toIntExact(referenceStateToClass.get(source)));
                    equivalenceClassOfSrc = partition.get(Math.toIntExact(referenceStateToClass.get(source)));
                    equivalenceClassOfSrc.getFirst().add(source);
                }
            }
        }else{
            // lines 8 to 11
            for(Long end : splitter){
                BS(action, end, partition, localLabels, env, controllableActions, allInitiatingActions);
            }
        }


        /** lines 12-16 of SplitOn paper's algorithm **/
        int idx = 0;
        boolean partitionChangeHappens = false;

        for( Pair<Set<Long>, Set<Long>> equivalenceClass : new ArrayList<>(partition) ){

            Set<Long> equivalenceSplitList = equivalenceClass.getFirst();
            Set<Long> equivalenceStates = equivalenceClass.getSecond();

            boolean emptySplitList = equivalenceSplitList.isEmpty();
            boolean fullSplitList = (equivalenceSplitList.size()== equivalenceStates.size());
            boolean hasTrivialSplitList = ( emptySplitList | fullSplitList);

            if(!hasTrivialSplitList){
                // line 14 of algorithm
                Pair<Set<Long>, Set<Long>> actualPartition = partition.get(idx);
                Pair<Set<Long>, Set<Long>> newClass = new Pair<>(new HashSet<>(), new HashSet<>(actualPartition.getFirst()));
                for(Long statesToChangeClass : actualPartition.getFirst()){
                    referenceStateToClass.put(statesToChangeClass, Long.valueOf(partition.size()));
                }
                Set<Long> splittedActualStates = actualPartition.getSecond();
                splittedActualStates.removeAll(actualPartition.getFirst());
                actualPartition.getFirst().clear();
                partition.add(newClass);
                partitionChangeHappens=true;
            }
            idx++;
        }

        for(Pair<Set<Long>, Set<Long>> classPartition : partition){
            classPartition.getFirst().clear();
        }

        return partitionChangeHappens;

    }

    private void BS(String action, Long end, List<Pair<Set<Long>, Set<Long>>> partition, Vector<String> localLabels, MTS<Long, String> env, Set<String> controllableActions, HashSet<String> allInitiatingActions) {

        ArrayDeque<Triplet> queue = new ArrayDeque<>();
        Long noneStartClass = Long.valueOf(-1);

        // BS Algorithm uses triple structure in a queue
        // triple --> < currentState, searchInSecondPartOfThePath, startClass >
        Triplet<Long, Boolean, Long> queueTriple = new Triplet<Long, Boolean, Long>(end, true, noneStartClass);
        queue.add(queueTriple);

        while(!queue.isEmpty()){ // main loop 3rd line of algorithm

            Triplet currentTriple = queue.pop();
            Long currentState = (Long) currentTriple.getValue0();
            Boolean searchInSecondPartOfThePath = (Boolean) currentTriple.getValue1();
            Long startClass = (Long) currentTriple.getValue2();


            if(!searchInSecondPartOfThePath){ // line 5 of algorithm

                boolean startClassIsNone = startClass.equals(noneStartClass);
                Long currentStateClass = referenceStateToClass.get(currentState);
                boolean startClassEqualsCurrentStateClass = startClass.equals(currentStateClass);

                if(startClassIsNone || startClassEqualsCurrentStateClass){ // line 6 of BS Algorithm
                    // Line7: move currentState to split list in [currentState]
                    Pair<Set<Long>, Set<Long>> equivalenceClassOfSrc = partition.get(Math.toIntExact(referenceStateToClass.get(currentState)));
                    equivalenceClassOfSrc.getFirst().add(currentState);
                }

                // for of line9
                HashMap<String, Set<Long>> sourcesOfCurrent = sourceWithLabel.computeIfAbsent(currentState, k -> null);
                assertNotNull(sourcesOfCurrent);

                for(Map.Entry<String, Set<Long>> source : sourcesOfCurrent.entrySet()){
                    String sourceLabel = source.getKey();
                    if(localLabels.contains(sourceLabel)){
                        Triplet<Long, Boolean, Long> addedTriple;
                        Set<Long> sourceStates = source.getValue();

                        if(!controllableActions.contains(sourceLabel)){
                            // line 11
                            for(Long sourceState : sourceStates){
                                addedTriple = new Triplet<Long, Boolean, Long>(sourceState, false, startClass);
                                if(!repeatedTriplets.contains(addedTriple))
                                    queue.add(addedTriple);
                                repeatedTriplets.add(addedTriple);
                            }

                        }else if(startClassIsNone || startClassEqualsCurrentStateClass){
                            // line 13
                            for(Long sourceState : sourceStates) {
                                addedTriple = new Triplet<Long, Boolean, Long>(sourceState, false, referenceStateToClass.get(currentState));
                                if(!repeatedTriplets.contains(addedTriple))
                                    queue.add(addedTriple);
                                repeatedTriplets.add(addedTriple);
                            }
                        }

                    }
                }

            }else{ // line 16 of algorithm

                if(weak){
                    // TODO LINE 17 TO 40
                    Set<Long> sources = new HashSet<>();
                    for(Long source : sources) {
                        BinaryRelation<String, Long> sourceTransitions = env.getTransitions(source, MTS.TransitionType.REQUIRED);
                        boolean controllable = true;

                        for (Pair<String, Long> sourceTransition : sourceTransitions) {

                            String label = sourceTransition.getFirst();
                            Long dstState = sourceTransition.getSecond();

                            if (dstState.equals(currentState) && localLabels.contains(label)) {
                                controllable = true;

                                Set<Long> succesors = getUncontrollableLocalsDstOf(source, controllableActions, localLabels);

                                Long classOfSrc = referenceStateToClass.get(source);
                                Long classOfCurrent = referenceStateToClass.get(currentState);
                                Long classOfEnd = referenceStateToClass.get(end);

                                for (Long succ : succesors) {
                                    if (!referenceStateToClass.get(succ).equals(classOfSrc)
                                            || !referenceStateToClass.get(succ).equals(classOfCurrent)
                                            || !referenceStateToClass.get(succ).equals(classOfEnd)) {
                                        controllable = false;
                                    } else {
                                        // line 23
                                        BinaryRelation<String, Long> succStateTransitions = env.getTransitions(succ, MTS.TransitionType.REQUIRED);
                                        HashSet<Long> succStateSuccessors = new HashSet<Long>();
                                        for (Pair<String, Long> succStateTrans : succStateTransitions) {
                                            if (!localLabels.contains(succStateTrans.getFirst()) && !controllableActions.contains(succStateTrans.getFirst())) {
                                                // line 24-26
                                                succStateSuccessors.add(succStateTrans.getSecond());
                                            }
                                        }

                                        // 24: if not [end ] γ ⇒u [succ′] then
                                        for (Long succStateSuccesor : succStateSuccessors) {
                                            if (!classGetsAnotherThroughUncontrollable(end, succStateSuccesor, localLabels, env, partition, controllableActions))
                                                controllable = false;
                                        }
                                    }

                                }
                            }
                        }


                        // line 30
                        if (controllable) {
                            // line 31
                            queue.add(new Triplet(source, true, noneStartClass));
                        }
                    }

                } // end for of line 33

                if(localLabels.contains(action)){ // line 34
                    Triplet addedTriple = new Triplet(currentState, false, noneStartClass);
                    if(!repeatedTriplets.contains(addedTriple))
                        queue.add(addedTriple);
                    repeatedTriplets.add(addedTriple);
                }else{
                    //lines 34-39

                    //Set<Long> sourcesOfCurrent = getSourcesOf(currentState);
                    HashMap<String, Set<Long>> sourcesOfCurrent = sourceWithLabel.computeIfAbsent(currentState, k -> new HashMap<>());

                    for(Map.Entry<String, Set<Long>> source : sourcesOfCurrent.entrySet()){
                        if(source.getKey().equals(action)){
                            for(Long sourceState : source.getValue()){
                                Triplet addedTriple = new Triplet(sourceState, false, noneStartClass);
                                if(!repeatedTriplets.contains(addedTriple))
                                    queue.add(addedTriple);
                                repeatedTriplets.add(addedTriple);
                            }
                        }
                    }
                } // end if line 40
            } // end if line 41
        } // end while line 42
    }


    /*
    private Set<Long> getSourcesByUncontrollableLocalPath(Long end, String action, boolean isLocalAction) {

        /** we have two options:
         * 1) if isLocalAction, the sources will be all local/uncontrollable paths
         * 2) if is not a local action, the sources will have  unc/loc paths before and after action.


        Set<Long> sources = new HashSet<>();
        if(isLocalAction){
            // * 1) if isLocalAction, the sources will be all local/uncontrollable paths
            for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                if(sourceByLocalUncontrollable.getValue().containsKey(end)){
                    sources.add(sourceByLocalUncontrollable.getKey());
                }
            }
        }else{
            // * 2) if is not a local action, the sources will have  unc/loc paths before and after action.
            HashSet<Long> intermediateSources = new HashSet<Long>();
            for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                if(sourceByLocalUncontrollable.getValue().containsKey(end)){
                    intermediateSources.add(sourceByLocalUncontrollable.getKey());
                }
            }

            // now we want to check if intermediateSources have a predecessor taking "action" label
            for(Long intermediateSource : intermediateSources){
                if(sourceWithLabel.get(intermediateSource).containsKey(action)){
                    sources.addAll(sourceWithLabel.get(intermediateSource).get(action));
                }
            }

            // now i want to add all sources of actual sources by unc/loc paths
            Set<Long> finalSources = new HashSet<Long>();
            for(Long source : sources){
                for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                    if(sourceByLocalUncontrollable.getValue().containsKey(source) && source!= sourceByLocalUncontrollable.getKey()){
                        finalSources.add(sourceByLocalUncontrollable.getKey());
                    }
                }
            }
            sources.addAll(finalSources);
        }

        return sources;
    } */

    private Set<Long> getSourcesByUncontrollableLocalPath(Long end, String action, boolean isLocalAction) {

        /** we have two options:
         * 1) if isLocalAction, the sources will be all local/uncontrollable paths
         * 2) if is not a local action, the sources will have  unc/loc paths before and after action.
         */

        Set<Long> sources = new HashSet<>();
        if(isLocalAction){
            // * 1) if isLocalAction, the sources will be all local/uncontrollable paths
            for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                if(sourceByLocalUncontrollable.getValue().containsKey(end)){
                    sources.add(sourceByLocalUncontrollable.getKey());
                }
            }
        }else{
            // * 2) if is not a local action, the sources will have  unc/loc paths before and after action.
            HashSet<Long> intermediateSources = new HashSet<Long>();
            for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                if(sourceByLocalUncontrollable.getValue().containsKey(end)){
                    intermediateSources.add(sourceByLocalUncontrollable.getKey());
                }
            }

            // now we want to check if intermediateSources have a predecessor taking "action" label
            for(Long intermediateSource : intermediateSources){
                if(sourceWithLabel.get(intermediateSource).containsKey(action)){
                    sources.addAll(sourceWithLabel.get(intermediateSource).get(action));
                }
            }

            // now i want to add all sources of actual sources by unc/loc paths
            Set<Long> finalSources = new HashSet<Long>();
            for(Long source : sources){
                for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                    if(sourceByLocalUncontrollable.getValue().containsKey(source) && source!= sourceByLocalUncontrollable.getKey()){
                        finalSources.add(sourceByLocalUncontrollable.getKey());
                    }
                }
            }
            sources.addAll(finalSources);
        }

        return sources;
    }

    private Set<Long> getSourcesByUncontrollableLocalPath2(Long end, String action, boolean isLocalAction) {

        /** we have two options:
         * 1) if isLocalAction, the sources will be all local/uncontrollable paths
         * 2) if is not a local action, the sources will have  unc/loc paths before and after action.
         */

        Long adjustedEnd=end;
        if(end==-1)
            adjustedEnd= Long.valueOf(existUncontrollableLocalPathMatrix.getNumCols()-1);


        Set<Long> sources = new HashSet<>();
        Set<Long> sources2 = new HashSet<>();
        if(isLocalAction){
            // * 1) if isLocalAction, the sources will be all local/uncontrollable paths
            for(int possibleSources = 0; possibleSources < existUncontrollableLocalPathMatrix.getNumRows()-1; possibleSources++){
                if(existUncontrollableLocalPathMatrix.get(possibleSources, Math.toIntExact(adjustedEnd))>0){
                    if(possibleSources!=existUncontrollableLocalPathMatrix.getNumRows()-1){
                        sources.add(Long.valueOf(possibleSources));
                    }
                }
            }

            /*
            for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                if(sourceByLocalUncontrollable.getValue().containsKey(end)){
                    sources2.add(sourceByLocalUncontrollable.getKey());
                }
            }

            if(!sources.equals(sources2))
                System.currentTimeMillis();*/
        }else{
            // * 2) if is not a local action, the sources will have  unc/loc paths before and after action.
            HashSet<Long> intermediateSources = new HashSet<Long>();
            HashSet<Long> intermediateSources2 = new HashSet<Long>();


            for(int possibleSources = 0; possibleSources < existUncontrollableLocalPathMatrix.getNumRows()-1; possibleSources++){
                if(existUncontrollableLocalPathMatrix.get(possibleSources, Math.toIntExact(adjustedEnd))>0){
                    if(possibleSources!=existUncontrollableLocalPathMatrix.getNumRows()-1){
                        intermediateSources.add(Long.valueOf(possibleSources));
                    }
                }
            }



            // now we want to check if intermediateSources have a predecessor taking "action" label
            for(Long intermediateSource : intermediateSources){
                Long adaptedIntermediateSource = intermediateSource;

                if(sourceWithLabel.get(adaptedIntermediateSource).containsKey(action)){
                    sources.addAll(sourceWithLabel.get(adaptedIntermediateSource).get(action));
                }
            }


            // now i want to add all sources of actual sources by unc/loc paths
            Set<Long> finalSources = new HashSet<Long>();
            Set<Long> finalSources2 = new HashSet<Long>();


            for(Long source : sources){
                for(int possibleSources = 0; possibleSources < existUncontrollableLocalPathMatrix.getNumRows()-1; possibleSources++){
                    if(existUncontrollableLocalPathMatrix.get(possibleSources, Math.toIntExact(source))>0 && source!= possibleSources){
                        finalSources.add(Long.valueOf(possibleSources));
                    }
                }
            }

/*
            for(Long source : sources){
                for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                    if(sourceByLocalUncontrollable.getValue().containsKey(source) && source!= sourceByLocalUncontrollable.getKey()){
                        finalSources2.add(sourceByLocalUncontrollable.getKey());
                    }
                }
            } */

            sources.addAll(finalSources);
        }


        return sources;
    }


    public Pair<MTS<Long, String>, MTS<Long, String>> minimiseWithPartition(List<Pair<Set<Long>, Set<Long>>> partition,
                                                                            MTS<Long, String> env, Vector<String> localAlphabet, HashSet<String> translatedControllableLabels, Map<String, String> translatorControllable) {


        MTS<Long, String> result = new MTSImpl<Long, String>(0L);
        for(int i=0; i<partition.size(); i++ ) result.addState((long) i);

        Long classIndex= 0L;
        Long initialState = (long) -1;


        for(Pair<Set<Long>, Set<Long>> equivalenceClass : partition){

            Set<Long> statesInClass = equivalenceClass.getSecond();
            if(statesInClass.contains(Long.valueOf(0))) initialState = classIndex;

            for(Long state : statesInClass){
                BinaryRelation<String, Long> stateEnvTransitions = env.getTransitions(state, MTS.TransitionType.REQUIRED);
                for(Pair<String, Long> transition : stateEnvTransitions){
                    String label = transition.getFirst();
                    Long dstState = transition.getSecond();
                    Long dstClass = referenceStateToClass.get(dstState);

                    if(!classIndex.equals(dstClass) || !localAlphabet.contains(label) || translatedControllableLabels.contains(label)){
                        result.addAction(label);
                        result.addTransition(classIndex, label, dstClass, MTS.TransitionType.REQUIRED);
                    }else{
                        if(true){
                        //if(!classHasOutgoingTransition(statesInClass, classIndex, label, env)){
                            String translatedLabel = "c_" + label;
                            translatorControllable.put(translatedLabel, label);
                            result.addAction(translatedLabel);
                            result.addTransition(classIndex, translatedLabel, dstClass, MTS.TransitionType.REQUIRED);
                        }
                    }
                }
            }
            classIndex++;
        }

        // if there is a class with no-determinism problem, i must delete self-loop transition
        

        if(initialState!=-1) result.setInitialState(Long.valueOf(initialState));

        return new Pair<>(result, null);
    }

    private boolean classHasOutgoingTransition(Set<Long> statesInClass, Long srcClass, String label, MTS<Long, String> env) {

        for(Long state : statesInClass){
            BinaryRelation<String, Long> stateEnvTransitions = env.getTransitions(state, MTS.TransitionType.REQUIRED);
            for(Pair<String, Long> transition : stateEnvTransitions){
                String labelTransition = transition.getFirst();
                Long dstState = transition.getSecond();
                Long dstClass = referenceStateToClass.get(dstState);
                if(labelTransition.equals(label) && !dstClass.equals(srcClass))
                    return true;
            }
        }
        return false;
    }

    private Set<Long> getUncontrollableLocalsDstOf(Long source, Set<String> controllableActions, Vector<String> localLabels) {

        Set<Long> succ = new HashSet<>();
        // for all src u → succ with u ∈ (Σu ∩ Υ)∗ do


        return succ;
    }
    private boolean classGetsAnotherThroughUncontrollable(Long end, Long succStateSuccessor, Vector<String> localLabels, MTS<Long, String> env, List<Pair<Set<Long>, Set<Long>>> partition, Set<String> controllableActions) {

        Long classOfSucc = referenceStateToClass.get(succStateSuccessor);
        Long classOfEnd = referenceStateToClass.get(end);

        Set<Long> statesOfClassSucc = partition.get(Math.toIntExact(classOfSucc)).getSecond();
        Set<Long> statesOfClassEnd = partition.get(Math.toIntExact(classOfEnd)).getSecond();

        for(Long stateOfClassSucc : statesOfClassSucc){
            Set<Long> sources = new HashSet<>();
            sources.retainAll(statesOfClassEnd);
            for(Long source : sources){
                for(Pair<String, Long> transitionsOfSource : env.getTransitions(source, MTS.TransitionType.REQUIRED)){
                    String label = transitionsOfSource.getFirst();
                    Long dstState = transitionsOfSource.getSecond();
                    if(localLabels.contains(label) && !controllableActions.contains(label) && statesOfClassSucc.contains(dstState)){
                        return true;
                    }
                }
            }
        }

        return false;

    }

}
