package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot;
import java.util.concurrent.TimeUnit;

import org.json.simple.JSONObject;

import com.fasterxml.jackson.databind.JsonNode;

import ros.Publisher;
import ros.RosBridge;
public class ARDronePublisher {
	private RosBridge bridge;
	
	public ARDronePublisher(String bridgeURI)
	{
		bridge = RosBridge.createConnection(bridgeURI);
	    bridge.waitForConnection();
	}
	
	public synchronized void takeoff()
	{
		Publisher pubTakeoff = new Publisher("/ardrone/takeoff", "std_msgs/Empty", bridge);
		pubTakeoff.publishJsonMsg("{}");
		try 
		{
	        Thread.sleep(2000);
	    } 
		catch (InterruptedException e) 
		{
	        e.printStackTrace();
		}
	}
	
	public synchronized void land()
	{
		Publisher pubTakeoff = new Publisher("/ardrone/land", "std_msgs/Empty", bridge);
		pubTakeoff.publishJsonMsg("{}");
		try 
		{
	        Thread.sleep(2000);
	    } 
		catch (InterruptedException e) 
		{
	        e.printStackTrace();
		}
	}
	
	public synchronized void stop()
	{
		try 
		{
			bridge.awaitClose(1, TimeUnit.SECONDS);
		} 
		catch (InterruptedException e) 
		{
			e.printStackTrace();
		}
	}
	
	public synchronized void blink()
	{
		//calling a service
		JSONObject args = new JSONObject();
		args.put("type", 3);
		args.put("freq", 4);
		args.put("duration", 5);
		JSONObject msg = new JSONObject();
		msg.put("op", "call_service");
		msg.put("service","ardrone/setledanimation" );
		msg.put("args", args);
		msg.toJSONString();
		bridge.formatAndSend(msg);
	}
	

}
