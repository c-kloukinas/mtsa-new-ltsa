package MTSSynthesis.controller.game.model;

import java.util.Set;

/**
 * 
 * @author srdipi
 *
 * @param <S> states in the original game
 * @param <M> is the memory structure required to solve the game 
 */
public interface GameSolver<S, M> {

	void solveGame();
	Set<S> getWinningStates();
	boolean isWinning(S state);
	Strategy<S,M> buildStrategy();
	Game<S> getGame();
	
}