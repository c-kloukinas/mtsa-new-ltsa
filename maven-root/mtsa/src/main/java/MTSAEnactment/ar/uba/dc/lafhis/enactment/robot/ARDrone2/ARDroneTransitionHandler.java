package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.ARDrone2;

import edu.wpi.rail.jrosbridge.Ros;
import edu.wpi.rail.jrosbridge.Service;
import edu.wpi.rail.jrosbridge.Topic;
import edu.wpi.rail.jrosbridge.messages.Message;
import edu.wpi.rail.jrosbridge.messages.geometry.*;
import edu.wpi.rail.jrosbridge.services.ServiceRequest;
import edu.wpi.rail.jrosbridge.services.ServiceResponse;
import lejos.robotics.navigation.Waypoint;

public class ARDroneTransitionHandler {

	Ros bridge;

	ARDroneTransitionHandler()
	{
		bridge = new Ros();
	    bridge.connect();
        System.out.println("Hostname:" + bridge.getHostname());
        System.out.println("Port:" + bridge.getPort());
        System.out.println("Hostname:" + bridge.getURL());

    }
	
	public synchronized void takeoff()
	{
		Topic takeoff = new Topic(bridge, "/ardrone/takeoff", "std_msgs/Empty");
		Message empty= new Message("{}");
		takeoff.publish(empty);
		try { Thread.sleep(2000); }
		catch (InterruptedException e) { e.printStackTrace(); System.out.println("NO FUNCIONO TAKEOFF"); }
	}
	
	
	public synchronized void land()
	{
		Topic land = new Topic(bridge, "/ardrone/land", "std_msgs/Empty");
		Message empty = new Message("{}");
		land.publish(empty);
		try { Thread.sleep(2000); }
		catch (InterruptedException e) { e.printStackTrace(); System.out.println("NO FUNCIONO LAND");}
	}

	
	public synchronized void blink()
	{
		//no se cual es el tipo de servicio
		Service ledAnimation = new Service(bridge, "/ardrone/setledanimation", "");
		ServiceRequest request = new ServiceRequest("{\"type\": 3, \"freq\": 4, \"duration\": 5 }");
		ServiceResponse response = ledAnimation.callServiceAndWait(request);
		// es un bool
		System.out.println(response.toString());
	}
	
	
	public synchronized void moveTo0()
	{
		Service moveToTarget = new Service(bridge, "/ardrone/setgpstarget", "geographic_msgs/WayPoint");
		ServiceRequest request = new ServiceRequest("{\"latitude\": -34.542472, \"longitude\": -58.441628 , \"altitude\": 5 }");
		ServiceResponse response = moveToTarget.callServiceAndWait(request);

		System.out.println(response.toString());
		
		Service autonomousFlight = new Service(bridge, "/ardrone/setautoflight", "ardrone_autonomy/RecordEnable");
		ServiceRequest request2 = new ServiceRequest("{\"enable\": true}");
		ServiceResponse response2 = autonomousFlight.callServiceAndWait(request2);
		// es un bool
		System.out.println(response2.toString());
		
	}

	public synchronized void moveTo1()
	{
		Service moveToTarget = new Service(bridge, "/ardrone/setgpstarget", "geographic_msgs/WayPoint");
		ServiceRequest request = new ServiceRequest("{\"latitude\": -34.542001, \"longitude\": -58.441586 , \"altitude\": 5 }");
		ServiceResponse response = moveToTarget.callServiceAndWait(request);

		System.out.println(response.toString());

		Service autonomousFlight = new Service(bridge, "/ardrone/setautoflight", "ardrone_autonomy/RecordEnable");
		ServiceRequest request2 = new ServiceRequest("{\"enable\": true}");
		ServiceResponse response2 = autonomousFlight.callServiceAndWait(request2);
		// es un bool
		System.out.println(response2.toString());
	}
	
	public synchronized void stop()
	{
		bridge.disconnect();
	}
}
