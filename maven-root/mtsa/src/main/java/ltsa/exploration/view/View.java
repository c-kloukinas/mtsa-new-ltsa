package ltsa.exploration.view;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import com.google.common.primitives.Ints;
import ltsa.lts.CompactState;
import ltsa.lts.EventState;

import java.util.ArrayList;
import java.util.HashSet;


public class View
{
    private CompactState[] components;
    private int[] currentStates;
    private ViewNextConfiguration[] nextConfigurations;

    //region Constructor
    /**
     * Represents the real world. It can only answer information available from the current states (partial knowledge)
     * @param components LTS representing the different components in the real world
     */
    public View(CompactState[] components, ViewNextConfiguration[] nextConfigurations)
    {
        this.components = components;
        this.nextConfigurations = nextConfigurations;

        this.currentStates = new int[components.length];
        for (int i = 0; i < components.length; i++)
            this.currentStates[i] = 0;
    }
    //endregion

    //region Getters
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
    //ESTO DEVUELVE LAS ACCIONES POSIBLES DESDE LOS ESTADOS ACTUALES DE TODAS LAS MAQUINAS
    public HashSet<String> getCurrentStateActions()
    {
        HashSet<String> currentStateActions = this.getCurrentStateActions(0);
        for (int i = 1; i < this.components.length; i++)
            for (String anAction : this.getCurrentStateActions(i))
                currentStateActions.add(anAction);

        return currentStateActions;
    }

    /**
     *
     * @param component An integer representing the desired component in the internal array of components
     * @return Returns the actions that can be executed from the current component. That is, they are not blocked by the other LTS in view.
     */
    //RETORNE ESTO A SU IF ORIGINAL PORQUE ME HABIA CONFUNDIDO. AHORA CIERTOS EJEMPLOS TIRAN UNA EXCEPCION
    public HashSet<String> getCurrentStateAvailableActions(int component)
    {
        HashSet<String> currentStateActions = this.getCurrentStateActions(component);
        //LockedActions represents the actions that are shared but cannot be executed by another component in view
        HashSet<String> lockedActions = new HashSet<>();
        for (String anAction : currentStateActions)
            for (int i = 0; i < components.length; i++)
                if (i != component)
                    for (int j = 0; j < components[i].alphabet.length; j++)
                        if (anAction.equals(components[i].alphabet[j]))
                            if (!Ints.contains(components[i].states[this.currentStates[i]].getEvents(), j))
                                lockedActions.add(anAction);

        HashSet<String> currentStateAvailableActions = new HashSet<>();
        for (String anAction : currentStateActions)
            if (!lockedActions.contains(anAction))
                currentStateAvailableActions.add(anAction);

        return currentStateAvailableActions;
    }
    public Pair<Integer, HashSet<String>> executeControllable(String nextAction, int componentNumber)
    {
        if (!nextAction.equals("WAIT"))
            if (this.moveComponent(componentNumber, nextAction))
                return new Pair<>(currentStates[componentNumber], this.getCurrentStateActions(componentNumber));
        return null;
    }

    public Pair<String, Pair<Integer, HashSet<String>>> executeUncontrollable(int componentNumber)
    {
        String nextUncontrollableAction = this.nextConfigurations[componentNumber].nextAction(new ArrayList<>(this.getCurrentStateAvailableActions(componentNumber)));
        this.moveComponent(componentNumber, nextUncontrollableAction);
        return new Pair<>(nextUncontrollableAction, new Pair<>(currentStates[componentNumber], this.getCurrentStateActions(componentNumber)));
    }
    public void reset()
    {
        this.currentStates[0] = 0;
    }
    //endregion

    //region Private methods

    /**
     * Obtains all fo the exiting transitions from the current state of component
     * @param componentNumber integer representing the position of the component in the components array
     * @return All actions in the current state of component. They might not be available to execute
     */
    private HashSet<String> getCurrentStateActions(int componentNumber)
    {
        CompactState component = this.components[componentNumber];
        EventState currentState = component.states[this.currentStates[componentNumber]];
        HashSet<String> currentStateActions = new HashSet<>(0);
        if (currentState != null) {
            int[] currentStateEvents = currentState.getEvents();
            for (int currentStateEvent : currentStateEvents)
                currentStateActions.add(this.components[componentNumber].alphabet[currentStateEvent]);
        }
        return currentStateActions;
    }

    /**
     * Executes nextAction in component
     * @param component
     * @param nextAction
     * @return false if the action is not executable in the component
     * (if it's not available in the state or it doesn't belong to the alphabet) and true otherwise
     */
    private Boolean moveComponent(Integer component, String nextAction)
    {
        Boolean isInAlphabet = false;
        for (String anAction : this.components[component].alphabet)
            if (anAction.equals(nextAction))
                isInAlphabet = true;

        if (!isInAlphabet)
            return false;

        int nextEvent = this.components[component].getEvent(nextAction);

        Boolean isInState = false;
        for (Integer anEvent : this.components[component].states[this.currentStates[component]].getEvents())
            if (anEvent == nextEvent)
                isInState = true;

        if (!isInState)
            return false;

        int nextState = this.components[component].states[this.currentStates[component]].getNext(nextEvent);
        this.currentStates[component] = nextState;

        return true;
    }
    //endregion

}
