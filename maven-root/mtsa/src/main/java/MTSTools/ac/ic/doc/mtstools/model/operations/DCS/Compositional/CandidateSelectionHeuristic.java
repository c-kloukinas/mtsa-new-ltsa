package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import ltsa.lts.CompactState;
import org.javatuples.Triplet;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.Assert.assertTrue;
import org.jgrapht.Graph;
import org.jgrapht.alg.StoerWagnerMinimumCut;
import org.jgrapht.alg.connectivity.ConnectivityInspector;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.SimpleWeightedGraph;
import org.jgrapht.graph.WeightedPseudograph;

public enum CandidateSelectionHeuristic {

    /**
     * minT. Candidates are all automata pairs containing the automaton with the
     * fewest transitions.
     **/
    MinT {
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            Set<Set<CompactState>> candidates = new HashSet<Set<CompactState>>();
            for (CompactState fstCandidate : HeuristicsFunctions.getAutomatasWithLessStates(machines)) {
                for (CompactState sndCandidate : machines) {
                    if (!fstCandidate.equals(sndCandidate)) {
                        Set<CompactState> actualPair = new HashSet<>();
                        actualPair.add(fstCandidate);
                        actualPair.add(sndCandidate);
                        candidates.add(actualPair);
                    }
                }
            }
            return candidates;
        }
    },

    /**
     * maxS. Candidates are all automata pairs containing the automaton with the most states.
     **/
    MaxS {
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            Set<Set<CompactState>> candidates = new HashSet<Set<CompactState>>();
            for (CompactState fstCandidate : HeuristicsFunctions.getAutomatasWithMostStates(machines)) {
                for (CompactState sndCandidate : machines) {
                    if (!fstCandidate.equals(sndCandidate)) {
                        Set<CompactState> actualPair = new HashSet<>();
                        actualPair.add(fstCandidate);
                        actualPair.add(sndCandidate);
                        candidates.add(actualPair);
                    }
                }
            }
            return candidates;
        }
    },

    /**
     * mustL. For each event there is a candidate, which is the set of automata using that particular event.
     **/
    MustL {
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            HashMap<String, Set<CompactState>> automatasWithLabel = new HashMap<>();
            for (CompactState machine : machines) {
                for (String label : machine.getAlphabetV()) {
                    if (!label.equals("tau") && !label.equals("tau?"))
                        automatasWithLabel.computeIfAbsent(label, k -> new HashSet<>()).add(machine);
                }
            }
            automatasWithLabel.entrySet().removeIf(value -> value.getValue().size() < 2);
            return new HashSet<Set<CompactState>>(automatasWithLabel.values());
        }
    },

    /**
     * Uses MinT, MaxS, MustL in that order, uses the first one capable of distinguishing a top candidate
     **/
    @DontCombine
    FlordalMalik {
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            Set<CompactState> set = HeuristicsFunctions.getAutomatasWithLessStates(machines);
            if (set.size() < 2) {
                return MinT.select(machines);
            }
            set = HeuristicsFunctions.getAutomatasWithMostStates(machines);
            if (set.size() < 2) {
                return MaxS.select(machines);
            }
            return MustL.select(machines);

        }
    },

    @DontCombine
    CommonAlphabetCluster {
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            Graph<CompactState, DefaultWeightedEdge> g = buildCommonAlphabetClusterGraph(machines);
            return new HashSet<>((new ConnectivityInspector<>(g)).connectedSets());
        }
        Graph<CompactState, DefaultWeightedEdge> buildCommonAlphabetClusterGraph(Vector<CompactState> machines) {
            Graph<CompactState, DefaultWeightedEdge> graph = new WeightedPseudograph<>(DefaultWeightedEdge.class);

            // Compare each machine with every other machine
            for (CompactState machine : machines) {
                graph.addVertex(machine);
            }
            for (int i = 0; i < machines.size(); i++) {
                for (int j = 0; j < machines.size(); j++) {
                    Set<String> commonAlphabets = new HashSet<>(machines.get(i).getAlphabetV());
                    commonAlphabets.retainAll(machines.get(j).getAlphabetV());
                    commonAlphabets.remove("tau");
                    commonAlphabets.removeIf(s -> s.endsWith("?"));
                    for (int k = 0; k < machines.size(); k++) {
                        if (k != j && k != i) {
                            machines.get(k).getAlphabetV().forEach(commonAlphabets::remove);
                        }
                    }
                    if (!commonAlphabets.isEmpty()) {
                        DefaultWeightedEdge t = graph.addEdge(machines.get(i), machines.get(j));
                        graph.setEdgeWeight(t, commonAlphabets.size());
                    }
                }
            }
            return graph;
        }
    },

    @DontCombine
    MinCutMatchedAlphabet {
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            Graph<CompactState,DefaultWeightedEdge> graph = new WeightedPseudograph<>(DefaultWeightedEdge.class);
            // Compare each machine with every other machine
            for (CompactState machine : machines) {
                graph.addVertex(machine);
            }
            for (int i = 0; i < machines.size(); i++) {
                for (CompactState machine : machines) {
                    Set<String> commonAlphabets = new HashSet<>(machines.get(i).getAlphabetV());
                    commonAlphabets.retainAll(machine.getAlphabetV());
                    commonAlphabets.remove("tau");
                    commonAlphabets.removeIf(s -> s.endsWith("?"));
                    if (!commonAlphabets.isEmpty() && machines.get(i) != machine) {
                        DefaultWeightedEdge t = graph.addEdge(machines.get(i), machine);
                        graph.setEdgeWeight(t, commonAlphabets.size());
                    }
                }
            }
            Set<CompactState> cut = new StoerWagnerMinimumCut<>(graph).minCut();
            Set<Set<CompactState>> res = new HashSet<>();
            res.add(cut);
            Set<CompactState> otherSide = new HashSet<>(machines);
            otherSide.removeAll(cut);
            res.add(otherSide);
            return res;
        }
    },

    /**
     * Take two by two
     **/
    @DontCombine
    Simple {
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            Set<Set<CompactState>> result = new HashSet<>();
            if (machines.size() >= 2) {
                Set<CompactState> subset = new HashSet<>();
                subset.add(machines.get(0));
                subset.add(machines.get(1));
                result.add(subset);
            } else {
                return null;
            }

            return result;

        }
    },

    /**
     * random. It does what you think it does, returns 10 randomly selected subsets. It might break completeness of the algorithm
     **/
    @DontCombine
    RandomSelection {
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            int n = 10;
            Random r = new Random();
            Set<Set<CompactState>> result = new HashSet<>();
            for (int i = 0; i < n; i++) {
                int m = 2 + r.nextInt(machines.size() - 1);
                Collections.shuffle(machines);
                HashSet<CompactState> selection = new HashSet<>(machines.subList(0, m));
                result.add(selection);
                assertTrue("Random selection must return candidates with size >1", selection.size() > 1);
            }
            return result;
        }
    },

    @DontCombine
    Mono {
        public Set<Set<CompactState>> select(Vector<CompactState> machines) {
            Set<Set<CompactState>> result = new HashSet<>();
            HashSet<CompactState> selection = new HashSet<>(machines.subList(0, machines.size()));
            result.add(selection);
            return result;
        }
    };

    public abstract Set<Set<CompactState>> select(Vector<CompactState> machines);


}
