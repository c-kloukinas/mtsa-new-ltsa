package MTSSynthesis.controller.game.model;

import MTSSynthesis.controller.game.gr.StrategyState;
import com.google.common.util.concurrent.Atomics;

import java.util.Queue;


public class RankBasedGameSolverWorker<S, M> implements Runnable {

    private Queue<StrategyState<S, M>> pendingQueue;
    private RankBasedGameSolver<S, M> rankBasedGameSolver;
    // private Boolean running;

    public RankBasedGameSolverWorker(Queue<StrategyState<S, M>> q, RankBasedGameSolver<S, M> rb) {
        pendingQueue = q;
        rankBasedGameSolver = rb;
    }

    public void run() {
        while (!pendingQueue.isEmpty())
            consume();
        stopRun();
    }

    void consume()
    {
        StrategyState<S, M> state;
        state = pendingQueue.poll();
        if (state == null) {
            return;
        }
        rankBasedGameSolver.incrementProcessed();
        RankBasedGameSolver.escribirLogArchivo(String.valueOf(state)+ ",");

        //CSPM: >stable(v)
        // The current rank of the state s
        Rank rank = rankBasedGameSolver.getRank(state);

        // If current rank is already infinity, it obviously should
        // not be increased.

        //no me hace falta sincronizar de nuevo aca porque
        // si es infinito, va a seguir siendo inf
        if (rank.isInfinity()) {
            return;
        }

        // What is the best possible ranking that s could have according to
        // it's successors?
        Rank bestRank = rankBasedGameSolver.best(state);

        // The existing ranking is already higher or equal then nothing needs to be
        // done. Go to the next state in the set of pending

        synchronized (state){
            if (bestRank.compareTo(rankBasedGameSolver.getRank(state)) <= 0) {
                return;
            }
        }
        //CSPM: <stable(v)
        // set the new ranking of the state to the computed best value
        // If the new value is infinity it can be set for all rankings.
        //CSPM: parallelLift(v)
        rankBasedGameSolver.updateRank(state, bestRank);

        rankBasedGameSolver.addPredecessorsTo(pendingQueue, state, bestRank);
    }

    private void stopRun() {
        if (Thread.currentThread().getState() == Thread.State.WAITING) {
            Thread.currentThread().interrupt();
        }
    }
}