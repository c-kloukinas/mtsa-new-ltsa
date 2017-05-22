package MTSSynthesis.controller.game.model;

import MTSSynthesis.controller.game.gr.StrategyState;
import ltsa.MultiCore.ComputerOptions;

import java.nio.file.FileSystemNotFoundException;
import java.util.Queue;
import java.util.concurrent.Phaser;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;


public class RankBasedGameSolverWorker<S, M> implements Runnable {

    private Queue<StrategyState<S, M>> pendingQueue;
    private RankBasedGameSolver<S, M> rankBasedGameSolver;
    private AtomicBoolean waitingElement;
    private AtomicInteger running;
    private Phaser allFinish;
    //        private final long allowedTimeToRun = 10;
    private final long allowedTimeToRun = ComputerOptions.getInstance().getMinutesTimeOut() * 60000;
    private long startTime;


    public RankBasedGameSolverWorker(Queue<StrategyState<S, M>> q, RankBasedGameSolver<S, M> rb, AtomicInteger r, AtomicBoolean we, Phaser af) {
        pendingQueue = q;
        rankBasedGameSolver = rb;
//        running = r;
        allFinish = af;
        allFinish.register();
        waitingElement = we;
        startTime = System.currentTimeMillis();
    }

    public RankBasedGameSolverWorker(Queue<StrategyState<S, M>> pending, RankBasedGameSolver<S, M> smRankBasedGameSolver) {
        pendingQueue = pending;
        rankBasedGameSolver = smRankBasedGameSolver;
    }

    public void run() {

        while (waitingElement.get()) {
            synchronized (pendingQueue) {
                long time = (System.currentTimeMillis() - startTime);
                if (time > allowedTimeToRun) {
                    System.out.println("Me dio timeout");
                    break;
                }
            }

            if (pendingQueue.isEmpty()) {
//                running.decrementAndGet();
                allFinish.arriveAndDeregister();
                try {
                    synchronized (waitingElement) {
                        waitingElement.wait();
                    }

                } catch (InterruptedException e) {
                    return;
                }
//                running.getAndIncrement();
                allFinish.register();
            } else {
                consume();
                synchronized (waitingElement) {
                    waitingElement.notifyAll();
                }
            }

        }
        allFinish.arriveAndDeregister();

    }

    //use to force thread finalization, cut run
    private void endWorker() {
        synchronized (waitingElement) {
            waitingElement.set(false);
            waitingElement.notifyAll();
        }
    }


    public void consume() {
        StrategyState<S, M> state;
//        System.out.println("Voy a consumir");

        state = pendingQueue.poll();

//        System.out.println("Voy a consumir:"+ state);

        if (state == null) {
//            System.out.println("State es Null, la cola esta vacia");
            return;
        }


        //rankBasedGameSolver.pollElements.add(state.getState()); //se hace con una cola concurrente, asi que no hay drama agregar todos a la vez

//        rankBasedGameSolver.processed.getAndIncrement();
        //CSPM: >stable(v)
        // The current rank of the state s

        Rank rank = rankBasedGameSolver.getRank(state);

        if (rank.isInfinity()) {
//            if (rankBasedGameSolver.belongsToInitialStates(state)) {
//                System.out.println("Incial es infinito");
//                this.endWorker();
//            }
//            System.out.println("El estado es infinito");
            return;
        }

        // If current rank is already infinity, it obviously should
        // not be increased.


        // What is the best possible ranking that s could have according to
        // it's successors?
//        System.out.println("Calculando best rank para: "+ state);
        Rank bestRank = rankBasedGameSolver.best(state);

        // The existing ranking is already higher or equal then nothing needs to be
        // done. Go to the next state in the set of pending


        if (bestRank.compareTo(rankBasedGameSolver.getRank(state)) <= 0) {
//            System.out.println("El estado ya tiene un valor mayor, llegue tarde: "+ state);
            return;
        }
        //CSPM: <stable(v)
        // set the new ranking of the state to the computed best value
        // If the new value is infinity it can be set for all rankings.
        //CSPM: parallelLift(v)
        rankBasedGameSolver.updateRank(state, bestRank);
//        System.out.println("Actualice ranking, agrego predecesores a la cola");
        rankBasedGameSolver.addPredecessorsTo(pendingQueue, state, bestRank);
//        System.out.println("Termine de agregar elementos a la cola");

    }

}