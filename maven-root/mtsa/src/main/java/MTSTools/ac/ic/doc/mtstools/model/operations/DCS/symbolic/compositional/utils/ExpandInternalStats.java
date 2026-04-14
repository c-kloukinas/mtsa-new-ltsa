package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ExpandInternalStats {

    private static class Row {
        final int zIter, j, cy;
        final int cmIndex;
        final boolean hasStateVars;
        final int nYplant;
        final int nClassesInY;   // -1 si !hasStateVars
        final int nExpanded;     // -1 si !hasStateVars
        final int nRest;
        final int nNewStates;
        final int nYexpandedAfterOr;
        final long elapsedNs;

        Row(int zIter, int j, int cy, int cmIndex, boolean hasStateVars,
            int nYplant, int nClassesInY, int nExpanded, int nRest,
            int nNewStates, int nYexpandedAfterOr, long elapsedNs) {
            this.zIter = zIter;
            this.j = j;
            this.cy = cy;
            this.cmIndex = cmIndex;
            this.hasStateVars = hasStateVars;
            this.nYplant = nYplant;
            this.nClassesInY = nClassesInY;
            this.nExpanded = nExpanded;
            this.nRest = nRest;
            this.nNewStates = nNewStates;
            this.nYexpandedAfterOr = nYexpandedAfterOr;
            this.elapsedNs = elapsedNs;
        }
    }

    private final List<Row> rows = new ArrayList<>();

    public void record(int zIter, int j, int cy, int cmIndex, boolean hasStateVars,
                       int nYplant, int nClassesInY, int nExpanded, int nRest,
                       int nNewStates, int nYexpandedAfterOr, long elapsedNs) {
        rows.add(new Row(zIter, j, cy, cmIndex, hasStateVars,
                nYplant, nClassesInY, nExpanded, nRest,
                nNewStates, nYexpandedAfterOr, elapsedNs));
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
        System.out.printf("  %-18s avg=%9.1f  med=%7d  p90=%7d  p99=%7d  max=%7d%n",
                name, avg, pctInt(sorted, 0.50), pctInt(sorted, 0.90),
                pctInt(sorted, 0.99), max);
    }

    public void printSummary() {
        if (rows.isEmpty()) {
            System.out.println("[ExpandInternalStats] sin registros");
            return;
        }

        int n = rows.size();
        int[] nYplant           = new int[n];
        int[] nClassesInY       = new int[n];
        int[] nExpanded         = new int[n];
        int[] nRest             = new int[n];
        int[] nNewStates        = new int[n];
        int[] nYexpandedAfterOr = new int[n];

        int classCount = 0;
        for (int i = 0; i < n; i++) {
            Row r = rows.get(i);
            nYplant[i]           = r.nYplant;
            nRest[i]             = r.nRest;
            nNewStates[i]        = r.nNewStates;
            nYexpandedAfterOr[i] = r.nYexpandedAfterOr;
            if (r.hasStateVars) {
                nClassesInY[classCount] = r.nClassesInY;
                nExpanded[classCount]   = r.nExpanded;
                classCount++;
            }
        }
        int[] nClassesInYTrimmed = Arrays.copyOf(nClassesInY, classCount);
        int[] nExpandedTrimmed   = Arrays.copyOf(nExpanded, classCount);

        System.out.println("==== ExpandInternalStats ====");
        System.out.println("filas (cm-events): " + n);
        System.out.println("  con stateVars:   " + classCount);
        System.out.println("nodeCount por paso interno:");
        printColumn("nYplant",           nYplant);
        if (classCount > 0) {
            printColumn("nClassesInY (3)",  nClassesInYTrimmed);
            printColumn("nExpanded (4)",    nExpandedTrimmed);
        }
        printColumn("nRest (1/5)",       nRest);
        printColumn("nNewStates (2/6)",  nNewStates);
        printColumn("nYexpandedAfterOr (7)", nYexpandedAfterOr);

        // Buscar la fila del peor caso global (la que vimos en ExpandStats)
        Row worst = null;
        int worstSize = -1;
        for (Row r : rows) {
            int candidate = Math.max(
                    Math.max(r.nClassesInY, r.nExpanded),
                    Math.max(r.nNewStates,  r.nYexpandedAfterOr));
            if (candidate > worstSize) {
                worstSize = candidate;
                worst = r;
            }
        }
        if (worst != null) {
            System.out.println("--- peor fila (mayor pico interno) ---");
            System.out.printf("  zIter=%d j=%d cy=%d cmIndex=%d hasStateVars=%b%n",
                    worst.zIter, worst.j, worst.cy, worst.cmIndex, worst.hasStateVars);
            System.out.printf("  Yplant=%d  classesInY=%d  expanded=%d  rest=%d  newStates=%d  YexpAfterOr=%d%n",
                    worst.nYplant, worst.nClassesInY, worst.nExpanded,
                    worst.nRest, worst.nNewStates, worst.nYexpandedAfterOr);
            System.out.printf("  elapsedNs=%d%n", worst.elapsedNs);
        }
        System.out.println("==============================");
    }

    public void writeCsv(String path) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(path))) {
            pw.println("zIter,j,cy,cmIndex,hasStateVars,nYplant,nClassesInY,nExpanded,nRest,nNewStates,nYexpandedAfterOr,elapsedNs");
            for (Row r : rows) {
                pw.printf("%d,%d,%d,%d,%b,%d,%d,%d,%d,%d,%d,%d%n",
                        r.zIter, r.j, r.cy, r.cmIndex, r.hasStateVars,
                        r.nYplant, r.nClassesInY, r.nExpanded, r.nRest,
                        r.nNewStates, r.nYexpandedAfterOr, r.elapsedNs);
            }
            System.out.println("[ExpandInternalStats] CSV escrito en " + path);
        } catch (IOException e) {
            System.err.println("[ExpandInternalStats] error: " + e.getMessage());
        }
    }
}