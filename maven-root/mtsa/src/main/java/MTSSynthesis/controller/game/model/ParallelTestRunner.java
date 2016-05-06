package MTSSynthesis.controller.game.model;

import org.junit.runner.JUnitCore;
import org.junit.runner.Result;
import org.junit.runner.notification.Failure;

public class ParallelTestRunner {
    public static void main(String[] args) {
        Result result = JUnitCore.runClasses(RankBasedGameSolverTests.class);
        for (Failure failure : result.getFailures()) {
            System.out.println(failure.toString());
        }
        System.out.println(result.wasSuccessful());
    }
}