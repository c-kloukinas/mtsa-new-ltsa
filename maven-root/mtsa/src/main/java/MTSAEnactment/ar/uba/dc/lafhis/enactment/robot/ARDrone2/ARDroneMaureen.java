package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.ARDrone2;

import MTSAEnactment.ar.uba.dc.lafhis.enactment.TransitionEvent;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.RobotAdapter;
public class ARDroneMaureen<State, Action> extends RobotAdapter<State, Action> {

	protected ARDroneTransitionHandler drone;
	protected SimulationTransitionHandler sim;
	protected Action takeoff;
	protected Action land;
	protected Action blink;
	protected Action move0;
	protected Action move1;
	
	
    public ARDroneMaureen(String name, Action success, Action failure, Action lost, Action takeoff, Action land, Action blink,
                          Action move0, Action move1)
    {
        super(name, success, failure, lost);
        this.takeoff = takeoff;
        this.land = land;
        this.blink = blink;
        this.move0 = move0;
        this.move1 = move1;
    }
	
	@Override
	protected void primitiveHandleTransitionEvent(TransitionEvent<Action> transitionEvent)
			throws Exception {
		if(transitionEvent.getAction().equals(takeoff))
		{
			System.out.println("TAKE OFF");
			sim.takeoff();
			//drone.takeoff();
		}
		else if(transitionEvent.getAction().equals(land))
		{
			System.out.println("LAND");
			sim.land();
			//drone.land();
		}
		else if(transitionEvent.getAction().equals(blink))
		{
			System.out.println("BLINK");
			sim.blink();
			//drone.blink();
		}
		else if(transitionEvent.getAction().equals(move0))
		{
			System.out.println("MOVE TO FIRST WAYPOINT");
		    sim.moveTo0();
			//drone.moveTo0();
		}
		else if(transitionEvent.getAction().equals(move1))
		{
		    System.out.println("MOVE TO SECOND WAYPOINT");
		    sim.moveTo1();
		    //drone.moveTo1();
        }
	}
	
	@Override
	public void setUp() {
		System.out.println("SET UP");
		sim = new SimulationTransitionHandler();
		/*drone = new ARDroneTransitionHandler();*/
	}
	
	@Override
	public void tearDown() {
		System.out.println("TEAR DOWN");
        sim.stop();
		//drone.stop();
		
	}
}

