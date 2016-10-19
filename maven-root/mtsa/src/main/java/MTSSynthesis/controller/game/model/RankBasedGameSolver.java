package MTSSynthesis.controller.game.model;

import MTSSynthesis.controller.game.gr.StrategyState;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import ltsa.ui.ComputerOptions;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import static java.util.concurrent.Executors.newFixedThreadPool;

public abstract class RankBasedGameSolver<S, M> implements GameSolver<S, M> {
    protected static final long TIME_TO_LOG = 15000;
    private boolean gameSolved;

    protected abstract void addPredecessorsTo(Queue<StrategyState<S, M>> pending, StrategyState<S, M> strategyState, Rank bestRank);

    protected abstract void updateRank(StrategyState<S, M> strategyState, Rank bestRank);

    protected abstract void initialise(Queue<StrategyState<S, M>> pending);

    protected abstract Rank best(StrategyState<S, M> strategyState);

    protected abstract Rank getRank(StrategyState<S, M> strategyState);

    protected abstract Set<S> getGameStates();

    public boolean isGameSolved() {
        return gameSolved;
    }

    long processed = 0;
    long valorDesactualizado = 0;

    public synchronized void incrementProcessed() {
        processed++;
    }

    public synchronized void incrementValorDesactualizado() {
        valorDesactualizado++;
    }

    ConcurrentHashMap<S, Rank> syncStateInEvaluation = new ConcurrentHashMap<>();

    public synchronized boolean addInUseState(S s, Rank r) {
        if ((syncStateInEvaluation.get(s) == null)) {
            //la key no existe o bien el nuevo thread tiene un ranking menor a otro thread que esta ejecutando
            syncStateInEvaluation.put(s, r);
            return true;
        } else if (((syncStateInEvaluation.get(s)).compareTo(r)) == -1) {
            syncStateInEvaluation.put(s, r);
            incrementValorDesactualizado();
            return true;
        }

        return false;
    }

    public synchronized void removeState(S s) {
        syncStateInEvaluation.remove(s);
    }

    @Override
    public void solveGame() {
        if (this.isGameSolved()) return;
        Game<S> game = this.getGame();

        int gameSize = this.getGameStates().size();


        int nThreads = ComputerOptions.getInstance().getAllowedThreads();

        escribirLogArchivo(Integer.valueOf(nThreads) + ";" + Integer.valueOf(gameSize) + ";" + getMaxAvgSuccessors() + ";" /*+ "{**" + getGame() + "**};"*/);


        long initialTime = System.currentTimeMillis();
        log(processed, initialTime);

        if (nThreads > 1) {
            parallelRankingSolving(nThreads);
        } else {
            sequentialRankingSolving();
        }

        long finalTime = System.currentTimeMillis();

        long totalTime = finalTime - initialTime;

        log(processed, finalTime);

        escribirLogArchivo(processed + ";" + Long.valueOf(totalTime) + "; valorDesactualizado:" + valorDesactualizado);


        this.gameSolved = true;
    }


    private void parallelRankingSolving(Integer nThreads) {

        // If you would like to use a Future for the sake of cancellability but not provide a usable result,
        // you can declare types of the form Future<?> and return null as a result of the underlying task.

        ConcurrentLinkedQueue<StrategyState<S, M>> pending = new ConcurrentLinkedQueue<StrategyState<S, M>>();
        this.initialise(pending);
        escribirLogArchivo(pending.size() + "; [");

        ExecutorService threadPool = newFixedThreadPool(nThreads);

        for (int i = 1; i <= nThreads; i++) {
            threadPool.execute(new Thread(new RankBasedGameSolverWorker<S, M>(pending, this)));
        }
        threadPool.shutdown();

        while (!threadPool.isTerminated()) {

        }
        escribirLogArchivo("]; ");


    }

    private void sequentialRankingSolving() {


        Queue<StrategyState<S, M>> pending = new LinkedList<StrategyState<S, M>>();

        this.initialise(pending);
        escribirLogArchivo(pending.size() + "; [");

        Thread seq = new Thread(new RankBasedGameSolverWorker<S, M>(pending, this));
        seq.start();


        while (seq.isAlive()) {

        }
        escribirLogArchivo("]; ");

    }


    private long log(long processed, long time) {
        if ((System.currentTimeMillis() - time) > TIME_TO_LOG) {
            Logger.getAnonymousLogger().log(Level.SEVERE, "procesados: [" + processed + "]");
            time = System.currentTimeMillis();
        }
        return time;
    }

    /* (non-Javadoc)
     * @see controller.GameSolver#getWinningStates()
     */
    public Set<S> getWinningStates() {
        Set<S> winning = new HashSet<S>();
        if (!isGameSolved()) {
            this.solveGame();
        }
        for (S state : this.getGameStates()) {
            if (isWinning(state)) {
                winning.add(state);
            }
        }
        return winning;

    }

    public Pair<Integer, Integer> getMaxAvgSuccessors() {

        Integer max = 0;

        Enumeration e = new Vector(this.getGameStates()).elements();
        List<Integer> allStates = new ArrayList<Integer>();

        while (e.hasMoreElements()) {
            int m = this.getGame().getSuccessors((S) e.nextElement()).size();
            allStates.add(m);
            if (m > max)
                max = m;
        }

        Integer avg = getPopularElement(allStates);

        return new Pair(max, avg);
    }

    public int getPopularElement(List<Integer> analyze) {
        int count = 1, tempCount;
        int popular = analyze.get(0);
        int temp;
        for (int i = 0; i < (analyze.size() - 1); i++) {
            temp = analyze.get(i);
            tempCount = 0;
            for (int j = 1; j < analyze.size(); j++) {
                if (temp == analyze.get(j))
                    tempCount++;
            }
            if (tempCount > count) {
                popular = temp;
                count = tempCount;
            }
        }
        return popular;
    }


    public static void escribirLogArchivo(String texto) {

        Date date = new Date();
        String formattedDate = new SimpleDateFormat("yyyyMMdd", Locale.ENGLISH).format(date);
        File f = new File("/home/princesamee/Documents/Facultad/MTSA_Pruebas/" + formattedDate + "_resultados_pruebas.csv");
        try {
            if (f.isFile()) {
                FileWriter w = new FileWriter(f, true);
                BufferedWriter bw = new BufferedWriter(w);
                PrintWriter wr = new PrintWriter(bw);
                wr.append(texto);
                wr.close();
                bw.close();
            } else {
                f.createNewFile();
                FileWriter w = new FileWriter(f);
                BufferedWriter bw = new BufferedWriter(w);
                PrintWriter wr = new PrintWriter(bw);
                String heading = "#Threads; #estadosJuego; Sucesores(max, avg); initialPending; EstadosEnOrdenProcesados; #estadosProcesados; tiempo (Milisegundos)\n";
                wr.write(heading);
                wr.append(texto);
                wr.close();
                bw.close();
            }
        } catch (IOException e) {
        }
    }

    public static void writeLogToFile(String text) throws IOException {
        Logger log = Logger.getLogger("WriteToFile");

        Date date = new Date();
        String formattedDate = new SimpleDateFormat("yyyyMMdd", Locale.ENGLISH).format(date);
        String path = "/target/tests-output";
        String origin = new File(".").getCanonicalPath();
        FileHandler fileHandler = new FileHandler(origin + path + formattedDate + ".log");

        log.addHandler(fileHandler);

        SimpleFormatter formatter = new SimpleFormatter();
        fileHandler.setFormatter(formatter);

        log.info(text);

    }
}