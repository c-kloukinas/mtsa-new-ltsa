package MTSSynthesis.controller.game.model;

import MTSSynthesis.controller.game.gr.StrategyState;
import ltsa.ui.ComputerOptions;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.logging.Level;
import java.util.logging.Logger;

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

    public long processed = 0;

    @Override
    public void solveGame() {
        if (this.isGameSolved()) return;
        Game<S> game = this.getGame();

        int gameSize = this.getGameStates().size();

        int nThreads = ComputerOptions.getInstance().getAllowedThreads();
        int iterate = 0;
        long averageVar = 3;
        long initialTime = System.currentTimeMillis();
        log(processed,initialTime);
       // while (iterate < averageVar) {
            //System.gc();
           // iterate++;
            // for  nthreads 0.. 3 promedio
            if (nThreads > 1) {
                parallelRankingSolving(nThreads);
            } else {
                sequentialRankingSolving();
            }
       // }
        long finalTime = System.currentTimeMillis();

        long totalTime = finalTime - initialTime;
       // long average = (totalTime / averageVar);
      //  log(processed, average);
        log(processed,finalTime);
        //threads, gameSize, duration
        String textOut = Integer.valueOf(nThreads) + "," + Integer.valueOf(gameSize) + "," + Long.valueOf(finalTime) + "\n";
        escribirLogArchivo(textOut);
       // log(gameSize, average);

        this.gameSolved = true;
    }


    private void parallelRankingSolving(Integer nThreads) {

        // If you would like to use a Future for the sake of cancellability but not provide a usable result,
        // you can declare types of the form Future<?> and return null as a result of the underlying task.

        ConcurrentLinkedQueue<StrategyState<S, M>> pending = new ConcurrentLinkedQueue<StrategyState<S, M>>();
        this.initialise(pending);

        ExecutorService threadPool = newFixedThreadPool(nThreads);

        for (int i = 1; i <= nThreads; i++) {
            threadPool.execute(new Thread(new RankBasedGameSolverWorker<S, M>(pending, this)));
        }
        threadPool.shutdown();

        while (!threadPool.isTerminated()) {

        }


    }

    private void sequentialRankingSolving() {


        Queue<StrategyState<S, M>> pending = new LinkedList<StrategyState<S, M>>();

        this.initialise(pending);

        Thread seq = new Thread(new RankBasedGameSolverWorker<S, M>(pending, this));
        seq.start();


        while (seq.isAlive()) {

        }

    }


    private long log(long processed, long time) {
        if ((System.currentTimeMillis() - time) > TIME_TO_LOG) {
            Logger.getAnonymousLogger().log(Level.INFO, "[" + processed + "]");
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


    void escribirLogArchivo(String texto) {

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
                String heading = "#Threads, #estadosJuego, tiempo (Milisegundos)\n";
                wr.write(heading);
                wr.append(texto);
                wr.close();
                bw.close();
            }
        } catch (IOException e) {
        }
    }
}