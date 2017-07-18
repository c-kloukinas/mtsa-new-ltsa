package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot;

import MTSAEnactment.ar.uba.dc.lafhis.enactment.TransitionEvent;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.RobotAdapter;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.ARDrone.V1.DroneAPI;


public class ARDroneMaureen<State, Action> extends RobotAdapter<State, Action> {

	ARDronePublisher drone;

	
	protected Action takeoff;
	protected Action land;
	
	
    public ARDroneMaureen(String name, Action success, Action failure, Action lost, Action takeoff, Action land) {
        super(name, success, failure, lost);
        this.takeoff		= takeoff;
        this.land			= land;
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
			drone.wait(10000);
		}
	}
	
	@Override
	public void setUp() {
		System.out.println("SET UP");
		drone = new ARDronePublisher("ws://localhost:9090");
	}
	
	@Override
	public void tearDown() {
		System.out.println("TEAR DOWN");
        drone.stop();
		
	}
}

public class ARDroneMaureen {

}
