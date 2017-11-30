package MTSExploration.Knowledge;

//Copiado de StateEquivalence
public class StatePair {
    private Long worldState;
    private Long knowledgeState;

    //region Constructor
    public StatePair(Long knowledgeState, Long worldState)
    {
        this.worldState = worldState;
        this.knowledgeState = knowledgeState;
    }
    //endregion

    //region Getters
    public Long getWorldState()
    {
        return worldState;
    }
    public Long getKnowledgeState()
    {
        return knowledgeState;
    }
    //endregion

}
