/**
 *
 */
package MTSAEnactment.ar.uba.dc.lafhis.enactment;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import ltsa.updatingControllers.synthesis.UpdatingControllerHandler;
import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

/**
 * @author lnahabedian
 * This is a scheduler that triggers every action on the model
 * (i.e. controllable and uncontrollable actions)
 */
public class UpdatingControllerScheduler extends BaseController<Long, String> {

    private ArrayList<String> executedActions = new ArrayList<>();
    private Logger logger = LogManager.getLogger(RandomController.class.getName());

    public UpdatingControllerScheduler(String name)
    {
        super(name);

    }
    public UpdatingControllerScheduler(LTS<Long, String> lts, Set<String> controllableActions)
    {
        super("Random Scheduler", lts, controllableActions);

    }
    public UpdatingControllerScheduler(String name, LTS<Long, String> lts, Set<String> controllableActions)
    {
        super(name, lts, controllableActions);

    }

    @Override
    public void takeNextAction() throws Exception{

        synchronized (this) {
            this.wait(2000);
        }

        BinaryRelation<String, Long> states = lts.getTransitions(currentState);

        if (states == null || states.size() == 0)
        {
            String exceptionString = "";
            throw new Exception(exceptionString);
        }

        String availablesText = "";

        List<Pair<String, Long>> availables = new ArrayList<Pair<String, Long>>();
        for (Pair<String, Long> pair : states)
        {

            availables.add(pair);
            availablesText += "," + pair.getFirst().toString();

        }
        if (availables.size() == 0 ) return;


        int randomPos = (int) (Math.random() * availables.size());
        String nextAction = availables.get(randomPos).getFirst();


        logger.info("Random Controller (" + this.getName() + ") takeNextAction " + nextAction  + " out of [" + availablesText + "]");

        this.addTransition(new TransitionEvent<String>(this, nextAction));

        executedActions.add(nextAction);

        if (UpdatingControllerHandler.hotSwapDone){

            LTSAdapter<Long,String> toLTS = new LTSAdapter<Long,String>(UpdatingControllerHandler.updateController, MTS.TransitionType.REQUIRED);

            setLts(toLTS,UpdatingControllerHandler.getActualStateFromTheUpdateController(executedActions));

            UpdatingControllerHandler.hotSwapDone = false;

        }

    }
}
