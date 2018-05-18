package ltsa.ac.ic.doc.mtstools.util.fsp;

import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import ltsa.lts.CompactState;
import ltsa.lts.EventState;

public class AutomataToLTSConverter {


    private static AutomataToLTSConverter instance;


    public static AutomataToLTSConverter getInstance() {
        if (instance == null) {
            instance = new AutomataToLTSConverter();
        }
        return instance;
    }

    public LTSImpl<Long, String> convert(CompactState automata)
    {
        //TODO: asumo que empieza en el estado 0
        LTSImpl<Long, String> lts = new LTSImpl<>(0L);

        //Create states
        for(int i = 1; i < automata.states.length; i++)
            lts.addState((long) i);

        //Add actions to the alphabet
        for (String action: automata.getAlphabet())
        {
            if(!action.contains("?"))
                lts.addAction(action);
        }

        //FIXME: al agregar una transicion al estado -1 tira error.
        //Add transitions
        for(int i = 0; i < automata.states.length; i++)
        {
            EventState fromState = automata.states[i];
            if(fromState!=null) //If a state doesn't have any transitions, it's null in the array
            {
                String action = automata.alphabet[fromState.getEvent()];
                lts.addTransition((long)i, action, (long) fromState.getNext());
                EventState list = fromState.getList();
                while(list != null)
                {
                    action = automata.alphabet[list.getEvent()];
                    lts.addTransition((long)i, action, (long) list.getNext());
                    list = list.getList();
                }
            }

        }

        return lts;
    }

}
