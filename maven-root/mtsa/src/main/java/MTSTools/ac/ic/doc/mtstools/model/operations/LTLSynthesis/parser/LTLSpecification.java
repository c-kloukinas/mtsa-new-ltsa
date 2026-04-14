package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LTLSpecification {

    private final String formula;                           // la fórmula tal cual la escribió el usuario
    private final Map<String, Fluent> fluentDefinitions;    // F1 -> Fluent, F2 -> Fluent
    private final Set<String> usedFluents;                  // fluents efectivamente referenciados en la fórmula

    public LTLSpecification(String formula, Map<String, Fluent> fluentDefinitions) {
        this.formula = Objects.requireNonNull(formula);
        this.fluentDefinitions = new LinkedHashMap<>(fluentDefinitions);

        // Extraer APs de la fórmula y validar contra las definiciones
        Set<String> aps = extractAtomicPropositions(formula);
        for (String ap : aps) {
            if (!fluentDefinitions.containsKey(ap)) {
                throw new IllegalArgumentException(
                        "La fórmula usa el AP '" + ap + "' pero no está definido como fluent. " +
                                "Fluents conocidos: " + fluentDefinitions.keySet());
            }
        }
        this.usedFluents = Collections.unmodifiableSet(aps);
    }

    public String getFormula()                        { return formula; }
    public Map<String, Fluent> getFluentDefinitions() { return fluentDefinitions; }
    public Set<String> getUsedFluents()               { return usedFluents; }

    /** Fluents definidos pero no usados — útil para warnings. */
    public Set<String> getUnusedFluents() {
        Set<String> unused = new LinkedHashSet<>(fluentDefinitions.keySet());
        unused.removeAll(usedFluents);
        return unused;
    }

    // ----------- Parser de APs -----------
    public static final Set<String> LTL_KEYWORDS = Set.of(
            "G", "F", "X", "U", "R", "W", "M",       // operadores temporales
            "true", "false"                           // constantes
    );

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z_0-9]*");

    private static Set<String> extractAtomicPropositions(String formula) {
        Set<String> aps = new LinkedHashSet<>();
        Matcher m = IDENTIFIER.matcher(formula);
        while (m.find()) {
            String token = m.group();
            if (!LTL_KEYWORDS.contains(token)) {
                aps.add(token);
            }
        }
        return aps;
    }
}