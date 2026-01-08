package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

/**
 * This enum lists the available abstractions.
 */
public enum AbstractionMode {
    Monotonic, Ready, Debugging, ML_openSet, ML_transitionComp, Two_ML_models, Random;

    /**
     * Parse a well-formatted string into an AbstractionMode.
     * Only trims and compares case-insensitively. Returns Ready if null/empty/unmatched.
     */
    public static AbstractionMode fromString(String s) {
        if (s == null || s.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid AbstractionMode: " + s);
        }
        for (AbstractionMode m : values()) {
            if (m.name().equalsIgnoreCase(s.trim())) {
                return m;
            }
        }
        throw new IllegalArgumentException("Invalid AbstractionMode: " + s);
    }
}
