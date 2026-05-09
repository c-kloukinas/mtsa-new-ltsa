package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.TranslateToRS;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.MTS;

import java.util.Map;
import java.util.Set;

class LTSMetadata {
    Long initialState;
    Set<Long> states;
    Set<String> actions;
    Set<String> controllable;
    Set<String> uncontrollable;
    Map<Long, BinaryRelation<String, Long>> transitions;

    public LTSMetadata(MTS<Long, String> lts) {
        this.initialState = lts.getInitialState();
        this.states = lts.getStates();
        this.transitions = lts.getTransitions(MTS.TransitionType.REQUIRED);
        // El procesamiento de labels se puede hacer aquí mismo para limpiar el bucle principal
    }
}