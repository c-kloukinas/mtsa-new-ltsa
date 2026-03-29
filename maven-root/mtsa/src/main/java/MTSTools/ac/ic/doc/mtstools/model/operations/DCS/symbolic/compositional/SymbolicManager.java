package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import net.sf.javabdd.BDDFactory;
import net.sf.javabdd.JFactory;

import java.util.*;

public class SymbolicManager {
    private final BDDFactory factory;
    private final Map<LTS<Long, String>, int[]> stateVarsMap = new IdentityHashMap<>();
    private final Map<LTS<Long, String>, int[]> formulaVarsMap = new IdentityHashMap<>();
    private final Map<String, Integer> globalLabelEncoding;
    private final int[] labelVars;
    private final int plantAndLabelVars; // El límite donde terminan los bits fijos
    private final int totalVars;

    public SymbolicManager(
            List<LTS<Long, String>> allPlantLts,
            List<LTS<Long, String>> allAssumptions,
            List<LTS<Long, String>> allGuarantees,
            Set<String> globalAlphabet) {

        // 1. Asignación de bits para etiquetas (Base 0)
        int lBits = Math.max(1, (int) Math.ceil(Math.log(globalAlphabet.size()) / Math.log(2)));
        this.labelVars = new int[lBits];
        for (int i = 0; i < lBits; i++) {
            labelVars[i] = i;
        }

        // 2. Codificación de etiquetas
        this.globalLabelEncoding = new HashMap<>();
        int count = 0;
        for (String action : globalAlphabet) {
            globalLabelEncoding.put(action, count++);
        }

        // 3. Bits para LTS de la Planta (después de lBits)
        int currentOffset = lBits;
        for (LTS<Long, String> lts : allPlantLts) {
            int sBits = calculateRequiredBits(lts);
            stateVarsMap.put(lts, createInterleavedVars(currentOffset, sBits));
            currentOffset += sBits * 2;
        }

        this.plantAndLabelVars = currentOffset;

        // 4. Bits para FÓRMULAS (Assumptions y Guarantees)
        // Se asignan índices fijos que nunca se pisan entre sí
        List<LTS<Long, String>> allFormulas = new ArrayList<>();
        allFormulas.addAll(allAssumptions);
        allFormulas.addAll(allGuarantees);

        for (LTS<Long, String> fLts : allFormulas) {
            int fBits = calculateRequiredBits(fLts);
            formulaVarsMap.put(fLts, createInterleavedVars(currentOffset, fBits));
            currentOffset += fBits * 2;
        }

        // 5. Reservar un bit extra para el estado BOTTOM (Opcional pero recomendado)
        int bottomBit = currentOffset;
        currentOffset += 2; // +2 para mantener la estructura interleaved

        this.totalVars = currentOffset;

        // 6. Inicialización de la Factory con el tamaño final exacto
        this.factory = JFactory.init(5_000_000, 500_000);
        this.factory.setVarNum(totalVars);

        System.out.println("SymbolicManager inicializado con " + totalVars + " variables totales.");
    }

    // --- Métodos de utilidad para limpieza ---

    private int calculateRequiredBits(LTS<Long, String> lts) {
        int nStates = lts.getStates().size();
        return Math.max(1, (int) Math.ceil(Math.log(nStates) / Math.log(2)));
    }

    private int[] createInterleavedVars(int startOffset, int numBits) {
        int[] vars = new int[numBits];
        for (int i = 0; i < numBits; i++) {
            vars[i] = startOffset + (i * 2);
        }
        return vars;
    }

    // --- Getters ---

    public int[] getVarsForLTS(LTS<Long, String> lts) {
        // Busca primero en planta, luego en fórmulas
        if (stateVarsMap.containsKey(lts)) return stateVarsMap.get(lts);
        return formulaVarsMap.get(lts);
    }

    public int getPlantVarsLimit() {
        return plantAndLabelVars;
    }
    public int getNextFreeVar() {
        return totalVars;
    }
    // Getters para el Solver y la Planta
    public BDDFactory getFactory() { return factory; }
    public Map<LTS<Long, String>, int[]> getStateVarsMap() { return stateVarsMap; }
    public Map<String, Integer> getGlobalLabelEncoding() { return globalLabelEncoding; }
    public int[] getLabelVars() { return labelVars; }
}