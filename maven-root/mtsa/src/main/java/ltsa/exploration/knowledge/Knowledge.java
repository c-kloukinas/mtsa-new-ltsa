package ltsa.exploration.knowledge;

import ltsa.lts.EventState;
import ltsa.lts.CompactState;

import java.util.*;

/**
 * Represents the knowledge of the world so far.
 * It keeps an array of MTSs that are progressively refined and their corresponding current states.
 * stateEquivalence???
 */
public class Knowledge
{
    private CompactState[] components;
    private int[] currentStates;
    private ArrayList<ArrayList<StateEquivalence>> stateEquivalence;
    private int[] initialStates;

    //region Constructor
    public Knowledge(CompactState[] components)
    {
        this.components = new CompactState[components.length];
        this.currentStates = new int[components.length];
        this.stateEquivalence = new ArrayList<>(components.length);
        this.initialStates = new int[components.length];


        for (int i = 0; i < components.length; i++)
        {
            this.components[i] = components[i];
            this.initialStates[i] = this.components[i].states.length;
            this.components[i].maxStates++;
            this.components[i].states = Arrays.copyOf(components[i].states, components[i].states.length + 1);
            this.components[i].states[this.components[i].states.length - 1] = EventState.copy(this.components[i].states[0]);
            this.currentStates[i] = this.components[i].states.length - 1;
            this.stateEquivalence.add(new ArrayList<StateEquivalence>(1));
            this.stateEquivalence.get(i).add(new StateEquivalence(0, this.components[i].states.length - 1));
        }

    }
    //endregion

    //Getters
    public CompactState[] getComponents()
    {
        return this.components;
    }
    public int[] getCurrentStates()
    {
        return this.currentStates;
    }
    //endregion

    //region Public methods
    public void updateKnowledgeFromCurrentStateActions(Integer componentNumber, HashSet<String> requiredActions)
    {
        // List of available possible actions
        HashSet<String> possibleActions = new HashSet<>(0);
        for (String action : requiredActions)
            possibleActions.add(action + "?");

        CompactState component = this.components[componentNumber];
        EventState currentState = component.states[this.currentStates[componentNumber]];
        int[] currentStateEvents = currentState.getEvents();
        for (int anEvent : currentStateEvents)
        {
            String anAction = component.alphabet[anEvent];

            if (!anAction.contains("?") && !requiredActions.contains(anAction))
                this.removeEventFromCurrentState(componentNumber, anEvent);
            else if (anAction.contains("?") && !possibleActions.contains(anAction))
                this.removeEventFromCurrentState(componentNumber, anEvent);
            //If the action in the knowledge is possible, we must transform it to required
            else if (anAction.contains("?") && possibleActions.contains(anAction))
            {
                //Find the corresponding required action (we know it exists)
                anAction.replace("?", "");
                //Find the corresponding event (we know it exists)
                int newEvent = -1;
                for(int i = 0; i < component.alphabet.length; i++)
                    if( anAction.equals(component.alphabet[i]))
                    {
                        newEvent = i;
                        break;
                    }
                this.updateEventFromCurrentState(componentNumber, anEvent, newEvent);

            }
        }
    }
    public void execute(Integer componentNumber, String nextAction, Integer nextViewState, EventState modelNewEventState)
    {
        if (nextAction.equals("WAIT"))
            return;

        Integer fromState = this.currentStates[componentNumber];

        CompactState component = this.components[componentNumber];
        String nextActionPossible = nextAction + "?";
        int nextActionEvent = component.getEvent(nextAction);
        int nextActionEventPossible = component.getEvent(nextActionPossible);
        //Changes state in knowledge. If it's a new state, it creates one as a copy of modelNewEventState
        this.changeState(componentNumber, modelNewEventState, nextViewState);
        //Updates the transitions of fromState
        //Replaces the next of fromState to the new knowledge state
        this.confirmAction(componentNumber, nextActionEvent, nextActionEvent, fromState, this.currentStates[componentNumber]);
        //Replaces the maybe action with the required action, and updates the next as the new knowledge state
        this.confirmAction(componentNumber, nextActionEventPossible, nextActionEvent, fromState, this.currentStates[componentNumber]);
    }
    public void reset()
    {
        this.currentStates[0] = this.getFirstStateNumber(0);
    }
    public CompactState[] cloneForSynthesisFromStart()
    {
        CompactState[] clone = new CompactState[components.length];
        for (int i = 0; i < clone.length; i++)
        {
            clone[i] = this.components[i].myclone();
            clone[i].states = Arrays.copyOf(clone[i].states, clone[i].maxStates);
        }

        for (int i = 0; i < this.components.length; i++)
            clone[i].swapStates(0, this.getFirstStateNumber(i));

        return clone;
    }
    public CompactState[] cloneForSynthesisFromCurrentState()
    {
        CompactState[] clone = new CompactState[components.length];
        for (int i = 0; i < clone.length; i++)
        {
            clone[i] = this.components[i].myclone();
            clone[i].states = Arrays.copyOf(clone[i].states, clone[i].maxStates);
        }

        for (int i = 0; i < this.components.length; i++)
            clone[i].swapStates(0, this.currentStates[i]);

        return clone;
    }
    public Integer getFirstStateNumber(Integer componentNumber)
    {
        for (int i = 0; i < components[componentNumber].states.length; i++)
            if (this.stateEquivalence.get(componentNumber).get(i).getViewStateNumber() == 0)
                return this.stateEquivalence.get(componentNumber).get(i).getKnowledgeStateNumber();

        throw new UnsupportedOperationException("Wrong state equivalence");
    }
    public void removeUnreachableStates()
    {
        for(int i = 0; i < this.components.length; i++)
        {
            int old_state = 0;
            int new_state = initialStates[i];
            CompactState component = this.components[i];
            while((old_state < initialStates[i]) && (new_state < component.states.length))
            {
                component.swapStates(old_state, new_state);
                old_state++;
                new_state++;
            }
            component.reachable();
        }

    }
    //endregion

    //region Private methods
    private void removeEventFromCurrentState(int componentNumber, int event)
    {
        this.components[componentNumber].states[this.currentStates[componentNumber]] = EventState.removeEvent(this.components[componentNumber].states[this.currentStates[componentNumber]], event);
    }

    private void updateEventFromCurrentState(int componentNumber, int oldEvent, int newEvent)
    {
        this.components[componentNumber].states[this.currentStates[componentNumber]].updateEvent(oldEvent, newEvent);
    }

    /**
     * Changes state in knowledge. If the new state already exists in knowledge it simply moves to it. Otherwise it creates a new state
     * as a copy of the corresponding model state and adds it to stateEquivalence.
     * @param componentNumber
     * @param modelNewEventState
     * @param nextViewState
     */
    private void changeState(Integer componentNumber, EventState modelNewEventState, Integer nextViewState) {
        Integer nextKnowledgeState = null;
        for (int i = 0; i < this.stateEquivalence.get(componentNumber).size(); i++)
            if(this.stateEquivalence.get(componentNumber).get(i).getViewStateNumber().equals(nextViewState))
                nextKnowledgeState = this.stateEquivalence.get(componentNumber).get(i).getKnowledgeStateNumber();

        if(nextKnowledgeState != null)
            this.currentStates[componentNumber] = nextKnowledgeState;
        else {
            //this is a new state for knowledge, so the corresponding model has to be in a new state
            this.currentStates[componentNumber] = this.components[componentNumber].states.length;
            this.stateEquivalence.get(componentNumber).add(new StateEquivalence(nextViewState, this.currentStates[componentNumber]));
            this.addState(componentNumber, this.currentStates[componentNumber], modelNewEventState);

        }
    }

    /**
     * Adds a new state equal to modelNewEventState in the specified component
     * @param componentNumber
     * @param nextState
     * @param modelNewEventState
     */
    private void addState(Integer componentNumber, int nextState, EventState modelNewEventState)
    {
        this.components[componentNumber].states = Arrays.copyOf(this.components[componentNumber].states, nextState + 1);
        this.components[componentNumber].maxStates = nextState + 1;
        this.components[componentNumber].states[nextState] = modelNewEventState;
    }
    private void confirmAction(Integer componentNumber, int oldEvent, int newEvent, int fromState, int toState)
    {
        this.components[componentNumber].states[fromState].updateEventAndNext(oldEvent, newEvent, toState);
    }
    //endregion
}
