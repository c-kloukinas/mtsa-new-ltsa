package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.RankingBased.parseLine;

public class TableBased<State, Action> extends PairwiseAbstraction<State, Action> {
    HashMap<String, Float> featuresToRanking;
    public HashSet<String> missingFeatures;
    public HashSet<String> existingFeatures;

    String oneOfMissingThatShouldNot = "0.0,1.0,1.0,0.0,1.0,1.0,0.0,0.0,2.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,2.0,0.0,0.0,1.0,0.0,0.0,2.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,1.0,0.0,2.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,1.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,0.0,1.0";

    public TableBased(DirectedControllerSynthesisGR1<State, Action> dcs) {
        super(dcs);

        String allPairsPath = "src/main/resources/models/DP_monitored_features_to_ranking.csv"; // features to ranking of 3-3
        featuresToRanking = loadCSV(allPairsPath);
        missingFeatures = new HashSet<>();
        existingFeatures = new HashSet<>();
    }

    @Override
    public Boolean isSmaller(Transition<State, Action> t1, Transition<State, Action> t2) {
        // if it's uncontrollable, we want to see it first, so it's smaller
        if(!t1.getAction().isControllable()){
            return true;
        } else if(!t2.getAction().isControllable()){
            return false;
        }

        // if a child is known (i.e., it already appeared in the exploration) we want to see it first
        if(t1.getChild().isEvaluated()){
            return true;
        } else if(t2.getChild().isEvaluated()){
            return false;
        }

        Float ranking1 = getRanking(t1);
        Float ranking2 = getRanking(t2);

        return ranking1 < ranking2;
    }

    private Float getRanking(Transition<State, Action> t) {
        ArrayList<Float> features = featureCalculator.extractTransitionFeatures(t);
        String key = features.toString();
        // remove brackets and spaces
        key = key.substring(1, key.length() - 1).replace(" ", "");
        Float ranking = Float.MAX_VALUE;
        if(featuresToRanking.containsKey(key)){
            ranking = featuresToRanking.get(key);
            existingFeatures.add(key);
        } else {
            missingFeatures.add(key);
        }
        return ranking;
    }

    private HashMap<String, Float> loadCSV(String filePath) {
        HashMap<String, Float> featuresToRanking = new HashMap<>();
        List<String> lines = null;
        try {
            lines = Files.readAllLines(Paths.get(filePath));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        //remove header
        System.out.println(lines.get(0));
        lines.remove(0);

        for (String line : lines) {
            List<String> components = parseLine(line);

            String features = components.get(0);
            Float ranking = Float.parseFloat(components.get(1));
            featuresToRanking.put(features, ranking);
        }

        // save the keys to a file
        String filename = "testing_keys.txt";
        try {
            Files.write(Paths.get(filename), featuresToRanking.keySet());
        } catch (IOException e) {
            e.printStackTrace();
        }
        return featuresToRanking;
    }
}
