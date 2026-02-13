package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import org.jgrapht.alg.util.Triple;

import java.util.Set;

public class Splitter {
    enum SplitterType {
        PRIMARY,
        SECONDARY
    }

    private final Set<Long> sourceBlock;
    private final Set<Triple<Long, String, Long>> transitions;
    private final SplitterType type;

    public Splitter(Set<Long> sourceBlock, Set<Triple<Long, String, Long>> transitions, SplitterType type) {
        this.sourceBlock = sourceBlock;
        this.transitions = transitions;
        this.type = type;
    }

    public Set<Long> sourceBlock() {
        return sourceBlock;
    }

    public Set<Triple<Long, String, Long>> transitions() {
        return transitions;
    }

    public SplitterType type() {
        return type;
    }

    // Records automatically generate equals(), hashCode(), and toString().
    // You would need to add them here manually for full equivalence.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Splitter splitter = (Splitter) o;
        return java.util.Objects.equals(sourceBlock, splitter.sourceBlock) &&
                java.util.Objects.equals(transitions, splitter.transitions) &&
                type == splitter.type;
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(sourceBlock, transitions, type);
    }
}
