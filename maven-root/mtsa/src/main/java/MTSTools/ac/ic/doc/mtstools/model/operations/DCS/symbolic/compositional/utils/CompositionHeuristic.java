package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;

import ltsa.lts.CompactState;
import java.util.*;
import java.util.stream.Collectors;

public class CompositionHeuristic {

    /**
     * Selecciona los mejores X candidatos basados en la intersección de sus alfabetos.
     * Prioriza aquellos que comparten más acciones entre sí.
     */
    public List<CompactState> selectBestCandidates(List<CompactState> pending, int amount) {
        if (pending.size() <= amount) return new ArrayList<>(pending);

        // Caso simple: si queremos 2, buscamos el par con mayor overlap
        if (amount == 2) {
            return findBestPair(pending);
        }

        // Para X cantidad, usamos una estrategia Greedy:
        // 1. Empezamos con el que tiene el alfabeto más pequeño (suele ser más restrictivo)
        // 2. Vamos agregando el que tenga más overlap con el "grupo" ya formado.
        List<CompactState> selected = new ArrayList<>();
        List<CompactState> remaining = new ArrayList<>(pending);

        // Empezamos por uno (el de menor alfabeto para evitar explosión inicial)
        CompactState first = remaining.stream()
                .min(Comparator.comparingInt(m -> m.getAlphabet().length))
                .get();

        selected.add(first);
        remaining.remove(first);

        while (selected.size() < amount && !remaining.isEmpty()) {
            Set<String> currentAlphabet = getCombinedAlphabet(selected);
            CompactState bestNext = null;
            long maxOverlap = -1;

            for (CompactState candidate : remaining) {
                long overlap = calculateOverlap(currentAlphabet, candidate);
                if (overlap > maxOverlap) {
                    maxOverlap = overlap;
                    bestNext = candidate;
                }
            }
            selected.add(bestNext);
            remaining.remove(bestNext);
        }

        return selected;
    }

    private long calculateOverlap(Set<String> groupAlphabet, CompactState candidate) {
        Set<String> candidateAlpha = new HashSet<>(Arrays.asList(candidate.getAlphabet()));
        candidateAlpha.retainAll(groupAlphabet);
        return candidateAlpha.size();
    }

    private Set<String> getCombinedAlphabet(Collection<CompactState> machines) {
        return machines.stream()
                .flatMap(m -> Arrays.stream(m.getAlphabet()))
                .collect(Collectors.toSet());
    }

    private List<CompactState> findBestPair(List<CompactState> pending) {
        CompactState bestA = pending.get(0);
        CompactState bestB = pending.get(1);
        long maxOverlap = -1;

        for (int i = 0; i < pending.size(); i++) {
            for (int j = i + 1; j < pending.size(); j++) {
                long overlap = calculateOverlap(
                        new HashSet<>(Arrays.asList(pending.get(i).getAlphabet())),
                        pending.get(j)
                );
                if (overlap > maxOverlap) {
                    maxOverlap = overlap;
                    bestA = pending.get(i);
                    bestB = pending.get(j);
                }
            }
        }
        return new ArrayList<>(Arrays.asList(bestA, bestB));
    }

    public List<List<CompactState>> generateClusteringStrategy(List<CompactState> allMachines, int batchSize) {
        List<List<CompactState>> strategy = new ArrayList<>();
        List<CompactState> pending = new ArrayList<>(allMachines);

        // 1. Fase de Grupos Iniciales (Hojas)
        // Usamos tu heurística para armar grupos que tengan sentido (mucha intersección)
        List<List<CompactState>> leafGroups = new ArrayList<>();
        while (!pending.isEmpty()) {
            int currentAmount = Math.min(batchSize, pending.size());
            // Tu método actual: selecciona los 'n' mejores entre sí
            List<CompactState> batch = selectBestCandidates(pending, currentAmount);

            leafGroups.add(new ArrayList<>(batch));
            strategy.add(new ArrayList<>(batch)); // Agregamos a la estrategia
            pending.removeAll(batch);
        }

        // 2. Fase de Consolidación (Crecimiento Incremental)
        // Vamos uniendo los grupos de a poco hasta tener el set total
//        List<CompactState> totalConsolidated = new ArrayList<>();
//        for (List<CompactState> group : leafGroups) {
//            totalConsolidated.addAll(group);
//            if (totalConsolidated.size() > batchSize) {
//                // Solo agregamos pasos intermedios si el grupo creció
//                strategy.add(new ArrayList<>(totalConsolidated));
//            }
//        }

        return strategy;
    }


}