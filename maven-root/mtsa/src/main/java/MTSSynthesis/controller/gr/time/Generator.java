package MTSSynthesis.controller.gr.time;

import MTSSynthesis.controller.gr.time.model.Choice;
import MTSSynthesis.controller.gr.time.model.Chooser;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * @author ezecastellano
 * @param <EnvState> refers to the type of the states of the LTS that will be used to generate the choices.
 * @param <Alphabet> is the common alphabet of the two LTSs.
 * @param <ContState> refers to the type of the states of the LTS in which we will apply the choices.
 * */
public abstract class Generator<EnvState, Alphabet, ContState> {
    protected Map<EnvState , List<Choice<Alphabet>>> choices;
    protected Long maximum;
    protected LTS<ContState, Alphabet> lts;
    protected GroupedActions<Alphabet> actions;
    protected int limit;

    public  Generator(LTS<ContState, Alphabet> lts, Set<Alphabet> controllableActions){
        this.maximum = null;
        this.lts = lts;
        this.actions = new GroupedActions<Alphabet>(lts.getActions(),controllableActions);
        this.limit = 2048;
    }

    public Long getEstimation(){
        if(this.maximum == null){
            Long acum = 1L;
            for (EnvState k : choices.keySet()) {
                int size = choices.get(k).size();
                if(size > 0){
                    acum *= size;
                }
            }
            this.maximum = acum;
        }
        return this.maximum;
    }


    /* I think I need to add the traslator here to connect the EnvState and ContState, otherwise how they would relate?*/
    protected void addSuccessors(ContState state, Set<ContState> added, Queue<ContState> pending, Choice<Alphabet> choice) {
        for (Alphabet label : choice.getAvailableLabels()) {
            for(ContState successor : lts.getTransitions(state).getImage(label)){
                if(!added.contains(successor)){
                    pending.add(successor);
                    added.add(successor);
                }
            }
        }
    }
}
