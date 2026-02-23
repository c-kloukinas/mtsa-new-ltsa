package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import net.sf.javabdd.BDDFactory;
import net.sf.javabdd.JFactory;

import java.util.*;

public class SymbolicManager {
    private final BDDFactory factory;
    private final Map<LTS<Long, String>, int[]> stateVarsMap = new IdentityHashMap<>();
    private final Map<String, Integer> globalLabelEncoding;
    private final int[] labelVars;
    private final int plantAndLabelVars; // El límite donde terminan los bits fijos

    public SymbolicManager(List<LTS<Long, String>> allLts, Set<String> globalAlphabet) {
        // 1. Asignación de bits para etiquetas PRIMERO
        int lBits = Math.max(1, (int) Math.ceil(Math.log(globalAlphabet.size()) / Math.log(2)));
        this.labelVars = new int[lBits];
        for (int i = 0; i < lBits; i++) {
            labelVars[i] = i; // Empiezan en 0, 1, 2...
        }

        // 2. Codificación de etiquetas
        this.globalLabelEncoding = new HashMap<>();
        int count = 0;
        for (String action : globalAlphabet) {
            globalLabelEncoding.put(action, count++);
        }

        // 3. Asignación de bits para cada LTS (empezando después de lBits)
        int totalStateBitsUsed = 0;
        for (LTS<Long, String> lts : allLts) {
            int nStates = lts.getStates().size();
            int sBits = Math.max(1, (int) Math.ceil(Math.log(nStates) / Math.log(2)));

            int[] vars = new int[sBits];
            for (int i = 0; i < sBits; i++) {
                // El índice base ahora es lBits + lo que ya usamos de estados
                vars[i] = lBits + totalStateBitsUsed + (i * 2);
            }
            stateVarsMap.put(lts, vars);
            totalStateBitsUsed += sBits * 2;
        }

        this.plantAndLabelVars = lBits + totalStateBitsUsed;

        // 4. Inicialización de la Factory única
        this.factory = JFactory.init(5_000_000, 500_000);

        // Seteamos el total fijo + el margen para fórmulas dinámicas
        this.factory.setVarNum(plantAndLabelVars + 15);
    }
    public int getPlantVarsLimit() {
        return plantAndLabelVars;
    }
    // Getters para el Solver y la Planta
    public BDDFactory getFactory() { return factory; }
    public Map<LTS<Long, String>, int[]> getStateVarsMap() { return stateVarsMap; }
    public Map<String, Integer> getGlobalLabelEncoding() { return globalLabelEncoding; }
    public int[] getLabelVars() { return labelVars; }
}