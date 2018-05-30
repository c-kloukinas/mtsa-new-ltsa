package ltsa.ac.ic.doc.mtstools.util.fsp;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import ltsa.lts.CompactState;
import ltsa.lts.EventState;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class LTSToAutomataConverter
{
    private static LTSToAutomataConverter instance;
    private CompactState compactState;

    public static LTSToAutomataConverter getInstance() {
        if (instance == null) {
            instance = new LTSToAutomataConverter();
        }
        return instance;
    }

    public CompactState convert(LTS<Long, String> lts, String name)
    {
        if(lts == null)
            return null;

        this.compactState = new CompactState();

        Set<Long> ltsStates = lts.getStates();
        Set<String> actions = lts.getActions();

        //Setting name
        this.compactState.name = name;

        //Setting alphabet
        this.compactState.alphabet = new String[actions.size()];
        int actionsIdx = 0;
        Iterator<String> iterator = actions.iterator();
        while(iterator.hasNext())
        {
            this.compactState.alphabet[actionsIdx] = iterator.next();
            actionsIdx++;
        }

        //Setting states
        this.compactState.maxStates = ltsStates.size();
        this.compactState.states = new EventState[this.compactState.maxStates];

        //Setting transitions
        //State idx will be used to traverse the states array of compactState
        int stateIdx = 0;
        for (Long ltsState:ltsStates)
        {
            BinaryRelation<String, Long> transitionsFromState = lts.getTransitions(ltsState);
            //The first event state has to be the one with the lowest numbered event
            int event = 0;
            while(event < this.compactState.alphabet.length)
            {
                String action = this.compactState.alphabet[event];
                //Since I'm selecting every action in the alphabet, I have to check somehow if there is a transition for it. wi
                if (!transitionsFromState.getImage(action).isEmpty())
                {
                    //Deberia haber un solo estado to (sino seria no deterministica la maquina)
                    Set<Long> to = transitionsFromState.getImage(action);
                    Iterator<Long> toIterator = to.iterator();
                    //Creo el event state correspondiente
                    this.compactState.states[stateIdx] = new EventState(event, toIterator.next().intValue());
                    event++;
                    break;
                }
                event++;

            }
            //eventState will represent the last eventState added
            EventState eventState = this.compactState.states[stateIdx];
            while( event < this.compactState.alphabet.length)
            {
                String action = this.compactState.alphabet[event];
                if(!transitionsFromState.getImage(action).isEmpty())
                {
                    Set<Long> to = transitionsFromState.getImage(action);
                    Iterator<Long> toIterator = to.iterator();
                    //Agrego a la lista del event state existente
                    EventState newEventState = new EventState(event, toIterator.next().intValue());
                    eventState.setList(newEventState);
                    eventState = newEventState;
                }
                event++;
            }
            stateIdx++;
        }


        return this.compactState;
    }
}
