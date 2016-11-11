package MTSSynthesis.controller.game.model;

import MTSSynthesis.controller.game.gr.StrategyState;

import java.util.Queue;
import java.util.concurrent.Phaser;


public class RankBasedGameSolverWorker<S, M> implements Runnable {

    private Queue<StrategyState<S, M>> pendingQueue;
    private RankBasedGameSolver<S, M> rankBasedGameSolver;
    private Boolean waitingElement;
    private Phaser running;

    public RankBasedGameSolverWorker(Queue<StrategyState<S, M>> q, RankBasedGameSolver<S, M> rb, Phaser r, Boolean we) {
        pendingQueue = q;
        rankBasedGameSolver = rb;
        running = r;
        waitingElement = we;
        running.register();

    }

    public RankBasedGameSolverWorker(Queue<StrategyState<S, M>> pending, RankBasedGameSolver<S, M> smRankBasedGameSolver) {
        pendingQueue = pending;
        rankBasedGameSolver = smRankBasedGameSolver;
    }

    public void run() {

        while (waitingElement) {

            if (pendingQueue.isEmpty()) {
                running.arriveAndDeregister();
                try {
                    synchronized (waitingElement) {
                        waitingElement.wait();
                    }

                } catch (InterruptedException e) {
                    throw new RuntimeException("One of the threads was interrupted during the MultiCore ranking calculation.");
                    //I don't want to print anything, I'm doing this on purpose ...
                }
                running.register();
            } else {
                consume();
                synchronized (waitingElement) {
                    waitingElement.notifyAll();
                }
            }
        }
        running.arriveAndDeregister();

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