package MTSSynthesis.controller.gr.time.model.schedulers;

import MTSSynthesis.controller.gr.time.model.Activity;
import MTSSynthesis.controller.gr.time.model.ActivityDefinitions;
import MTSSynthesis.controller.gr.time.model.Choice;
import MTSSynthesis.controller.gr.time.model.ChoiceType;
import MTSSynthesis.controller.gr.time.model.schedulers.ChoicesBuilder;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import com.google.common.collect.Sets;

import java.util.*;

/**
 * Created by ezecastellano on 09/05/16.
 * These class generates Choices (i.e.: the schedule of one state) that can be:
 * - Any controllable action.
 * - One end event per activity running activity.
 * - A particular uncontrollable event.
 */
public class SchedulerChoicesBuilder<S,A> extends ChoicesBuilder<S,A> {
    private Set<A> controllableActions;
    private ActivityDefinitions<A> activityDefinitions;
    public SchedulerChoicesBuilder(LTS<S, A> lts, Set<A> controllableActions, ActivityDefinitions<A> activityDefinitions) {
        this.controllableActions = controllableActions;
        this.activityDefinitions = activityDefinitions;
        for(S state : lts.getStates()){
            identifyTransitionType(lts.getTransitions(state), state);
        }
    }

    @Override
    protected ChoiceType getChoiceType(A label) {
        if(controllableActions.contains(label)){
            return ChoiceType.CONTROLLABLE;
        }else if(activityDefinitions.isTerminatingAction(label)) {
            return ChoiceType.ENDS;
        }else{
            return ChoiceType.UNCONTROLLABLE;
        }
    }


    @Override
    public List<Choice<A>> generateChoices(S st) {
        List<Choice<A>> choices = new ArrayList<Choice<A>>();
        //We are choosing all the controllable set, since we assume
        //the controllers that we are going to schedule
        //have only one controllable action enabled.
        Set<A> controllableActions = getActions(st, ChoiceType.CONTROLLABLE);
        Set<A> uncontrollable = getActions(st, ChoiceType.UNCONTROLLABLE);
        Set<A> ends = getActions(st, ChoiceType.ENDS);
        if(uncontrollable.isEmpty() && ends.isEmpty()){
            choices.add(new Choice<A>(controllableActions));
        }else{
            if(!controllableActions.isEmpty() && ends.isEmpty()){
                //Uncontrollable actions cannot be disabled by the controller.
                //Hence, they are always an alternative for the controllers that decide not to take a controllable action.
                for (A u : uncontrollable) {
                    Set<A> alternative  = new HashSet<A>();
                    alternative.add(u);
                    for(List<A> controllablePerm : controllablePermutations(controllableActions)) {
                        choices.add(new Choice<A>(controllablePerm,alternative));
                    }
                    choices.add(new Choice<A>(alternative));
                }
            }else{
                for (A u : uncontrollable) {
                    Set<A> choice  = new HashSet<A>();
                    choice.add(u);
                    choices.add(new Choice<A>(choice));
                }
            }

            if(!ends.isEmpty()){
                Set<A> singleEnds = new HashSet<>();
                Set<Activity> multipleEndingActivities = new HashSet<>();
                for(A end: ends){
                    if(activityDefinitions.hasRelatedActions(end) && Sets.intersection(activityDefinitions.getRelatedActions(end), ends).size() > 1){
                        multipleEndingActivities.add(activityDefinitions.getAssociatedActivity(end));
                    }else{
                        singleEnds.add(end);
                    }
                }
                Set<Set<A>> needToDecideChoices = new HashSet<>();
                needToDecideChoices.add(singleEnds);
                for(Activity<A> activity : multipleEndingActivities){
                    Set<Set<A>> newNeedToDecideChoices = new HashSet<>();
                    for(A ending : activity.getTerminatingActions()){
                        for(Set<A> needToDecideChoice : needToDecideChoices){
                            Set<A> newNeedToDecideChoice = new HashSet<>(needToDecideChoice);
                            newNeedToDecideChoice.add(ending);
                            newNeedToDecideChoices.add(newNeedToDecideChoice);
                        }
                    }
                    needToDecideChoices = newNeedToDecideChoices;
                }
                for(Set<A> endingChoices: needToDecideChoices){
                    if(!controllableActions.isEmpty()){
                        for(List<A> controllablePerm : controllablePermutations(controllableActions)){
                            choices.add(new Choice<A>(controllablePerm,endingChoices));
                        }
                    }
                    choices.add(new Choice<A>(endingChoices));
                }

            }
        }
        return choices;
    }


    private Set<List<A>> controllablePermutations(Set<A> controllableActions){
        if(controllableActions.size() > 7){
            throw new RuntimeException("Too many permutations.");
        }
        Set<List<A>> permutations = new HashSet<>();
        generatePermutations(new ArrayList<A>(), controllableActions, permutations);

        return permutations;
    }

    private void generatePermutations(List<A> partialPermutation, Set<A> leftLabels,  Set<List<A>> permutations){
        if(leftLabels.isEmpty() || partialPermutation.size()==2){
            permutations.add(partialPermutation);
        }else{
            for(A label: leftLabels){
                List<A> otherPermutation = new ArrayList<>(partialPermutation);
                otherPermutation.add(label);
                Set<A> otherLeft = new HashSet<>(leftLabels);
                otherLeft.remove(label);
                generatePermutations(otherPermutation,otherLeft,permutations);
            }
        }

    }

}
