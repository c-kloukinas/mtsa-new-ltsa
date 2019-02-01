package MTSSynthesis.controller.game.gr.opportunist;
import MTSSynthesis.controller.game.gr.*;
import java.util.*;

public class OpportunistGRGameSolverPessimistic<S> extends OpportunistGRGameSolver<S> {


    public OpportunistGRGameSolverPessimistic(OpportunistGRGame<S> game, List<GRRankSystem<S>> rankSystem) {
        super(game, rankSystem);
    }


    @Override
    protected void addControllableSuccesors(S state, StrategyState<S, Integer> source, int nextMemoryToConsider,
                                            boolean rankMayIncrease, Set<StrategyState<S, Integer>> successors) {

        if(this.getGame().getControllableSuccessors(state).size()<= 0)
            return;

        S minState = getMinimumState(this.getGame().getControllableSuccessors(state), rankMayIncrease, nextMemoryToConsider);

        if(worstGoal.isInfinite(minState))
            return;

        StrategyState<S, Integer> target = new StrategyState<>(minState, nextMemoryToConsider);
        successors.add(target);
    }

    @Override
    public List<String> getOutputSolve(){
        if (!isGameSolved())
            this.solveGame();

        List<String> outputSolve = super.getOutputSolve();
        if(worstGoal.getGoal(this.game.getInitialState()).equals(worstGoal.getInfinityValue().getGoal() -1))
            outputSolve.add("WorstGoal from initial state: Safety");
        else
            outputSolve.add("WorstGoal from initial state: " + worstGoal.getGoal(this.game.getInitialState()));

        return outputSolve;
    }


    //VERSION 16/10 PRIMERO MTSA Y DESPUÉS WORST
    public S getMinimumState(Set<S> states, boolean rankMayIncrease, int nextMemoryToConsider) {
        S minState = states.iterator().next();
        ReachabilityGoal minValue = worstGoal.getInfinityValue();
        int MTSAGoal = getGame().getGoals().size();

        for (S succ : states)
            if (getMTSAGoal(succ) < MTSAGoal) {
                minValue = worstGoal.getValue(succ);
                minState = succ;
                MTSAGoal = getMTSAGoal(succ);
            } else if (MTSAGoal == getMTSAGoal(succ)) {
                if (worstGoal.getGoal(succ) < minValue.getGoal()) {
                    minValue = worstGoal.getValue(succ);
                    minState = succ;
                } else if (worstGoal.getGoal(succ).equals(minValue.getGoal())) {
                    if (worstGoal.getPath(succ) < minValue.getPath()) {
                        minValue = worstGoal.getValue(succ);
                        minState = succ;
                    } else if (worstGoal.getPath(succ).equals(minValue.getPath())) {
                        StrategyState<S, Integer> target = new StrategyState<>(minState, nextMemoryToConsider);
                        if (this.isBetterThan(target, new StrategyState<>(succ, nextMemoryToConsider), rankMayIncrease)) {
                            minState = succ;
                        }
                    }
                }
            }
        return minState;
    }
    public int getMTSAGoal(S state){
        int original = actualGoal;
        int returnGoal = getGame().getGoals().size();
        for(actualGoal = 0; actualGoal < getGame().getGoals().size(); actualGoal++)
            if(isWinningByGoal(state)) {
                returnGoal = actualGoal;
                break;
            }
        actualGoal = original;
        return returnGoal;
    }

}
