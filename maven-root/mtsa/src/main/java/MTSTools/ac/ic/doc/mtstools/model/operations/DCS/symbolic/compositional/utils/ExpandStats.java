package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class ExpandStats {

    private static class Row {
        final int zIter, j, cy;
        final int nodesBefore, nodesAfter;
        final double satBefore, satAfter;
        final long elapsedNs;

        Row(int zIter, int j, int cy,
            int nodesBefore, int nodesAfter,
            double satBefore, double satAfter,
            long elapsedNs) {
            this.zIter = zIter;
            this.j = j;
            this.cy = cy;
            this.nodesBefore = nodesBefore;
            this.nodesAfter = nodesAfter;
            this.satBefore = satBefore;
            this.satAfter = satAfter;
            this.elapsedNs = elapsedNs;
        }

        double nodeRatio() {
            return nodesBefore == 0 ? Double.NaN
                    : (double) nodesAfter / nodesBefore;
        }

        double satRatio() {
            return satBefore == 0.0 ? Double.NaN : satAfter / satBefore;
        }

        // El número clave: cuánto crece el BDD por cada "unidad" de
        // crecimiento en estados. >1 = inflado estructural.
        double inflationRatio() {
            double sr = satRatio();
            if (Double.isNaN(sr) || sr == 0.0) return Double.NaN;
            return nodeRatio() / sr;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private long totalExpandNs = 0;

    public void record(int zIter, int j, int cy,
                       int nodesBefore, int nodesAfter,
                       double satBefore, double satAfter,
                       long elapsedNs) {
        rows.add(new Row(zIter, j, cy,
                nodesBefore, nodesAfter,
                satBefore, satAfter,
                elapsedNs));
        totalExpandNs += elapsedNs;
    }

    public long totalExpandNs() {
        return totalExpandNs;
    }

    public void printSummary(long totalWallClockNs) {
        if (rows.isEmpty()) {
            System.out.println("[ExpandStats] sin registros");
            return;
        }

        double avgNodeRatio = 0, avgSatRatio = 0, avgInflation = 0;
        double maxInflation = Double.NEGATIVE_INFINITY;
        Row maxInflationRow = null;
        int infCount = 0;

        long sumNodesBefore = 0, sumNodesAfter = 0;

        int maxDelta = Integer.MIN_VALUE;
        Row maxDeltaRow = null;

        double maxNodeRatio = Double.NEGATIVE_INFINITY;
        Row maxNodeRatioRow = null;

        int maxNodesAfter = 0;
        Row maxNodesAfterRow = null;

        for (Row r : rows) {
            avgNodeRatio += r.nodeRatio();
            avgSatRatio  += r.satRatio();
            double infl  = r.inflationRatio();
            if (!Double.isNaN(infl)) {
                avgInflation += infl;
                infCount++;
                if (infl > maxInflation) {
                    maxInflation = infl;
                    maxInflationRow = r;
                }
            }

            sumNodesBefore += r.nodesBefore;
            sumNodesAfter  += r.nodesAfter;

            int delta = r.nodesAfter - r.nodesBefore;
            if (delta > maxDelta) {
                maxDelta = delta;
                maxDeltaRow = r;
            }

            double nr = r.nodeRatio();
            if (!Double.isNaN(nr) && nr > maxNodeRatio) {
                maxNodeRatio = nr;
                maxNodeRatioRow = r;
            }

            if (r.nodesAfter > maxNodesAfter) {
                maxNodesAfter = r.nodesAfter;
                maxNodesAfterRow = r;
            }
        }
        avgNodeRatio /= rows.size();
        avgSatRatio  /= rows.size();
        if (infCount > 0) avgInflation /= infCount;

        double weightedNodeRatio = sumNodesBefore == 0
                ? Double.NaN
                : (double) sumNodesAfter / sumNodesBefore;

        System.out.println("==== ExpandStats ====");
        System.out.println("registros: " + rows.size());
        System.out.printf ("nodeRatio promedio   (after/before): %.2fx%n", avgNodeRatio);
        System.out.printf ("nodeRatio ponderado  (Σafter/Σbefore): %.2fx%n", weightedNodeRatio);
        System.out.printf ("satRatio  promedio   (after/before): %.2fx%n", avgSatRatio);
        System.out.printf ("inflation promedio   (node/sat):     %.2fx%n", avgInflation);

        if (maxNodeRatioRow != null) {
            System.out.printf("nodeRatio máximo:                  %.2fx "
                            + "(zIter=%d j=%d cy=%d, nodes %d->%d)%n",
                    maxNodeRatio,
                    maxNodeRatioRow.zIter, maxNodeRatioRow.j, maxNodeRatioRow.cy,
                    maxNodeRatioRow.nodesBefore, maxNodeRatioRow.nodesAfter);
        }
        if (maxDeltaRow != null) {
            System.out.printf("delta absoluto máx:                +%d nodos "
                            + "(zIter=%d j=%d cy=%d, nodes %d->%d)%n",
                    maxDelta,
                    maxDeltaRow.zIter, maxDeltaRow.j, maxDeltaRow.cy,
                    maxDeltaRow.nodesBefore, maxDeltaRow.nodesAfter);
        }
        if (maxNodesAfterRow != null) {
            System.out.printf("nodesAfter máx (peor caso abs):    %d "
                            + "(zIter=%d j=%d cy=%d, desde %d nodos)%n",
                    maxNodesAfter,
                    maxNodesAfterRow.zIter, maxNodesAfterRow.j, maxNodesAfterRow.cy,
                    maxNodesAfterRow.nodesBefore);
        }
        if (maxInflationRow != null) {
            System.out.printf("inflation máxima:                  %.2fx "
                            + "(zIter=%d j=%d cy=%d, nodes %d->%d, sat %.2g->%.2g)%n",
                    maxInflation,
                    maxInflationRow.zIter, maxInflationRow.j, maxInflationRow.cy,
                    maxInflationRow.nodesBefore, maxInflationRow.nodesAfter,
                    maxInflationRow.satBefore, maxInflationRow.satAfter);
        }
        System.out.printf("tiempo total en expandY: %.3f s%n",
                totalExpandNs / 1e9);
        if (totalWallClockNs > 0) {
            System.out.printf("                       = %.1f%% del wall clock%n",
                    100.0 * totalExpandNs / totalWallClockNs);
        }
        System.out.println("=====================");
    }

    public void writeCsv(String path) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(path))) {
            pw.println("zIter,j,cy,nodesBefore,nodesAfter,nodeRatio,"
                    + "satBefore,satAfter,satRatio,inflation,elapsedNs");
            for (Row r : rows) {
                pw.printf("%d,%d,%d,%d,%d,%.4f,%.6g,%.6g,%.4f,%.4f,%d%n",
                        r.zIter, r.j, r.cy,
                        r.nodesBefore, r.nodesAfter, r.nodeRatio(),
                        r.satBefore, r.satAfter, r.satRatio(),
                        r.inflationRatio(), r.elapsedNs);
            }
            System.out.println("[ExpandStats] CSV escrito en " + path);
        } catch (IOException e) {
            System.err.println("[ExpandStats] error escribiendo CSV: " + e.getMessage());
        }
    }

    public void printCrossCheck(CoxStats coxStats) {
        System.out.println("==== Cross-check expandY → cox ====");
        System.out.println("zIter j  cy  expandY.nodesAfter  cox[cy].nX  cox[cy+1].nX");
        for (Row r : rows) {
            Integer nXSame = coxStats.findNX(r.zIter, r.j, r.cy);
            Integer nXNext = coxStats.findNX(r.zIter, r.j, r.cy + 1);
            System.out.printf("%5d %2d %3d %18d %12s %12s%n",
                    r.zIter, r.j, r.cy, r.nodesAfter,
                    nXSame == null ? "—" : nXSame.toString(),
                    nXNext == null ? "—" : nXNext.toString());
        }
        System.out.println("===================================");
    }
}


