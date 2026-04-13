package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser;

import java.util.*;
import java.util.regex.*;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;

/**
 * Parser de fórmulas LTL con Fluents
 * Extrae fluents de una fórmula y los convierte en proposiciones atómicas
 *
 * Trabaja con la clase FluentImpl existente en el proyecto
 *
 * Ejemplo:
 * Entrada:  G(F1 -> F F2)
 * Fluents:  F1 = <{a,b}, {c}>, F2 = <{x}, {y}>
 * Salida LTL: G(fluent_F1 -> F fluent_F2)
 * APs extraídas: {fluent_F1, fluent_F2}
 */
public class FluentLTLParser {

    // Estructura para retornar resultado del parsing
    public static class ParsedLTL {
        public String originalFormula;              // Fórmula original con fluents
        public String transformedFormula;           // Fórmula con nombres de APs
        public Set<String> extractedAPs;            // APs extraídas (fluent_F1, fluent_F2, etc.)
        public Map<String, Fluent> fluentMap;       // Mapeo de nombre fluent a objeto Fluent

        public ParsedLTL(String original, String transformed, Set<String> aps, Map<String, Fluent> fluentMap) {
            this.originalFormula = original;
            this.transformedFormula = transformed;
            this.extractedAPs = aps;
            this.fluentMap = fluentMap;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("ParsedLTL{\n");
            sb.append("  Original: ").append(originalFormula).append("\n");
            sb.append("  Transformed: ").append(transformedFormula).append("\n");
            sb.append("  APs: ").append(extractedAPs).append("\n");
            sb.append("  Fluents:\n");
            for (Fluent f : fluentMap.values()) {
                sb.append("    - ").append(f).append("\n");
            }
            sb.append("}");
            return sb.toString();
        }
    }

    /**
     * Parsea una fórmula LTL con fluents y extrae los APs
     * Trabaja con FluentImpl del proyecto
     *
     * @param formulaWithFluents Fórmula como "G(F1 -> F F2)"
     * @param fluentDefinitions Map de fluents del proyecto:
     *                          F1 -> FluentImpl(...), F2 -> FluentImpl(...)
     * @return ParsedLTL con fórmula transformada y APs extraídas
     */
    public static ParsedLTL parseLTLFormula(String formulaWithFluents, Map<String, Fluent> fluentDefinitions) {
        // Validar entrada
        if (formulaWithFluents == null || formulaWithFluents.trim().isEmpty()) {
            throw new IllegalArgumentException("Formula cannot be null or empty");
        }

        if (fluentDefinitions == null) {
            fluentDefinitions = new HashMap<>();
        }

        // Extraer todos los fluents mencionados en la fórmula
        Set<String> mentionedFluents = extractFluentNames(formulaWithFluents);

        // Validar que todos los fluents mencionados estén definidos
        for (String fluentName : mentionedFluents) {
            if (!fluentDefinitions.containsKey(fluentName)) {
                throw new IllegalArgumentException(
                        "Fluent '" + fluentName + "' is used in formula but not defined");
            }
        }

        // Crear APs normalizadas para cada fluent
        Set<String> extractedAPs = new HashSet<>();
        String transformedFormula = formulaWithFluents;

        // Reemplazar cada fluent por su AP normalizada
        for (String fluentName : mentionedFluents) {
            String apName = "fluent_" + fluentName;
            extractedAPs.add(apName);

            // Reemplazar F1 por fluent_F1 (pero no si es parte de otra palabra)
            transformedFormula = transformedFormula.replaceAll(
                    "\\b" + Pattern.quote(fluentName) + "\\b",
                    apName
            );
        }

        // Crear copia del map de fluents para retornar
        Map<String, Fluent> resultFluentMap = new HashMap<>();
        for (String fluentName : mentionedFluents) {
            resultFluentMap.put(fluentName, fluentDefinitions.get(fluentName));
        }

        return new ParsedLTL(formulaWithFluents, transformedFormula, extractedAPs, resultFluentMap);
    }

    /**
     * Extrae los nombres de fluents de una fórmula
     * Busca patrones como F1, F2, etc. (una F mayúscula seguida de dígitos)
     */
    private static Set<String> extractFluentNames(String formula) {
        Set<String> fluents = new HashSet<>();

        // Patrón: F seguido de uno o más dígitos (F1, F2, F123, etc.)
        Pattern pattern = Pattern.compile("\\bF\\d+\\b");
        Matcher matcher = pattern.matcher(formula);

        while (matcher.find()) {
            fluents.add(matcher.group());
        }

        return fluents;
    }

    /**
     * Valida que una fórmula LTL sea sintácticamente correcta
     * (verificación básica de paréntesis y operadores)
     */
    public static boolean validateFormulaSyntax(String formula) {
        if (formula == null || formula.isEmpty()) {
            return false;
        }

        // Verificar paréntesis balanceados
        int parenCount = 0;
        for (char c : formula.toCharArray()) {
            if (c == '(') parenCount++;
            else if (c == ')') parenCount--;

            if (parenCount < 0) return false;
        }

        if (parenCount != 0) return false;

        // Verificar que no haya operadores duplicados o mal ubicados
        if (formula.contains("->->") || formula.contains("&&") || formula.contains("||")) {
            return false;
        }

        return true;
    }

    /**
     * Obtiene información formateada sobre los fluents extraídos
     */
    public static String getFluentInfo(Map<String, Fluent> fluentMap) {
        StringBuilder sb = new StringBuilder();
        sb.append("Extracted Fluents:\n");

        for (Fluent fluent : fluentMap.values()) {
            sb.append(String.format("  %s%n", fluent.toString()));
            sb.append(String.format("    - Initiating actions: %s%n", fluent.getInitiatingActions()));
            sb.append(String.format("    - Terminating actions: %s%n", fluent.getTerminatingActions()));
            sb.append(String.format("    - Initial value: %s%n%n", fluent.getInitialValue()));
        }

        return sb.toString();
    }

    // Fórmulas de ejemplo
    //        String[] formulas = {
    //                "G(F1 -> F F2)",
    //                "F(F1 & F2)",
    //                "G(F3) | F(F1)",
    //                "(F1 -> F F2) & G(! F3)"
    //        };

}
