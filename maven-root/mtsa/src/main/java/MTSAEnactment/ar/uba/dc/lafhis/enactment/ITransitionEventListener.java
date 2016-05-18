package MTSAEnactment.ar.uba.dc.lafhis.enactment;

public interface ITransitionEventListener<Action> {
	void handleTransitionEvent(TransitionEvent<Action> transitionEvent) throws Exception ;
}
