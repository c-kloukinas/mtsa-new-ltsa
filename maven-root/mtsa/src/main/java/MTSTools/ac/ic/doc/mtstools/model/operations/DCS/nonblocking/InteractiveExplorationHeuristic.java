package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Statistics;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;
import jargs.gnu.CmdLineParser;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.ui.StandardOutput;
import ltsa.updatingControllers.synthesis.UpdatingControllersUtils;
import py4j.GatewayServer;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.Random;
import java.util.Scanner;
import java.util.Vector;

public class InteractiveExplorationHeuristic<State, Action> extends FrontierListExplorationHeuristic<State, Action> {

    private final Scanner scanner;

    InteractiveExplorationHeuristic(DirectedControllerSynthesisNonBlocking<State,Action> dcs) {
        super(dcs);
        this.scanner = new Scanner(System.in);
    }

    public void expansionDone(Compostate<State, Action> first, HAction<State, Action> second, Compostate<State, Action> child) {
        if(dcs.isFinished()){
            System.out.println("done");
        }
    }


    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        System.out.println("continue");
        System.out.println(explorationFrontier.size());
        for(Pair<Compostate<State, Action>, HAction<State, Action>> stateAction : explorationFrontier){
            printFeatures(stateAction);
        }
        return explorationFrontier.remove(Integer.parseInt(scanner.nextLine()));
        // return explorationFrontier.remove((new Random().nextInt(explorationFrontier.size())));
    }

    private void printFeatures(Pair<Compostate<State, Action>, HAction<State, Action>> stateAction){
        Compostate<State, Action> state = stateAction.getFirst();
        HAction<State, Action> action = stateAction.getSecond();

        System.out.println(action.isControllable() ? 1 : 0);
        Compostate<State, Action> child = dcs.compostates.get(dcs.getChildStates(state, action));
        System.out.println((child == null) ? 1 : 0);
        if(child != null){
            System.out.println(child.isStatus(Status.GOAL) ? 1 : -1);
            System.out.println(child.isStatus(Status.ERROR) ? 1 : -1);
            System.out.println(child.isStatus(Status.NONE) ? 1 : -1);
            System.out.println(child.marked ? 1 : -1);
            System.out.println(child.getTransitions().size());
            if(child.getTransitions().size() > 0){
                System.out.println(child.uncontrollableTransitions / child.getTransitions().size());
                System.out.println(child.unexploredTransitions / child.getTransitions().size());
            } else {
                System.out.println(0);
                System.out.println(0);
            }
        } else {
            System.out.println(0);
            System.out.println(0);
            System.out.println(0);
            System.out.println(0);
            System.out.println(0); // si no está explorado, asumimos 0 transiciones
            System.out.println(1); // asumimos todas no controlables
            System.out.println(1); // todas no exploradas
        }
        System.out.println(state.unexploredTransitions / state.getTransitions().size());
    }
}
