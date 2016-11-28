package MTSSynthesis.controller.game.model;

import MTSSynthesis.controller.game.gr.StrategyState;
import ltsa.MultiCore.ComputerOptions;

import java.util.Queue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;


public class RankBasedGameSolverWorker<S, M> implements Runnable {

    private Queue<StrategyState<S, M>> pendingQueue;
    private RankBasedGameSolver<S, M> rankBasedGameSolver;
    private AtomicBoolean waitingElement;
    private AtomicInteger running;
    private final long allowedTimeToRun = ComputerOptions.getInstance().getMinutesTimeOut() * 60000;
    private long startTime;

    public RankBasedGameSolverWorker(Queue<StrategyState<S, M>> q, RankBasedGameSolver<S, M> rb, AtomicInteger r, AtomicBoolean we) {
        pendingQueue = q;
        rankBasedGameSolver = rb;
        running = r;
        waitingElement = we;
        startTime = System.currentTimeMillis();
    }

    public RankBasedGameSolverWorker(Queue<StrategyState<S, M>> pending, RankBasedGameSolver<S, M> smRankBasedGameSolver) {
        pendingQueue = pending;
        rankBasedGameSolver = smRankBasedGameSolver;
    }

    public void run() {

        while (waitingElement.get()) {

            if ((System.currentTimeMillis() - startTime) > allowedTimeToRun) {
                endWorker();
                break;
            }

            if (pendingQueue.isEmpty()) {
                if (running.getAndDecrement() < 2) {
                    endWorker();
                    break;
                }
                try {
                    synchronized (waitingElement) {
                        waitingElement.wait();
                    }

                } catch (InterruptedException e) {
                    throw new RuntimeException("One of the threads was interrupted during the MultiCore ranking calculation.");
                }

                running.getAndIncrement();
            } else {
                consume();
                synchronized (waitingElement) {
                    waitingElement.notifyAll();
                }
            }

        }
        running.getAndDecrement();
    }

    private void endWorker() {
        waitingElement.set(false);
        synchronized (waitingElement) {
            waitingElement.notifyAll();
        }
        synchronized (running) {
            running.notifyAll();
        }
    }


    public void consume() {
        StrategyState<S, M> state;
        state = pendingQueue.poll();

        if (state == null) {
            return;
        }

        rankBasedGameSolver.incrementProcessed();

        //CSPM: >stable(v)
        // The current rank of the state s

        Rank rank = rankBasedGameSolver.getRank(state);

        if (rank.isInfinity()) {
            return;
        }

        // If current rank is already infinity, it obviously should
        // not be increased.


        // What is the best possible ranking that s could have according to
        // it's successors?
        Rank bestRank = rankBasedGameSolver.best(state);

        // The existing ranking is already higher or equal then nothing needs to be
        // done. Go to the next state in the set of pending


        if (bestRank.compareTo(rankBasedGameSolver.getRank(state)) <= 0) {
            return;
        }
        //CSPM: <stable(v)
        // set the new ranking of the state to the computed best value
        // If the new value is infinity it can be set for all rankings.
        //CSPM: parallelLift(v)
        rankBasedGameSolver.updateRank(state, bestRank);

        rankBasedGameSolver.addPredecessorsTo(pendingQueue, state, bestRank);

    }

}