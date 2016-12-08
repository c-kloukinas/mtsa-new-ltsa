package MTSSynthesis.controller.game.model;

import MTSSynthesis.ar.dc.uba.util.ConcurrentSetQueue;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.model.gr.GRGame;
import ltsa.MultiCore.ComputerOptions;
import org.apache.commons.io.FileUtils;
import org.freehep.graphicsbase.util.Assert;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Phaser;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import java.util.logging.Logger;

public abstract class RankBasedGameSolver<S, M> implements GameSolver<S, M> {
    //TODO: remove once MultiCore is ready
    public static String localLogDirectory = "/log/SetAddAll/";

    protected static final long TIME_TO_LOG = 15000;
    private boolean gameSolved;

    protected boolean belongsToInitialStates(StrategyState<S, M> state) {
        return this.getGame().getInitialStates().contains(state);
    }

    protected abstract void addPredecessorsTo(Queue<StrategyState<S, M>> pending, StrategyState<S, M> strategyState, Rank bestRank);

    protected abstract void updateRank(StrategyState<S, M> strategyState, Rank bestRank);

    protected abstract void initialise(Queue<StrategyState<S, M>> pending);

    protected abstract Rank best(StrategyState<S, M> strategyState);

    protected abstract Rank getRank(StrategyState<S, M> strategyState);

    protected abstract Set<S> getGameStates();

    public boolean isGameSolved() {
        return gameSolved;
    }

    //TODO: remove once MultiCore is ready
    // Testing quantity of processed states in MultiCore implementation
    Integer processed = 0;

    public void incrementProcessed() {
        processed++;
    }


    //TODO: remove once MultiCore is ready


    @Override
    public void solveGame() {

        if (this.isGameSolved()) return;


        int nThreads = ComputerOptions.getInstance().getAllowedThreads();


        //TODO: remove once MultiCore is ready
        writeLogToFile(Integer.valueOf(nThreads) + "; ");
        addGameInfoToLog(this.getGame());

        for (S state :
                this.getGame().getStates()) {
            ComputerOptions.getInstance().rankStatesLock.put(state, new ReentrantLock(true));
        }


        long initialTime = System.currentTimeMillis();
        log(processed, initialTime);


        Queue<StrategyState<S, M>> pending = new ConcurrentSetQueue<>();


        this.initialise(pending);
        writeLogToFile(pending.size() + "; ");
//        System.out.println("empiezo a calcular el ranking");
        if (nThreads > 1) {
            parallelRankingSolving(nThreads, pending);
        } else {
            sequentialRankingSolving(pending);
        }
//        System.out.println("termine de calcular el ranking");

        long finalTime = System.currentTimeMillis();

        long totalTime = finalTime - initialTime;

        log(processed, finalTime);

        writeLogToFile(processed + "; " + Long.valueOf(totalTime) + "\n");

    }


    private void parallelRankingSolving(Integer nThreads, Queue<StrategyState<S, M>> pending) {
        // If you would like to use a Future for the sake of cancellability but not provide a usable result,
        // you can declare types of the form Future<?> and return null as a result of the underlying task.
        AtomicInteger running = new AtomicInteger(nThreads);
        Phaser allFinish = new Phaser(1);
        AtomicBoolean waitingElement = new AtomicBoolean(true);

        ExecutorService taskPool = Executors.newFixedThreadPool(nThreads);
        Future[] futureArray = new Future[nThreads];

        System.out.println("Inicio threads");
        for (int i = 0; i < nThreads; i++) {
            futureArray[i] = taskPool.submit(new RankBasedGameSolverWorker<S, M>(pending, this, running, waitingElement, allFinish));
        }


        taskPool.shutdown();
        System.out.println("No mas threads");

        allFinish.arriveAndAwaitAdvance();
        allFinish.forceTermination();
        System.out.println("Continuo ...");
//
//        try {
//            synchronized (running) {
//                System.out.println("Espero");
//                running.wait();
//                allFinish.awaitAdvance(allFinish.arriveAndDeregister());
//                System.out.println("No espero mas");
//            }
//        } catch (InterruptedException e) {
//            e.printStackTrace();
//        }


//        if (running.get() != 0) {
        gameSolved = true;
//        }

        //TODO: change when it timeout or not.

        for (int i = 0; i < nThreads; i++) {
            if (!futureArray[i].isDone()) {
                boolean state = futureArray[i].cancel(true);
                System.out.println(state + " " + i);
//                Assert.assertTrue("Something occur. Cannot cancel thread: " + futureArray[i] + "\n", futureArray[i].cancel(true));
            }
        }

        while (!taskPool.isTerminated()) {
//            System.out.println("Aun no termino ... ");

        }

    }

    private void sequentialRankingSolving(Queue<StrategyState<S, M>> pending) {
        RankBasedGameSolverWorker<S, M> sequentialWorker = new RankBasedGameSolverWorker<S, M>(pending, this);
        while (!pending.isEmpty()) {
            sequentialWorker.consume();
        }
        gameSolved = true;
    }


    private long log(long processed, long time) {
        if ((System.currentTimeMillis() - time) > TIME_TO_LOG) {
            Logger.getAnonymousLogger().log(Level.SEVERE, "processed: [" + processed + "]");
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

    //TODO: remove once MultiCore is ready

    //only works with GR deterministic games ... not working with Knowledge Games
    public String getMaxSuccessors() {

        Integer max = 0;

        Enumeration e = new Vector(this.getGameStates()).elements();
        List<Integer> allStates = new ArrayList<Integer>();

        while (e.hasMoreElements()) {
            int m = this.getGame().getSuccessors((S) e.nextElement()).size();
            allStates.add(m);
            if (m > max)
                max = m;
        }
        Integer popular = getPopularElement(allStates);

        return "(" + max + ", " + popular + ")";
    }

    //TODO: remove once MultiCore is ready
    public void addGameInfoToLog(Game game) {

        int gameSize = this.getGameStates().size();

        //assumptions
        int assumptionSize = 0;
        Assumptions allAssumptions = (((GRGame) game).goal).assumptions;
        int iterateA = allAssumptions.getSize();
        for (int i = 1; i <= iterateA; i++) {
            assumptionSize += allAssumptions.getAssume(i).getStateSet().size();
        }

        //guarantees
        int guaranteeSize = 0;
        Guarantees allGuarantees = (((GRGame) game).goal).guarantees;
        int iterateG = allGuarantees.size();
        for (int i = 1; i <= iterateG; i++) {
            guaranteeSize += allGuarantees.getGuarantee(i).getStateSet().size();
        }

        writeLogToFile(gameSize + "; " + getMaxSuccessors() + "; " + assumptionSize + "; " + guaranteeSize + "; ");

    }

    //TODO: remove once MultiCore is ready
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

    //TODO: remove once MultiCore is ready
    public static void writeLogToFile(String texto) {

        try {
            String mainPath = new File(".").getCanonicalPath();
            String directory = (mainPath + localLogDirectory);
            Date date = new Date();
            String formattedDate = new SimpleDateFormat("yyyyMMdd", Locale.ENGLISH).format(date);
            File f = new File(directory + formattedDate + "_tests_results.csv");
            if (f.isFile()) {
                FileWriter w = new FileWriter(f, true);
                BufferedWriter bw = new BufferedWriter(w);
                PrintWriter wr = new PrintWriter(bw);
                wr.append(texto);
                wr.close();
                bw.close();
            } else {
                FileUtils.forceMkdir(new File(directory));
                f.createNewFile();
                FileWriter w = new FileWriter(f);
                BufferedWriter bw = new BufferedWriter(w);
                PrintWriter wr = new PrintWriter(bw);
                String heading = "FileName; #Workers; #GameStates; Max Avg Successors; #Assumptions; #Guarantees; #initialPending; #ProcessedStates; Time (Milliseconds)\n";
                wr.write(heading);
                wr.append(texto);
                wr.close();
                bw.close();
            }
        } catch (IOException e) {
        }
    }

}