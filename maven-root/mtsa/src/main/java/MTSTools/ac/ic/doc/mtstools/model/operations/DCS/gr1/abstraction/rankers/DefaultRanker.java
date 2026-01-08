package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.rankers;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.Recommendation;

import java.util.Comparator;

/**
 * Ranker that doesn't care if the action is controllable or not, it only returns lexicografical order.
 */
public class DefaultRanker<State, Action>  implements Comparator<Recommendation<State, Action>> {

    /**
     * Compares two recommendations for ranking purposes.
     * Returns:
     * -1 if r1 is smaller than r2;
     * 0 if r1 and r2 are equal; and
     * 1 if r1 is greater than r2.
     */
    @Override
    public int compare(Recommendation<State, Action> r1, Recommendation<State, Action> r2) {
        return r1.compareTo(r2);
    }
}
