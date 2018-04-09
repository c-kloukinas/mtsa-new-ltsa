package MTSExploration.Strategy;



import MTSExploration.Knowledge.MTSKnowledge;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.EmptyLTSOuput;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public abstract class ExplorationStrategy {

    //TODO: ARREGLAR ESTO ES UN HORROR!!!!
    public abstract Set<String> chooseControllableActions(Set<String> availableActions, ArrayList<String> currentTrace);
}