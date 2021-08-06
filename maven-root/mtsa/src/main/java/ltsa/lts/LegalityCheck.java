package ltsa.lts;

import java.util.ArrayList;
import java.util.List;

public class LegalityCheck {

    // Legality
    int legalitySourceIndex = 0; //hardcoded for now
    int legalityTargetIndex = 1;
    // si b_n tiene una transicion saliente que no esta en ControlablesDeA entonces a_n tambien la tiene
    int[] sourceControlledActions = new int[] {3, 2}; // make_A, used
    private List<Integer> targetTransitions;
    private List<Integer> sourceTransitions;
    
    public List<Integer> getTransitionsFrom(EventState actions) {
        EventState next = actions;
        List<Integer> transitions = new ArrayList();
        
        while (next != null) {
            transitions.add(next.event);
            next = next.list;
        }
        return transitions;
    }
    
    public void addTransitions(ModelExplorerContext context, int machine, EventState actions) {
        
        if (machine == this.legalitySourceIndex) {
            this.sourceTransitions = this.getTransitionsFrom(actions);
        }
        if (machine == this.legalityTargetIndex) {
            this.targetTransitions = this.getTransitionsFrom(actions);
        }
    }
    
    public void check() {
        if (this.sourceTransitions != null && this.targetTransitions != null) {
            
        }
    }
    
}
