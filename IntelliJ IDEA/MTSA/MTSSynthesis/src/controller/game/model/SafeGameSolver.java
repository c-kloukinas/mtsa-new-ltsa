package controller.game.model;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;


public class SafeGameSolver<S, M> implements GameSolver<S,M> {

	private Game<S> game;
	private Set<S> losingStates;
	private boolean gameSolved;

	public void solveGame() {
		// Initialize 
		Queue<S> losing = new LinkedList<S>();

		this.initialise(losing);

		// Handle the pending states
		while (!losing.isEmpty()) {
			S state = losing.poll();

			if (losingStates.contains(state)) {
				break;
			}

			losingStates.add(state);			
			
			Set<S> predecessors = this.game.getPredecessors(state);
			for (S pred : predecessors) {

				if (game.isUncontrollable(pred)) {
					losing.add(state);
				} else {
					boolean atLeastOne = false;
					for (S succ: this.game.getControllableSuccessors(state)) {
						if (!losingStates.contains(succ)) {
							atLeastOne = true;
						}
					}
					if (!atLeastOne) {
						losing.add(state);
					}
				}
			}
		}
		this.gameSolved = true;
	}

	private void initialise(Collection<S> pending) {
		for (S state : this.game.getStates()) {
			if (this.game.getControllableSuccessors(state).isEmpty() &&
					this.game.getUncontrollableSuccessors(state).isEmpty()) {
				pending.add(state);	
			}
		}
	}

	public Set<S> getWinningStates() {
		Set<S> winning = new HashSet<S>();
		if (!gameSolved) {
			this.solveGame();
		}
		for (S state : this.game.getStates()) {
			if (!this.losingStates.contains(state)) {
				winning.add(state);
			}
		}
		return winning;
	}

	public boolean isWinning(S state) {
		if (!gameSolved) {
			this.solveGame();
		}
		return !this.losingStates.contains(state);
	}

	public Strategy<S, M> buildStrategy() {
		Strategy<S, M> result = new Strategy<S, M>();

		Set<S> winningStates = this.getWinningStates();
		for (S state : winningStates) {
			Set<S> successors = new HashSet<S>();
				if (this.game.isUncontrollable(state)) {
					for (S succ : this.game.getUncontrollableSuccessors(state)) {
						assert !this.losingStates.contains(succ);
						successors.add(succ);
					}
					for (S succ : this.game.getControllableSuccessors(state)) {
						if (!this.losingStates.contains(succ)) {
							successors.add(succ);
						}
					}
				} else { // Controllable State
					boolean atLeastOne = false;
					for (S succ : this.game.getControllableSuccessors(state)) {
						if (!this.losingStates.contains(succ)) {
							successors.add(succ);
							atLeastOne = true;
						}
					}
					assert atLeastOne;
				}
		}
		return result;
	}

}
