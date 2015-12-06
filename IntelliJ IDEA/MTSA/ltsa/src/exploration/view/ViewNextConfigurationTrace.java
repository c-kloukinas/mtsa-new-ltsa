package exploration.view;

public class ViewNextConfigurationTrace extends ViewNextConfiguration
{
    private int next;
    private String[] trace;

    //region Constructor
    public ViewNextConfigurationTrace(String[] trace)
    {
        super();
        this.next = 0;
        this.trace = trace;
    }
    //endregion

    //region Overrides
    @Override
    public String nextAction()
    {
        return this.trace[this.next];
    }

    @Override
    public void advance()
    {
        this.next++;
        if (this.next == trace.length)
            this.next = 0;
    }
    //endregion
}
