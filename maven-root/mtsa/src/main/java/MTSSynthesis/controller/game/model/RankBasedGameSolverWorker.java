package MTSSynthesis.controller.game.model;

import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.gr.basics.Test;
import ltsa.MultiCore.ComputerOptions;
import org.junit.Assert;

import java.nio.channels.InterruptedByTimeoutException;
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
    private final long allowedTimeToRun = 10;
//    private final long allowedTimeToRun = ComputerOptions.getInstance().getMinutesTimeOut() * 60000;
    private long startTime;

    public RankBasedGameSolverWorker(Queue<StrategyState<S, M>> q, RankBasedGameSolver<S, M> rb, AtomicInteger r, AtomicBoolean we, Phaser af) {
        pendingQueue = q;
        rankBasedGameSolver = rb;
        running = r;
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
        System.out.println("Inicio consumidor");

        while (waitingElement.get()) {
//            System.out.println(waitingElement.get());
            synchronized (pendingQueue) {
                long time = (System.currentTimeMillis() - startTime);
                if (time > allowedTimeToRun) {
                    System.out.println("Me dio timeout");
//                    endWorker();
                    break;
                }
            }

            if (pendingQueue.isEmpty()) {
//                System.out.println("La cola esta vacia");
                synchronized (pendingQueue) {
                    if (running.decrementAndGet() < 1) {
//                    System.out.println("Mando a terminar a todos cola vacia y ultimo en correr");
//                        running.incrementAndGet();
                        endWorker();
                        break;
                    }
                }
//                System.out.println(running.get());
                try {
                    synchronized (waitingElement) {
                        System.out.println("me duermo a esperar cola");
                        waitingElement.wait();
                        System.out.println("me despertaron de esperar cola");
                    }

                } catch (InterruptedException e) {
                    throw new RuntimeException("One of the threads was interrupted during the MultiCore ranking calculation.");
                }
                running.getAndIncrement();
//                System.out.println("Running: "+ running.get());
//                System.out.println("All finish: "+ allFinish.get());
            } else {
                System.out.println("Consumo siguiente elemento");
                consume();
                System.out.println("Termine de consumir");
                synchronized (waitingElement) {
                    waitingElement.notifyAll();
                }
//                System.out.println("Running: "+ running.get());
//                System.out.println("All finish: "+ allFinish.get());
            }

        }

        int a = allFinish.arriveAndDeregister();
        if (running.decrementAndGet() < 1) {
            System.out.println("Pase por cerrar a mis hermanos");
            System.out.println("Running: " + running.get());
            System.out.println("All finish: " + allFinish.getRegisteredParties());
            synchronized (waitingElement) {
                waitingElement.notifyAll();
            }
            if ( allFinish.getUnarrivedParties() == 1) {
                System.out.println("Pase por cerrar al padre : "+a);
                synchronized (running) {
                    running.notifyAll();
                }
            }
        }
    }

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

        rankBasedGameSolver.incrementProcessed();

        //CSPM: >stable(v)
        // The current rank of the state s

        Rank rank = rankBasedGameSolver.getRank(state);

        if (rank.isInfinity()) {
            if (rankBasedGameSolver.belongsToInitialStates(state)) {
//                System.out.println("Incial es infinito");
                this.endWorker();
            }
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