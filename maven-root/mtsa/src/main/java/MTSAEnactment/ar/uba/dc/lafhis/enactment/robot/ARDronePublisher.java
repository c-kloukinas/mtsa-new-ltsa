package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot;

import java.util.concurrent.TimeUnit;

import ros.Publisher;
import ros.RosBridge;
import ros.msgs.std_msgs.*;
public class ARDronePublisher {

	private RosBridge bridge;
	public ARDronePublisher(String websocket)
	{
		
		bridge = RosBridge.createConnection(websocket);
		bridge.waitForConnection();
	}
	

	public void takeoff() 
	{
		
	    Publisher pubTakeoff = new Publisher("/ardrone/takeoff", "std_msgs/Empty", bridge);
	    pubTakeoff.publishJsonMsg("{}");
	    try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			e.printStackTrace();
		} 
	}
	
	public void land()
	{
	    Publisher pubLand = new Publisher("/ardrone/land", "std_msgs/Empty", bridge);
	    pubLand.publishJsonMsg("{}");
	    try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	    
	}
	
	public void stop()
	{
		try {
			bridge.awaitClose(1, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	}
	
	
}