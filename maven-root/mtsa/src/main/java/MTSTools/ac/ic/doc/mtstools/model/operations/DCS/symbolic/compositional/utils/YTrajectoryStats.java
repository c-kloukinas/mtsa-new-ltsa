package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class YTrajectoryStats {

    private static class Row {
        final int zIter, j, cy;
        final int nodes;
        final double sat;
        final boolean bisim;
        final long iterNs;

        Row(int zIter, int j, int cy, int nodes, double sat, boolean bisim, long iterNs) {
            this.zIter = zIter;
            this.j = j;
            this.cy = cy;
            this.nodes = nodes;
            this.sat = sat;
            this.bisim = bisim;
            this.iterNs = iterNs;
        }
    }

    private final List<Row> rows = new ArrayList<>();

    public void record(int zIter, int j, int cy,
                       int nodes, double sat, boolean bisim, long iterNs) {
        rows.add(new Row(zIter, j, cy, nodes, sat, bisim, iterNs));
    }

    public void printSummary() {
        if (rows.isEmpty()) {
            System.out.println("[YTrajectoryStats] sin registros");
            return;
        }

        double sumNodes = 0, sumSat = 0;
        long sumIterNs = 0;
        int maxNodes = 0;
        double maxSat = 0;
        long maxIterNs = 0;
        Row maxNodesRow = null, maxSatRow = null, maxIterRow = null;

        for (Row r : rows) {
            sumNodes  += r.nodes;
            sumSat    += r.sat;
            sumIterNs += r.iterNs;
            if (r.nodes  > maxNodes)  { maxNodes  = r.nodes;  maxNodesRow = r; }
            if (r.sat    > maxSat)    { maxSat    = r.sat;    maxSatRow   = r; }
            if (r.iterNs > maxIterNs) { maxIterNs = r.iterNs; maxIterRow  = r; }
        }

        // Percentiles sobre iterNs — copia ordenada para no tocar `rows`.
        long[] times = new long[rows.size()];
        for (int i = 0; i < rows.size(); i++) times[i] = rows.get(i).iterNs;
        java.util.Arrays.sort(times);
        long medianNs = times[times.length / 2];
        long p90Ns    = times[(int) (times.length * 0.90)];
        long p99Ns    = times[Math.min(times.length - 1, (int) (times.length * 0.99))];

        System.out.println("==== YTrajectoryStats ====");
        System.out.println("iteraciones de μY totales: " + rows.size());
        System.out.printf ("nodes promedio: %.1f%n", sumNodes / rows.size());
        System.out.printf ("sat   promedio: %.3g%n", sumSat   / rows.size());
        if (maxNodesRow != null) {
            System.out.printf("nodes máximo:   %d (zIter=%d j=%d cy=%d)%n",
                    maxNodes, maxNodesRow.zIter, maxNodesRow.j, maxNodesRow.cy);
        }
        if (maxSatRow != null) {
            System.out.printf("sat   máximo:   %.3g (zIter=%d j=%d cy=%d)%n",
                    maxSat, maxSatRow.zIter, maxSatRow.j, maxSatRow.cy);
        }
        System.out.println("--- tiempo por iteración ---");
        System.out.printf("total:    %.3f s%n",  sumIterNs / 1e9);
        System.out.printf("promedio: %.3f ms%n", (sumIterNs / (double) rows.size()) / 1e6);
        System.out.printf("mediana:  %.3f ms%n", medianNs / 1e6);
        System.out.printf("p90:      %.3f ms%n", p90Ns / 1e6);
        System.out.printf("p99:      %.3f ms%n", p99Ns / 1e6);
        if (maxIterRow != null) {
            System.out.printf("máximo:   %.3f ms (zIter=%d j=%d cy=%d, nodes=%d)%n",
                    maxIterNs / 1e6,
                    maxIterRow.zIter, maxIterRow.j, maxIterRow.cy, maxIterRow.nodes);
        }
        System.out.println("==========================");
    }

    public void writeCsv(String path) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(path))) {
            pw.println("zIter,j,cy,nodes,sat,bisim");
            for (Row r : rows) {
                pw.printf("%d,%d,%d,%d,%.6g,%b%n",
                        r.zIter, r.j, r.cy, r.nodes, r.sat, r.bisim);
            }
            System.out.println("[YTrajectoryStats] CSV escrito en " + path);
        } catch (IOException e) {
            System.err.println("[YTrajectoryStats] error: " + e.getMessage());
        }
    }
}
