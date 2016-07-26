package MTSSynthesis.controller.game.model;

import java.io.*;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;

import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.model.gr.GRGoal;
import ltsa.ui.MTSASettings;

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

    protected void gameSolved() {
        this.gameSolved = true;
    }

    @Override
    public void solveGame() {


        if (this.isGameSolved()) return;

        int gameSize = this.getGameStates().size();
        //solo con fines de analisis del algoritmo
        Enumeration e = new Vector(this.getGameStates()).elements();
        int maxSuccessors = 0;
        while (e.hasMoreElements()) {
            int m = this.getGame().getSuccessors((S) e.nextElement()).size();

            if (m > maxSuccessors)
                maxSuccessors = m;
        }
//TODO intermediate fix until I use the HPWindow threadCount variable
        int nThreads = MTSASettings.getInstance().threadCountGameSolver;
        long initialTime = System.currentTimeMillis();

        //  for 0 .. nthreads
        // for  nthreads 0.. 3 promedio
        if (nThreads > 0) parallelRankingSolving(nThreads);
        else this.sequentialRankingSolving();

        this.gameSolved = true;
        //TODO averiguar si hay mejor manera de logear tiempos
        long finalTime = System.currentTimeMillis();
        long time = finalTime - initialTime;
        //threads, tamañoJuego, maxSuccessors, tiempo
        String textOut = Integer.valueOf(nThreads) + "," + Integer.valueOf(gameSize) + "," + Integer.valueOf(maxSuccessors) + "," + Long.valueOf(time) + "\n";
        escribirLogArchivo(textOut);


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
                String heading = "#Threads, #estadosJuego, #maxSucesors, tiempo (Milisegundos)\n";
                wr.write(heading);
                wr.append(texto);
                wr.close();
                bw.close();
            }
        } catch (IOException e) {
        }
    }


    private void parallelRankingSolving(Integer nThreads) {

        // If you would like to use a Future for the sake of cancellability but not provide a usable result,
        // you can declare types of the form Future<?> and return null as a result of the underlying task.

        ConcurrentLinkedQueue<StrategyState<S, M>> pending = new ConcurrentLinkedQueue<>();
        this.initialise(pending);


        ExecutorService threadPool = newFixedThreadPool(nThreads);

        //  out.println("Creando threads consumidores: " + nThreads.toString());

        for (int i = 1; i <= nThreads; i++) {
            threadPool.execute(new Thread(new Consumer(pending, this)));
        }
        threadPool.shutdown();

        while (!threadPool.isTerminated()) {
            //System.out.println("Esto sigue corriendo"+pending.size());
        }


    }

    private void sequentialRankingSolving() {


        Queue<StrategyState<S, M>> pending = new LinkedList<StrategyState<S, M>>();

        System.out.println("Logging interval: " + TIME_TO_LOG / 1000 + " seconds.");

        this.initialise(pending);
        long processed = 0;
        long time = System.currentTimeMillis();
        // Handle the pending states
        while (!pending.isEmpty()) {

            StrategyState<S, M> state = pending.poll();

            // The current rank of the state s
            Rank rank = this.getRank(state);

            // If current rank is already infinity, it obviously should
            // not be increased.
            if (rank.isInfinity()) {
                continue;
            }

            // What is the best possible ranking that s could have according to
            // it's successors?
            Rank bestRank = this.best(state);

            // The existing ranking is already higher or equal then nothing needs to be
            // done. Go to the next state in the set of pending
            if (bestRank.compareTo(rank) <= 0) {
                continue;
            }

            // set the new ranking of the state to the computed best value
            // If the new value is infinity it can be set for all rankings.
            this.updateRank(state, bestRank);

            this.addPredecessorsTo(pending, state, bestRank);

            processed++;
            time = log(processed, time);
        }

    }

    private long log(long processed, long time) {
        if ((System.currentTimeMillis() - time) > TIME_TO_LOG) {
            System.out.println("[" + processed + "]");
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
}