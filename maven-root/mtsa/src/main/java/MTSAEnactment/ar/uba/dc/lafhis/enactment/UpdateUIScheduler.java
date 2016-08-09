package MTSAEnactment.ar.uba.dc.lafhis.enactment;

/**
 * Created by lnahabedian on 04/08/16.
 */

import MTSAEnactment.ar.uba.dc.lafhis.enactment.gui.UpdateUISchedulerGui;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.UpdatePanel;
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
import java.awt.event.WindowEvent;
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
    private boolean buttonPressed;
    private UpdatePanel updateMenu;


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
        updateMenu = new UpdatePanel("Update Menu");
        this.setReactItSelf(true);

    }

    @Override
    public void takeNextAction() throws Exception {

        buttonPressed = false;

        Iterator<Pair<String, Long>> stateIterator = lts.getTransitions(currentState).iterator();

        if (!stateIterator.hasNext()) {
            String exceptionString = "";
            logger.error(String.format("[Scheduler::primitiveHandleTransitionEvent] there is no reachable state from currentState %s"
                    , currentState.toString(), exceptionString));
            throw new Exception(exceptionString);
        }


        optControllableActions = new ArrayList<String>();
        optEnvironmentActions = new ArrayList<String>();
        List<Pair<String, Long>> availables = new ArrayList<Pair<String, Long>>();

        while (stateIterator.hasNext()) {
            Pair<String, Long> currentPair = stateIterator.next();

            if (controllableActions.contains(currentPair.getFirst())) {
                optControllableActions.add(currentPair.getFirst());
            } else {
                optEnvironmentActions.add(currentPair.getFirst());
            }
            availables.add(currentPair);

        }
        if (availables.size() == 0) return;

        chooseActionInterface();

        waitForUser(uiControllerGui.getWaitingTime());

        if (buttonPressed) return; // action is already executed

        executeRandom(availables);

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
                        executedActions.add(srcName);
                        buttonPressed = true;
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
                        executedActions.add(srcName);
                        buttonPressed = true;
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
        logger.info("Update Scheduler (" + this.getName() + ") takeNextAction " + action);

        try {
            addTransition(new TransitionEvent<String>(this, action));

        } catch (Exception e) {
            logger.error("Error firing transition event " + action, e);
        }

    }

    private void waitForUser(Integer waitingTime) throws InterruptedException {

        synchronized (this) {
            this.wait(waitingTime * 1000);
        }

    }

    private void executeRandom(List<Pair<String, Long>> availables) throws Exception {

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
        updateMenu.dispatchEvent(new WindowEvent(updateMenu, WindowEvent.WINDOW_CLOSING));

        this.uiControllerGui.dispose();
        this.uiControllerGui.setVisible(false);
        this.uiControllerGui = null;
    }

}

