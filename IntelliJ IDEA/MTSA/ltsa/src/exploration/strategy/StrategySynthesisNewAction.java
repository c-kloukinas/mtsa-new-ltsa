package exploration.strategy;

import java.util.HashSet;
import java.util.stream.Collectors;

public class StrategySynthesisNewAction extends Strategy
{
    private StrategySynthesis strategySynthesis;
    private StrategyNewAction strategyNewAction;

    //region Constructor
    public StrategySynthesisNewAction(StrategySynthesis strategySynthesis, StrategyNewAction strategyNewAction)
    {
        this.strategySynthesis = strategySynthesis;
        this.strategyNewAction = strategyNewAction;
    }
    //endregion

    //region Overrides
    @Override
    public String chooseNextAction(HashSet<String> availableActions)
    {
        HashSet<String> controllerAvailableActions = this.strategySynthesis.getControllerAvailableActions();

        HashSet<String> controllableAviableActions = controllerAvailableActions.stream().filter(availableActions::contains).collect(Collectors.toCollection(HashSet::new));

        return this.strategyNewAction.chooseNextAction(controllableAviableActions);
    }
    //endregion
}