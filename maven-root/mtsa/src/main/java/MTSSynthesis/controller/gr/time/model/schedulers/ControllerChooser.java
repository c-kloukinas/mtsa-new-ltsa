package MTSSynthesis.controller.gr.time.model.schedulers;

import java.util.Set;

public class ControllerChooser<S,A> extends GenericChooser<S,A,S> {

	final Set<A> controllableActions;

	public ControllerChooser(final Set<A> controllableActions) {
		super();
		this.controllableActions = controllableActions;
	}


	@Override
	protected Set<A> getControllableActions() {
		return controllableActions;
	}

	@Override
	protected S getKey(S s) {
		return s;
	}

}
