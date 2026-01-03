package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import net.sf.javabdd.BDD;

import java.util.ArrayList;
import java.util.List;

/** Stores intermediate x[j][r][i], y[j][r], z[j] for later strategy extraction / debugging. */
public class GR1Memory {
    // Dimensions: [sysJustice][envJustice][rCount]
    // Each x_mem[j][i][r] is a BDD representing the set of states satisfying the GR(1) condition for system goal j, environment goal i, at iteration r.
    public BDD[][][] x_mem;
    // Dimensions: [sysJustice][rCount]
    // Each y_mem[j][r] is the set of states from which the system can force satisfaction of justice j at that outer iteration.
    public BDD[][] y_mem;
    // per-j last y / z
    // Stores: the outer greatest fixpoint variable Z, per system justice j.
    public BDD[] z_mem;

    public List<BDD> z_fixpoints; // store z at each outer iteration
    public int[] r_max;

    public GR1Memory(int sysJ, int envJ, int initialR) {
        x_mem = new BDD[sysJ][envJ][initialR];
        y_mem = new BDD[sysJ][initialR];
        z_mem = new BDD[sysJ];
        r_max = new int[sysJ];
        z_fixpoints = new ArrayList<>();
    }

    /* utilities to extend (keep similar to your original) */
    public static BDD[][][] extendX(BDD[][][] old, int newR) {
        int S = old.length;
        int E = old[0].length;
        BDD[][][] n = new BDD[S][E][newR];
        for (int s=0;s<S;s++) for (int e=0;e<E;e++)
            System.arraycopy(old[s][e], 0, n[s][e], 0, Math.min(old[s][e].length, newR));
        return n;
    }
    public static BDD[][] extendY(BDD[][] old, int newR) {
        int S = old.length;
        BDD[][] n = new BDD[S][newR];
        for (int s=0;s<S;s++)
            System.arraycopy(old[s], 0, n[s], 0, Math.min(old[s].length, newR));
        return n;
    }
}