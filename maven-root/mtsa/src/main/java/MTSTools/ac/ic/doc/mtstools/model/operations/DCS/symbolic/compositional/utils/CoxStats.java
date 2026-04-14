package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CoxStats {

    private static class Row {
        final int zIter, j, cy;
        final int nX, nXnext, nCT, nToX, nCanReach, nBadUncont, nResult;
        final long elapsedNs;
        final boolean bisim;

        Row(int zIter, int j, int cy,
            int nX, int nXnext, int nCT, int nToX, int nCanReach,
            int nBadUncont, int nResult, long elapsedNs, boolean bisim) {
            this.zIter      = zIter;
            this.j          = j;
            this.cy         = cy;
            this.nX         = nX;
            this.nXnext     = nXnext;
            this.nCT        = nCT;
            this.nToX       = nToX;
            this.nCanReach  = nCanReach;
            this.nBadUncont = nBadUncont;
            this.nResult    = nResult;
            this.elapsedNs  = elapsedNs;
            this.bisim      = bisim;
        }
    }

    private final List<Row> rows = new ArrayList<>();

    public void record(int zIter, int j, int cy,
                       int nX, int nXnext, int nCT, int nToX, int nCanReach,
                       int nBadUncont, int nResult, long elapsedNs, boolean bisim) {
        rows.add(new Row(zIter, j, cy, nX, nXnext, nCT, nToX, nCanReach,
                nBadUncont, nResult, elapsedNs, bisim));
    }

    public Integer findNX(int zIter, int j, int cy) {
        for (Row r : rows) {
            if (r.zIter == zIter && r.j == j && r.cy == cy) {
                return r.nX;
            }
        }
        return null;
    }



    private static long pct(long[] sorted, double p) {
        if (sorted.length == 0) return 0;
        int idx = (int) (sorted.length * p);
        if (idx >= sorted.length) idx = sorted.length - 1;
        return sorted[idx];
    }

    private static int pctInt(int[] sorted, double p) {
        if (sorted.length == 0) return 0;
        int idx = (int) (sorted.length * p);
        if (idx >= sorted.length) idx = sorted.length - 1;
        return sorted[idx];
    }

    private void printColumn(String name, int[] values) {
        int[] sorted = values.clone();
        Arrays.sort(sorted);
        long sum = 0;
        int max = 0;
        for (int v : values) {
            sum += v;
            if (v > max) max = v;
        }
        double avg = sum / (double) values.length;
        System.out.printf("  %-12s avg=%9.1f  med=%7d  p90=%7d  p99=%7d  max=%7d%n",
                name, avg, pctInt(sorted, 0.50), pctInt(sorted, 0.90),
                pctInt(sorted, 0.99), max);
    }

    public void printSummary() {
        if (rows.isEmpty()) {
            System.out.println("[CoxStats] sin registros");
            return;
        }

        int n = rows.size();
        int[] nX         = new int[n];
        int[] nXnext     = new int[n];
        int[] nCT        = new int[n];
        int[] nToX       = new int[n];
        int[] nCanReach  = new int[n];
        int[] nBadUncont = new int[n];
        int[] nResult    = new int[n];
        long[] times     = new long[n];

        long sumNs = 0;
        for (int i = 0; i < n; i++) {
            Row r = rows.get(i);
            nX[i]         = r.nX;
            nXnext[i]     = r.nXnext;
            nCT[i]        = r.nCT;
            nToX[i]       = r.nToX;
            nCanReach[i]  = r.nCanReach;
            nBadUncont[i] = r.nBadUncont;
            nResult[i]    = r.nResult;
            times[i]      = r.elapsedNs;
            sumNs += r.elapsedNs;
        }

        long[] sortedTimes = times.clone();
        Arrays.sort(sortedTimes);

        System.out.println("==== CoxStats ====");
        System.out.println("llamadas a cox: " + n);
        System.out.println("nodeCount por etapa:");
        printColumn("nX",         nX);
        printColumn("nXnext",     nXnext);
        printColumn("nCT",        nCT);
        printColumn("nToX",       nToX);
        printColumn("nCanReach",  nCanReach);
        printColumn("nBadUncont", nBadUncont);
        printColumn("nResult",    nResult);
        System.out.println("tiempo por llamada:");
        System.out.printf("  total:    %.3f s%n",  sumNs / 1e9);
        System.out.printf("  promedio: %.3f ms%n", (sumNs / (double) n) / 1e6);
        System.out.printf("  mediana:  %.3f ms%n", pct(sortedTimes, 0.50) / 1e6);
        System.out.printf("  p90:      %.3f ms%n", pct(sortedTimes, 0.90) / 1e6);
        System.out.printf("  p99:      %.3f ms%n", pct(sortedTimes, 0.99) / 1e6);
        System.out.printf("  máximo:   %.3f ms%n", pct(sortedTimes, 1.00) / 1e6);
        System.out.println("==================");
    }

    public void writeCsv(String path) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(path))) {
            pw.println("zIter,j,cy,nX,nXnext,nCT,nToX,nCanReach,nBadUncont,nResult,elapsedNs,bisim");
            for (Row r : rows) {
                pw.printf("%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%b%n",
                        r.zIter, r.j, r.cy,
                        r.nX, r.nXnext, r.nCT, r.nToX, r.nCanReach,
                        r.nBadUncont, r.nResult, r.elapsedNs, r.bisim);
            }
            System.out.println("[CoxStats] CSV escrito en " + path);
        } catch (IOException e) {
            System.err.println("[CoxStats] error: " + e.getMessage());
        }
    }
}