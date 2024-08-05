package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import ltsa.lts.CompositeState;
import ltsa.lts.EmptyLTSOuput;

import java.io.PrintWriter;

/** This class holds statistic information about the heuristic procedure. */
public class Statistics {

    /** Number of states in the generated controller. */
    private int controllerUsedStates;

    /** Number of expanded transitions. */
    private int expandedTransitions;

    /** Number of transitions in the generated controller. */
    private int controllerUsedTransitions;

    /** System wall clock in milliseconds at the start of the procedure. */
    private long started;

    /** System wall clock in milliseconds at the end of the procedure. */
    private long ended;

    /** during toLive calls, retain the max value of getUsedMemory */
    private long maxMemoryUsed;

    private boolean isRunning = false;
    private long endedTransitiveClosure;
    private long startedTransitiveClosure;
    private long accumTransitiveClosure = 0;

    public void copyValues(Statistics other) {
        controllerUsedStates = other.controllerUsedStates;
        expandedTransitions = other.getExpandedTransitions();
        controllerUsedTransitions = other.controllerUsedTransitions;
        started = other.started;
        ended = other.ended;
        startedTransitiveClosure = other.startedTransitiveClosure;
        endedTransitiveClosure=other.endedTransitiveClosure;
        isRunning = other.isRunning;
        maxMemoryUsed = other.maxMemoryUsed;
    }

    /** Increments the number of expended transitions. */
    public void incExpandedTransitions() {
        expandedTransitions++;
    }

    /** Sets the number of states used in the generated controller. */
    public void setControllerUsedStates(int controllerUsedStates) {
        this.controllerUsedStates = controllerUsedStates;
    }

    /** Sets the number of transitions used in the generated controller. */
    public void setControllerUsedTransitions(int controllerUsedTransitions) {
        this.controllerUsedTransitions = controllerUsedTransitions;
    }

    /** Marks the start of the procedure to measure elapsed time. */
    public void start() {
        isRunning = true;
        started = System.currentTimeMillis();
    }

    /** Marks the end of the procedure to measure elapsed time. */
    public void end() {
        isRunning = false;
        ended = System.currentTimeMillis();
    }

    /** Marks the start of the procedure to measure elapsed time. */
    public void startTransitiveClosure() {
        isRunning = true;
        startedTransitiveClosure = System.currentTimeMillis();
    }

    /** Marks the end of the procedure to measure elapsed time. */
    public void endTransitiveClosure() {
        isRunning = false;
        endedTransitiveClosure = System.currentTimeMillis();
        accumTransitiveClosure+=(endedTransitiveClosure-startedTransitiveClosure);
    }


    /** Indicates if the heuristic procedure is running. */
    public boolean isRunning() {
        return isRunning;
    }



    /** Returns the number of expanded transitions (so far). */
    public int getExpandedTransitions() {
        return expandedTransitions;
    }

    /** Returns the elapsed time from the start of the execution up to now. */
    public long getElapsed() {
        return System.currentTimeMillis() - started;
    }


    /** Returns an approximation of the memory used by the procedure. */
    public long getUsedMemory() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory() /*- base*/;
    }


    /** Resets the statistics. */
    public void clear() {
        controllerUsedStates = 0;
        expandedTransitions = 0;
        controllerUsedTransitions = 0;
        started = 0;
        ended = 0;
        maxMemoryUsed = 0;
    }


    /** Returns a string with the statistic data. */
    public String toString(PrintWriter writer) {
        writer.write("\n\n");
        writer.write(
                "Elapsed in Synthesis: " + (ended - started) + " ms\n" +
                "Elapsed in Transitive Closure: " + accumTransitiveClosure + " ms\n");
        return "";
    }

    public String toString() {
        return "Elapsed in Comp. Synthesis: " + (ended - started) + " ms\n" +
                        "Elapsed in Transitive Closure: " + accumTransitiveClosure + " ms\n";
    }


    /** Returns tab separated values with statistic data (expanded, evaluated, revisited, used, elapsed).*/
    public String toTSV() {
        return controllerUsedStates + "\t" + (ended - started) + "\n";
    }


    /** Returns time in human readable format. */
    private String formatTime(long time) {
        long sec = 1000;
        long min = 60 * sec;
        long hour = 60 * min;
        String result = "";
        String space = "";
        if (time > hour) {
            result += (time / hour) + " h";
            time %= hour;
            space = " ";
        }
        if (time > min) {
            result += space + (time / min) + " min";
            time %= min;
            space = " ";
        }
        if (time > sec) {
            result += space + (time / sec) + " s";
            time %= sec;
        }
        return result;
    }


    /** Returns memory in human readable format. */
    public static String formatMemory(long memory) {
        double kilo = 1024;
        double mega = 1024 * kilo;
        double giga = 1024 * mega;
        String result;
        if (memory > giga)
            result = String.format("%02.2f", memory / giga) + " GB";
        else if (memory > mega)
            result = String.format("%02.2f",memory / mega) + " MB";
        else if (memory > kilo)
            result = String.format("%02.2f",memory / kilo) + " KB";
        else
            result = memory + " Bs";
        return result;
    }

    public void getCompositeStates(CompositeState compositeState) {
        compositeState.compose(new EmptyLTSOuput());
        System.out.print("\n");
        System.out.print("--------");
        System.out.print("Total composition: " + compositeState.getComposition().maxStates + "\n");
    }

}
