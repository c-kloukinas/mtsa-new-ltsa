package MTSAEnactment.ar.uba.dc.lafhis.enactment;

/**
 * Created by lnahabedian on 04/08/16.
 */
/**
 *
 */

import MTSAEnactment.ar.uba.dc.lafhis.enactment.gui.UIControllerGui;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.gui.UpdateUISchedulerGui;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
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
 *
 */
public class UpdateUIScheduler extends BaseController<Long, String> {

    private UpdateUISchedulerGui uiControllerGui = null;
    private Logger logger = LogManager.getLogger(TakeFirstController.class.getName());
    private List<String> optControllableActions;
    private List<String> optEnvironmentActions;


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


        Iterator<Pair<String,Long>> stateIterator = lts.getTransitions(currentState).iterator();

        if(!stateIterator.hasNext()){
            String exceptionString = "";
            logger.error(String.format("[Scheduler::primitiveHandleTransitionEvent] there is no reachable state from currentState %s"
                    , currentState.toString(), exceptionString));
            throw new Exception(exceptionString);
        }


        optControllableActions = new ArrayList<String>();
        optEnvironmentActions = new ArrayList<String>();

        while(stateIterator.hasNext()){
            Pair<String, Long> currentPair	= stateIterator.next();

            if(controllableActions.contains(currentPair.getFirst())){
                optControllableActions.add(currentPair.getFirst());
            } else
            {
                optEnvironmentActions.add(currentPair.getFirst());
            }
        }

        //Update interface
        updateInterface();

    }

    private void updateInterface()
    {
        if (this.uiControllerGui == null)
        {
            this.uiControllerGui = new UpdateUISchedulerGui();
            this.uiControllerGui.setTitle(this.getName());
        }

        this.uiControllerGui.removeActions();

        for (String action : this.optControllableActions)
            this.uiControllerGui.addControllableAction(action.toString(), action.toString(), new ActionListener() {

                @Override
                public void actionPerformed(ActionEvent e) {
                    if (e.getSource() instanceof JButton)
                    {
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
                    if (e.getSource() instanceof JButton)
                    {
                        JButton sourceButton = (JButton) e.getSource();
                        String srcName = sourceButton.getName();
                        uiControllerGui.removeActions();

                        fireAction(srcName);
                    }

                }
            });
        this.uiControllerGui.setVisible(true);
    }

    private void fireAction(String name)
    {
        if (this.optControllableActions == null || this.optEnvironmentActions == null) return;

        processActionList(this.optControllableActions, name, "controllable");
        processActionList(this.optEnvironmentActions, name, "environment");

    }
    private void processActionList(List<String> actions, String actionName, String actionType)
    {
        for (String action : actions)
        {
            if (action.toString().equals(actionName))
            {
                String message = "";
                if (actionType.equals("controllable")){
                    message = "----------" + actionName+ "-------->>>>";
                } else {
                    message = "<<<<------" + actionName+ "------------";
                }
                this.uiControllerGui.appendMessage(message);
                logger.info(message);

                try {
                    //fireTransitionEvent(action);
                    addTransition(new TransitionEvent<String>(this, action));

                } catch (Exception e) {
                    logger.error("Error firing transition event " + action.toString(), e);
                }

            }
        }
    }


    @Override
    public void tearDown() {
        this.uiControllerGui.dispose();
        this.uiControllerGui.setVisible(false);
        this.uiControllerGui = null;
    }

}

