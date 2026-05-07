package MTSTools.ac.ic.doc.mtstools.model;

import net.sf.javabdd.BDD;
import net.sf.javabdd.BDDFactory;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TestableCustomSymbolicPlant extends CustomSymbolicPlant {

    private final BDDFactory factory;
    private final List<SymbolicComponent> plantComps;
    private final List<SymbolicComponent> formulaComps;
    private final BDD composedTransitions;
    private final BDD initial;
    private final Map<String, Integer> labelEncoding;
    private final int[] labelVars;
    private final Set<String> allActions;

    public TestableCustomSymbolicPlant(
            BDDFactory factory,
            List<SymbolicComponent> plantComps,
            BDD composedTransitions,
            BDD initial,
            Map<String, Integer> labelEncoding,
            int[] labelVars,
            Set<String> allActions) {
        // No llamamos al constructor real — usamos un constructor protegido
        // o factory method para evitar la inicialización pesada.
        super(/* mínimo necesario para no romper */);
        this.factory             = factory;
        this.plantComps          = plantComps;
        this.formulaComps        = Collections.emptyList();
        this.composedTransitions = composedTransitions;
        this.initial             = initial;
        this.labelEncoding       = labelEncoding;
        this.labelVars           = labelVars;
        this.allActions          = allActions;
    }

    @Override public BDDFactory getFactory()                  { return factory; }
    @Override public List<SymbolicComponent> getPlantComponents()   { return plantComps; }
    @Override public List<SymbolicComponent> getFormulaComponents() { return formulaComps; }
    @Override public BDD getComposedTransitions()             { return composedTransitions; }
    @Override public BDD getInitial()                         { return initial; }
    @Override public BDD getLabelEncoding(String action)      {
        return encodeLabel(action, labelVars, labelEncoding.get(action));
    }
    @Override public Set<String> getAllActions()              { return allActions; }
    @Override public int[] getLblVars()                       { return labelVars; }

    private BDD encodeLabel(String action, int[] vars, int code) {
        BDD enc = factory.one();
        for (int j = 0; j < vars.length; j++) {
            BDD bit = factory.ithVar(vars[j]);
            if ((code & (1 << j)) != 0) enc.andWith(bit);
            else                         enc.andWith(bit.not());
        }
        return enc;
    }
}