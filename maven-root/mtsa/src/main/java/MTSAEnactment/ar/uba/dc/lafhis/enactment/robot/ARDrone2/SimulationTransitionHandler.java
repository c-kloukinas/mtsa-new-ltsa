package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.ARDrone2;


import edu.wpi.rail.jrosbridge.Ros;
import edu.wpi.rail.jrosbridge.Service;
import edu.wpi.rail.jrosbridge.Topic;
import edu.wpi.rail.jrosbridge.messages.Message;
import edu.wpi.rail.jrosbridge.messages.geometry.*;
import edu.wpi.rail.jrosbridge.services.ServiceRequest;
import edu.wpi.rail.jrosbridge.services.ServiceResponse;


public class SimulationTransitionHandler {

    Ros bridge;

    SimulationTransitionHandler()
    {
        bridge = new Ros();
        bridge.connect();
    }

    public synchronized void takeoff()
    {

        //anda solamente si sigo estos pasos:
        /*
        cd ~/catkin_ws/src/px4
        make posix_sitl_default gazebo
        source ~/catkin_ws/devel/setup.bash // (optional)
        source Tools/setup_gazebo.bash $(pwd) $(pwd)/build_posix_sitl_default
        export ROS_PACKAGE_PATH=$ROS_PACKAGE_PATH:$(pwd)
        export ROS_PACKAGE_PATH=$ROS_PACKAGE_PATH:$(pwd)/Tools/sitl_gazebo
        roslaunch px4 mavros_posix_sitl.launch
        */
        Topic actuator = new Topic(bridge, "/mavros/actuator_control", "mavros_msgs/ActuatorControl");
        Message actuator_message = new Message("{\"header\": {}, \"group_mix\": 0, \"controls\": [0,0,0,0,0,0,0,0]}");
        actuator.publish(actuator_message);


        Service offboard_mode = new Service(bridge, "/mavros/set_mode", "mavros_msgs/SetMode");
        String offboard_message = "{\"custom_mode\": \"OFFBOARD\" }";
        ServiceRequest offboard_request = new ServiceRequest(offboard_message);
        ServiceResponse offboard_response = offboard_mode.callServiceAndWait(offboard_request);
        System.out.println("Paso a modo offboard: " +  offboard_response.toString());


        Service arm = new Service(bridge, "/mavros/cmd/arming", "mavros_msgs/CommandBool");
        String arm_message = "{ \"value\": true }";
        ServiceRequest arm_request = new ServiceRequest(arm_message);
        ServiceResponse arm_response = arm.callServiceAndWait(arm_request);
        System.out.println("Respuesta arming: " + arm_response.toString());

        Service takeoff = new Service(bridge, "/mavros/cmd/takeoff", "mavros_msgs/CommandTOL");
        String  takeoff_message = "{ \"min_pitch\": 1.0, \"yaw\": 0.0, \"latitude\": 0.0, \"longitude\": 0.0, \"altitude\": 5.0}";
        ServiceRequest takeoff_request = new ServiceRequest(takeoff_message);
        ServiceResponse takeoff_response = takeoff.callServiceAndWait(takeoff_request);
        System.out.println("Respuesta takeoff: " + takeoff_response.toString());

        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        //Pasar a modo loiter a ver si puedo mantener altura
        Service loiter_mode = new Service(bridge, "/mavros/set_mode", "mavros_msgs/SetMode");
        String loiter_message = "{\"custom_mode\": \"AUTO.LOITER\" }";
        ServiceRequest loiter_request = new ServiceRequest(loiter_message);
        ServiceResponse loiter_response = loiter_mode.callServiceAndWait(loiter_request);
        System.out.println("Paso a modo loiter: " +  loiter_response.toString());


    }

    public synchronized void land()
    {
        Service land = new Service(bridge, "/mavros/cmd/land", "mavros_msgs/CommandTOL");
        String  land_message = "{ \"min_pitch\": 0.0, \"yaw\": 0.0, \"latitude\": 0.0, \"longitude\": 0.0, \"altitude\": 0.0}";
        ServiceRequest land_request = new ServiceRequest(land_message);
        ServiceResponse land_response = land.callServiceAndWait(land_request);
        System.out.println("Respuesta land: " + land_response.toString());

    }

    public synchronized void blink()
    {

    }

    public synchronized void moveTo0()
    {
        /*
        http://docs.ros.org/api/mavros_msgs/html/msg/Waypoint.html
        http://docs.ros.org/api/mavros_msgs/html/srv/WaypointPush.html
        http://docs.ros.org/api/mavros_msgs/html/msg/WaypointList.html

        estos no se si sirven:
        https://github.com/mavlink/mavlink/blob/master/missionlib/waypoints.h
        http://docs.ros.org/jade/api/mavlink/html/include__v0_89_2mavlink__types_8h.html
         */

        //MAV_FRAME lo pongo en 1: Local coordinate frame, Z-up (x: north, y: east, z: down).
        //MAV_CMD_NAV_WAYPOINT = 16
        String waypoint = "";
    }

    public synchronized void moveTo1()
    {

    }

    public synchronized void stop()
    {
        bridge.disconnect();
    }


}
