package MTSAEnactment.ar.uba.dc.lafhis.enactment;

/**
 * Created by lnahabedian on 04/08/16.
 */

import MTSAEnactment.ar.uba.dc.lafhis.enactment.gui.UpdateUISchedulerGui;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import ltsa.updatingControllers.synthesis.UpdatingControllerHandler;
import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * @author lnahabedian
 */
public class UpdateUIScheduler extends BaseController<Long, String> {

    private UpdateUISchedulerGui uiControllerGui = null;
    private Logger logger = LogManager.getLogger(TakeFirstController.class.getName());
    private List<String> optControllableActions;
    private List<String> optEnvironmentActions;
    private ArrayList<String> executedActions = new ArrayList<>();


    public UpdateUIScheduler(String name, LTS<Long, String> lts,
                             Set<String> controllableActions) {
        super(name, lts, controllableActions);

    }

    public UpdateUIScheduler(String name) {
        super(name);

    }

    @Override
    public void setUp() {
        super.setUp();
        //this.addTransitionEventListener(this);
        this.setReactItSelf(true);
    }

    @Override
    public void takeNextAction() throws Exception {


        Iterator<Pair<String, Long>> stateIterator = lts.getTransitions(currentState).iterator();

        if (!stateIterator.hasNext()) {
            String exceptionString = "";
            logger.error(String.format("[Scheduler::primitiveHandleTransitionEvent] there is no reachable state from currentState %s"
                    , currentState.toString(), exceptionString));
            throw new Exception(exceptionString);
        }


        optControllableActions = new ArrayList<String>();
        optEnvironmentActions = new ArrayList<String>();

        while (stateIterator.hasNext()) {
            Pair<String, Long> currentPair = stateIterator.next();

            if (controllableActions.contains(currentPair.getFirst())) {
                optControllableActions.add(currentPair.getFirst());
            } else {
                optEnvironmentActions.add(currentPair.getFirst());
            }
        }


        chooseActionInterface();

        executeRandomAfterTime(uiControllerGui.getWaitingTime());

        if (UpdatingControllerHandler.hotSwapDone) {
            doHotSwap();
        }
    }

    private void chooseActionInterface() {
        if (this.uiControllerGui == null) {
            this.uiControllerGui = new UpdateUISchedulerGui();
            this.uiControllerGui.setTitle(this.getName());
        }

        this.uiControllerGui.removeActions();

        for (final String action : this.optControllableActions)
            this.uiControllerGui.addControllableAction(action.toString(), action.toString(), new ActionListener() {

                @Override
                public void actionPerformed(ActionEvent e) {
                    if (e.getSource() instanceof JButton) {
                        JButton sourceButton = (JButton) e.getSource();
                        String srcName = sourceButton.getName();
                        uiControllerGui.removeActions();

                        fireAction(srcName);
                    }

                }
            });
        for (String action : this.optEnvironmentActions)
            this.uiControllerGui.addUnControllableAction(action.toString(), action.toString(), new ActionListener() {

                @Override
                public void actionPerformed(ActionEvent e) {
                    if (e.getSource() instanceof JButton) {
                        JButton sourceButton = (JButton) e.getSource();
                        String srcName = sourceButton.getName();
                        uiControllerGui.removeActions();

                        fireAction(srcName);
                    }

                }
            });
        this.uiControllerGui.setVisible(true);

    }

    private void fireAction(String name) {
        if (this.optControllableActions == null || this.optEnvironmentActions == null) return;

        if (optControllableActions.contains(name)) {
            processActionList(name, "----------" + name + "-------->>>>");
        } else if (optEnvironmentActions.contains(name)) {
            processActionList(name, "<<<<------" + name + "------------");
        }

    }

    private void processActionList(String action, String message) {

        if (uiControllerGui == null) return;
        this.uiControllerGui.appendMessage(message);
        logger.info("Update Scheduler (" + this.getName() + ") takeNextAction " + action );

        try {
            addTransition(new TransitionEvent<String>(this, action));

        } catch (Exception e) {
            logger.error("Error firing transition event " + action, e);
        }

    }


    private void executeRandomAfterTime(Integer waitingTime) throws Exception {

        synchronized (this) {
            this.wait(waitingTime * 1000);
        }

        BinaryRelation<String, Long> toStates = lts.getTransitions(currentState);

        if (toStates == null || toStates.size() == 0) {
            logger.error("Deadlock state reached");
        }

        List<Pair<String, Long>> availables = new ArrayList<Pair<String, Long>>();
        for (Pair<String, Long> pair : toStates) {

            availables.add(pair);

        }
        if (availables.size() == 0) return;


        int randomPos = (int) (Math.random() * availables.size());
        String nextAction = availables.get(randomPos).getFirst();

        fireAction(nextAction);

        executedActions.add(nextAction);

    }

    private void doHotSwap() {

        LTSAdapter<Long, String> toLTS = new LTSAdapter<Long, String>(UpdatingControllerHandler.updateController, MTS.TransitionType.REQUIRED);
        setLts(toLTS, UpdatingControllerHandler.getActualStateFromTheUpdateController(executedActions));
        UpdatingControllerHandler.hotSwapDone = false;

    }


    @Override
    public void tearDown() {
        this.uiControllerGui.dispose();
        this.uiControllerGui.setVisible(false);
        this.uiControllerGui = null;
    }

}

