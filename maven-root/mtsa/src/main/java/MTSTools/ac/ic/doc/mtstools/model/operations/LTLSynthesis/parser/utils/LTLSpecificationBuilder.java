package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.utils;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.LTLSpecification;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class LTLSpecificationBuilder {

    private String formula;
    private final Map<String, Fluent> fluents = new LinkedHashMap<>();

    public LTLSpecificationBuilder formula(String formula) {
        this.formula = formula;
        return this;
    }
    public LTLSpecificationBuilder fluent(Fluent fluent) {
        validateFluentName(fluent.getName());
        fluents.put(fluent.getName(), fluent);
        return this;
    }

    public LTLSpecificationBuilder fluent(String name, Set<Symbol> initiating,
                                          Set<Symbol> finishing, boolean initialValue) {
        validateFluentName(name);
        fluents.put(name, new FluentImpl(name, initiating, finishing, initialValue));
        return this;
    }

    private static void validateFluentName(String name) {
        if (LTLSpecification.LTL_KEYWORDS.contains(name)) {
            throw new IllegalArgumentException(
                    "'" + name + "' es una palabra reservada de LTL. " +
                            "Elegí otro nombre para el fluent.");
        }
    }

    public LTLSpecificationBuilder fluent(String name, Fluent fluent) {
        validateFluentName(name);
        fluents.put(name, fluent);
        return this;
    }

    public LTLSpecification build() {
        if (formula == null) throw new IllegalStateException("Falta la fórmula");
        return new LTLSpecification(formula, fluents);
    }
}