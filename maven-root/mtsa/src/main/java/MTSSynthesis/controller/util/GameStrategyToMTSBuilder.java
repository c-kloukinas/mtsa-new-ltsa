package MTSSynthesis.controller.util;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.PrintStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Vector;

import MTSSynthesis.controller.model.Strategy;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSSynthesis.controller.gr.StrategyState;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.lts.*;
import ltsa.ui.EnvConfiguration;

//TODO: Change to GameStrategyToLTSBuilder
public class GameStrategyToMTSBuilder {
	private static final String WORSE_PREFIX = "#w#_";
	private static GameStrategyToMTSBuilder instance = new GameStrategyToMTSBuilder();
	public static GameStrategyToMTSBuilder getInstance() { return instance; }
	private GameStrategyToMTSBuilder() {}
	
	
	public <State, Action> MTS<StrategyState<State, Integer>, Action> buildMTSFrom(MTS<State, Action> mts, 
			Strategy<State, Integer> strategy
			//please remove!!!
			, Set<Pair<StrategyState<State, Integer>, StrategyState<State, Integer>>> worseRank
			) {
		return buildMTSFrom(mts, strategy, worseRank,0);
	}
	
	public <State, Action> MTS<StrategyState<State, Integer>, Action> buildMTSFrom(MTS<State, Action> mts, 
			Strategy<State, Integer> strategy 
			//please remove!!!
			, Set<Pair<StrategyState<State, Integer>, StrategyState<State, Integer>>> worseRank, Integer maxLazyness
			) {
		
		StrategyState<State, Integer> initialState = new StrategyState<>(mts.getInitialState(), 1, maxLazyness);
		MTS<StrategyState<State, Integer>, Action> result = new MTSImpl<>(initialState);
		result.addStates(strategy.getStates());
		result.addActions(mts.getActions());

        MTSImpl<State, Action> subgraphMTS = new MTSImpl<>(mts.getInitialState());
        subgraphMTS.addActions(mts.getActions());

        for (StrategyState<State, Integer> strategyState : strategy.getStates()) {
            State from = strategyState.getState();
			for (Pair<Action, State> transition : mts.getTransitions(from, TransitionType.REQUIRED)) {
	
				State to = transition.getSecond();

				StrategyState<State, Integer> rankedState = this.getRankedState(to, strategy.getSuccessors(strategyState));
				if (rankedState!=null) {
					if (!result.getStates().contains(rankedState)) {
						throw new RuntimeException("The strategy built has dead end states. \n State "+ rankedState + " is a deadlock state." );
					}

					if (worseRank.contains(Pair.create(strategyState, rankedState))) {
						@SuppressWarnings("unchecked")
						Action concat = (Action)WORSE_PREFIX.concat(transition.getFirst().toString());
						result.addAction(concat);
						result.addRequired(strategyState, concat, rankedState);
					} else {
						result.addRequired(strategyState, transition.getFirst(), rankedState);
					}
                    subgraphMTS.addState(from);
                    subgraphMTS.addState(to);
                    subgraphMTS.addRequired(from, transition.getFirst(), to);
				}
			}
		}

        //output the subgraph to a file for feature calculation
        outputSubgraph(subgraphMTS);

        result.removeUnreachableStates();
	
		return result;
	}

    private <Action, State> void outputSubgraph(MTSImpl<State, Action> subgraphMTS) {
        String openFileName = EnvConfiguration.getInstance().getOpenFileName().split("\\.")[0];
		if (openFileName.equals("*")) openFileName = "default";
        String outputFileName = openFileName + "_subgraph.fsp";

        try (FileWriter writer = new FileWriter(outputFileName)) {
            writer.write(subgraphMTS.toFSP());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public <State> StrategyState<State, Integer> getRankedState(State state, Set<StrategyState<State, Integer>> successors) {
		for (StrategyState<State, Integer> strategyState : successors) {
			if (strategyState.getState().equals(state)) {
				return strategyState;
			}
		}
		return null;
	}
}
