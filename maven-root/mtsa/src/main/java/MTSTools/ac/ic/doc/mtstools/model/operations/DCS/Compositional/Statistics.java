package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;

import java.io.*;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Vector;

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
    private ArrayList<Pair<Integer,Pair<String,String>>> compositionGraph = new ArrayList<>();

    private final Vector<Iteration> iterations_history = new Vector<>();
    private Iteration current_iteration = null;
    public static String graphFile = null;
    public static String csvFile = null;

    public void registerControlablePathStates(int controlablePathStates) {
        current_iteration.controlablePathStates = controlablePathStates;
    }

    public void registerCountTransitions(int countTransitions) {
        current_iteration.countTransitions = countTransitions;
    }

    public void registerControllablePathms(long duration) {
        current_iteration.controllablePathms = duration;
    }

    public void registerFindPathMS(long duration) {
        current_iteration.findPathMS = duration;
    }

    public void registerMinimizedStates(int nStates) {
        current_iteration.minimizedStates = nStates;
    }

    public void registerComposition(CompositeState composedSubSys,Integer iteration) {
        for (CompactState machine : composedSubSys.machines) {
            compositionGraph.add(new Pair<>(iteration,new Pair<>(machine.getName(),composedSubSys.composition.name)));
        }
    }

    public void registerHeuristicRunningMS(long duration) {
        current_iteration.heuristicRunningTimeMS = duration;
    }


    class Iteration {
        public long iteration = -1;
        public Vector<Integer> machineStates = new Vector<>();
        public long compositionStates = -1;
        public long localControllerStates = -1;
        public int controlablePathStates = -1;
        public int countTransitions = -1;
        public long controllablePathms = -1;
        public long findPathMS = -1;
        public int minimizedStates = -1;
        public long totalTimeMS = -1;
        public long heuristicRunningTimeMS;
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
        current_iteration.totalTimeMS = ended-started;
        iterations_history.add(current_iteration);
        current_iteration = null;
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

    public void startNewIteration(long k) {
        if (current_iteration == null) {
            current_iteration = new Iteration();
            current_iteration.iteration = k;
            return;
        }
        iterations_history.add(current_iteration);
        current_iteration = new Iteration();
        current_iteration.iteration = k;
    }

    public void registerMachineStates(int machineStates) {
        current_iteration.machineStates.add(machineStates);
    }

    public void registerCompositionStates(long compositionStates) {
        current_iteration.compositionStates = compositionStates;
    }

    public void registerLocalControllerStates(long localControllerStates) {
        current_iteration.localControllerStates = localControllerStates;
    }

    public void saveGraph() {
        if (graphFile == null) {
            return;
        }
        try (OutputStream outputStream = new BufferedOutputStream(new FileOutputStream(graphFile)); Writer writer = new PrintWriter(outputStream)) {
            writer.write('[');
            for (Pair<Integer, Pair<String, String>> line : compositionGraph) {
                writer.write('(');
                writer.write(line.getFirst().toString());
                writer.write(",(\"");
                writer.write(line.getSecond().getFirst());
                writer.write("\",\"");
                writer.write(line.getSecond().getSecond());
                writer.write("\")),");

            }
            writer.write(']');
            //writer.write(compositionGraph.toString());
//            writer.write('\n');
//            writer.write('{');
//            for (Map.Entry<Integer, String> entry : compositionGraphLabels.entrySet()) {
//                writer.write('"');
//                writer.write(entry.getKey().toString());
//                writer.write("\":\"");
//                String val = entry.getValue();
//                if (val != null) {
//                    writer.write(val);
//                } else {
//                    writer.write("null");
//                }
//                writer.write("\",");
//            }
//            writer.write('}');
            writer.flush();
        } catch (IOException e) {
            System.err.println("Could not save graph");
        }
    }

    public void saveCSV() {
        if (csvFile == null) {
            return;
        }
        try (OutputStream outputStream = new BufferedOutputStream(new FileOutputStream(csvFile)); Writer writer = new PrintWriter(outputStream)) {
            writer.write(this.toCSV());
        } catch (IOException e) {
            System.err.println("Could not save csv");
        }
    }

    private String toCSV() {

        StringBuilder sb = new StringBuilder();
        Class<?> clazz = Iteration.class;
        Field[] fields = clazz.getDeclaredFields();
        fields = java.util.Arrays.stream(fields)
                .filter(f -> !f.getName().startsWith("this$"))
                .toArray(Field[]::new);


        // Write headline
        for (int i = 0; i < fields.length; i++) {
            sb.append(fields[i].getName());
            if (i < fields.length - 1) sb.append(";");
        }
        sb.append("\n");
        if (iterations_history.isEmpty()) return sb.toString(); // If empty return empty csv

        //  Write Values
        for (Object obj : iterations_history) {
            for (int i = 0; i < fields.length; i++) {
                fields[i].setAccessible(true); // Allow access to private fields
                try {
                    sb.append(fields[i].get(obj));
                } catch (IllegalAccessException ignored) {
                }
                if (i < fields.length - 1) sb.append(";");
            }
            sb.append("\n");
        }

        return sb.toString();
    }


}
