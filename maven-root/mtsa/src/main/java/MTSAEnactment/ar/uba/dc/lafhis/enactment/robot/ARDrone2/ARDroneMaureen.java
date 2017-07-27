package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.ARDrone2;

import MTSAEnactment.ar.uba.dc.lafhis.enactment.TransitionEvent;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.RobotAdapter;
public class ARDroneMaureen<State, Action> extends RobotAdapter<State, Action> {

	ARDroneTransitionHandler drone;

	
	protected Action takeoff;
	protected Action land;
	protected Action blink;
	protected Action move;
	
	
    public ARDroneMaureen(String name, Action success, Action failure, Action lost, Action takeoff, Action land, Action blink, Action move) {
        super(name, success, failure, lost);
        this.takeoff		= takeoff;
        this.land			= land;
        this.blink 			= blink;
        this.move 			= move;
    }
	
	@Override
	protected void primitiveHandleTransitionEvent(TransitionEvent<Action> transitionEvent)
			throws Exception {
		if(transitionEvent.getAction().equals(takeoff)){
			System.out.println("TAKE OFF");
			drone.takeoff();
		}else if(transitionEvent.getAction().equals(land)){
			System.out.println("LAND");
			drone.land();
		}else if(transitionEvent.getAction().equals(blink))
		{
			System.out.println("BLINK");
			drone.blink();
		}
		else if(transitionEvent.getAction().equals(move))
		{
			System.out.println("MOVE");
			drone.moveTo();
		}
	}
	
	@Override
	public void setUp() {
		System.out.println("SET UP");
		drone = new ARDroneTransitionHandler();
	}
	
	@Override
	public void tearDown() {
		System.out.println("TEAR DOWN");
        drone.stop();
		
	}
}

