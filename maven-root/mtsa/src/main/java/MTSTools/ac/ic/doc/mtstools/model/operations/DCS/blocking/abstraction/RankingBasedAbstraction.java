package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Compostate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RankingBasedAbstraction<State, Action> implements Abstraction<State, Action> {
    private HashMap<String, RankingInfoValue> rankingMap;

    public RankingBasedAbstraction() {
        // load the ranking csv
        rankingMap = loadCSVToMap("src/main/java/MTSTools/ac/ic/doc/mtstools/model/operations/DCS/blocking/abstraction/BW-3-2-BW-3-2-features.csv");
    }

    @Override
    public void eval(Compostate<State, Action> compostate) {
        if (!compostate.isEvaluated()) {
            String state = compostate.getStates().toString();

        }
    }

    private HashMap<String, RankingInfoValue> loadCSVToMap(String filePath){
        HashMap<String, RankingInfoValue> map = new HashMap<>();
        List<String> lines = null;
        try {
            lines = Files.readAllLines(Paths.get(filePath));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        //remove header
        lines.remove(0);

        for (String line : lines) {
            List<String> parts = splitLine(line);

            // line:
            // [state, action, child, rank, abstract_state, abstract_action, abstract_child, state_comp_states,
            // child_comp_states, is_controllable_action, action_has_index, child_is_deadlock,
            // is_uncontrollable_state, is_uncontrollable_child]

            assert parts.size() == 14;

            Integer state = Integer.parseInt(parts.get(0).trim());
            String action = parts.get(1).trim();

            Integer child;
            if (parts.get(2).trim().equals("null")) {
                child = -2;
            } else {
                child = Integer.parseInt(parts.get(2).trim());
            }

            List<Integer> rankings = new ArrayList<>();
            Pattern pattern = Pattern.compile("value:(\\d+)");
            Matcher matcher = pattern.matcher(parts.get(3).trim());

            while (matcher.find()) {
                rankings.add(Integer.parseInt(matcher.group(1)));
            }

            String state_components_states = parts.get(7).substring(1, parts.get(7).length() - 1);

            String child_components_states;
            if (parts.get(8).equals("null")) {
                child_components_states = "null";
            } else {
                child_components_states = parts.get(8).substring(1, parts.get(8).length() - 1);
            }

            RankingInfoValue value = new RankingInfoValue(state, action, child, rankings, state_components_states, child_components_states);
            map.put(state_components_states, value);
        }
        return map;
    }

    private class RankingInfoValue {
        Integer state;
        String action;
        Integer child;
        List<Integer> rankings; // map of ranks for each guarantee
        String state_components_states;
        String child_components_states;

        public RankingInfoValue(Integer state, String action, Integer child, List<Integer> rankings,
                                String state_components_states, String child_components_states) {
            this.state = state;
            this.action = action;
            this.child = child;
            this.rankings = rankings;
            this.state_components_states = state_components_states;
            this.child_components_states = child_components_states;
        }
    }

    private static List<String> splitLine(String input) {
        List<String> parts = new ArrayList<>();
        StringBuilder currentPart = new StringBuilder();
        boolean insideQuotes = false;

        for (char c : input.toCharArray()) {
            if (c == '"') {
                insideQuotes = !insideQuotes;
                currentPart.append(c);
            } else if (c == ',' && !insideQuotes) {
                parts.add(currentPart.toString().trim());
                currentPart.setLength(0);
            } else {
                currentPart.append(c);
            }
        }
        parts.add(currentPart.toString().trim());

        return parts;
    }

}
