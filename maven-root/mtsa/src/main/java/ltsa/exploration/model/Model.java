package ltsa.exploration.model;

import ltsa.lts.CompactState;
import ltsa.lts.EventState;

public class Model
{
    private CompactState[] components;
    private Integer[] currentStates;

    //region Constructor
    public Model(CompactState[] components)
    {
        this.components = components;
        this.currentStates = new Integer[components.length];
        for (int i = 0; i < components.length; i++)
            this.currentStates[i] = 0;
    }
    //endregion

    //region Public methods
    public EventState execute(int componentNumber, String nextViewAction)
    {
        CompactState component = this.components[componentNumber];
        EventState currentState = component.states[this.currentStates[componentNumber]];
        String nextAction = nextViewAction;

        if (nextViewAction.equals("WAIT"))
            return EventState.copy(currentState);

        //Searches for corresponding event to nextAction
        int event = -1;
        for (int i = 0; i < component.alphabet.length; i++)
        {
            if (nextAction.equals(component.alphabet[i]))
            {
                event = i;
                break;
            }
        }

        //Event belongs to the alphabet
        if (event > -1)
        {
            int[] events = currentState.getEvents();
            for (int anEvent : events)
            {
                if (event == anEvent)
                {
                    //I can execute nextAction from the current state
                    this.currentStates[componentNumber] = currentState.getNext(event);
                    return EventState.copy(component.states[this.currentStates[componentNumber]]);
                }
            }
        }

        //If the required action is not there, it searches for the possible action
        nextAction = nextAction + "?";
        for (int i = 0; i < component.alphabet.length; i++)
        {
            if (nextAction.equals(component.alphabet[i]))
            {
                event = i;
                break;
            }
        }

        if (event > -1)
        {
            int[] events = currentState.getEvents();
            for (int anEvent : events)
            {
                if (event == anEvent)
                {
                    this.currentStates[componentNumber] = currentState.getNext(event);
                    return EventState.copy(this.components[componentNumber].states[this.currentStates[componentNumber]]);
                }
            }
        }

        throw new UnsupportedOperationException("Invalid action");
    }

    //old version
    /*
    public EventState execute(int componentNumber, String nextViewAction)
    {
        if (nextViewAction.equals("WAIT"))
            return EventState.copy(this.components[componentNumber].states[this.currentStates[componentNumber]]);

        String nextAction = nextViewAction;

        //Busca el evento correspondiente a nextViewAction
        int event = -1;
        for (int i = 0; i < this.components[componentNumber].alphabet.length; i++)
            if (nextAction.equals(this.components[componentNumber].alphabet[i]))
                event = i;

        if (event > -1)
        {
            int[] events = this.components[componentNumber].states[this.currentStates[componentNumber]].getEvents();
            for (int anEvent : events)
            {
                if (event == anEvent)
                {
                    //Si puedo ejecutar la accion desde el estado actual
                    this.currentStates[componentNumber] = this.components[componentNumber].states[this.currentStates[componentNumber]].getNext(event);
                    return EventState.copy(this.components[componentNumber].states[this.currentStates[componentNumber]]);
                }
            }
        }

        nextAction = nextAction + "?";
        for (int i = 0; i < this.components[componentNumber].alphabet.length; i++)
            if (nextAction.equals(this.components[componentNumber].alphabet[i]))
                event = i;

        if (event > -1)
        {
            int[] events = this.components[componentNumber].states[this.currentStates[componentNumber]].getEvents();
            for (int anEvent : events)
            {
                if (event == anEvent)
                {
                    this.currentStates[componentNumber] = this.components[componentNumber].states[this.currentStates[componentNumber]].getNext(event);
                    return EventState.copy(this.components[componentNumber].states[this.currentStates[componentNumber]]);
                }
            }
        }

        throw new UnsupportedOperationException("Invalid action");
    }
    */
    public void reset()
    {
        this.currentStates[0] = 0;
    }
    //endregion
}
