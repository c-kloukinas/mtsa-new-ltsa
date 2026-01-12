package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic;

import net.sf.javabdd.BDD;

import java.util.ArrayList;
import java.util.List;

/** Stores intermediate x[j][r][i], y[j][r], z[j] for later strategy extraction / debugging. */
class GR1Memory {
    public BDD[][][] x_mem;  // [j][r][i]
    public BDD[][] y_mem;    // [j][r]
    public BDD[] z_mem;      // [j]
    public int[] r_max;      // [j]
    public List<BDD> z_fixpoints;
    public GR1Memory(int sysJ, int envJ, int initialR) {
        x_mem = new BDD[sysJ][initialR][envJ];
        y_mem = new BDD[sysJ][initialR];
        z_mem = new BDD[sysJ];
        r_max = new int[sysJ];
        z_fixpoints = new ArrayList<>();
    }
    public static BDD[][][] extendX(BDD[][][] old, int newR) {
        int n = old.length;
        int currentR = (n > 0 && old[0] != null) ? old[0].length : 0;
        int m = (n > 0 && currentR > 0 && old[0][0] != null) ? old[0][0].length : 1;

        BDD[][][] extended = new BDD[n][newR][m];

        for (int j = 0; j < n; j++) {
            for (int r = 0; r < Math.min(currentR, newR); r++) {
                if (old[j][r] != null) {
                    System.arraycopy(old[j][r], 0, extended[j][r], 0, m);
                }
            }
        }

        return extended;
    }

    public static BDD[][] extendY(BDD[][] old, int newR) {
        int n = old.length;
        int currentR = (n > 0) ? old[0].length : 0;

        BDD[][] extended = new BDD[n][newR];

        for (int j = 0; j < n; j++) {
            for (int r = 0; r < Math.min(currentR, newR); r++) {
                extended[j][r] = (old[j][r] != null) ? old[j][r].id() : null;
            }
        }

        return extended;
    }
}