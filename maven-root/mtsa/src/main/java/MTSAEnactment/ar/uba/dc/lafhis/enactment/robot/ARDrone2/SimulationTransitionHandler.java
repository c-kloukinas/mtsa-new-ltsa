package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.ARDrone2;


import edu.wpi.rail.jrosbridge.Ros;
import edu.wpi.rail.jrosbridge.Service;
import edu.wpi.rail.jrosbridge.Topic;
import edu.wpi.rail.jrosbridge.messages.Message;
import edu.wpi.rail.jrosbridge.messages.geometry.*;
import edu.wpi.rail.jrosbridge.messages.std.Header;
import edu.wpi.rail.jrosbridge.services.ServiceRequest;
import edu.wpi.rail.jrosbridge.services.ServiceResponse;
import ltsa.lts.SymbolTable;

import java.io.IOException;

import static java.lang.Runtime.*;


public class SimulationTransitionHandler {

    Ros bridge;

    SimulationTransitionHandler() {}

    public synchronized void setUp()
    {
        bridge = new Ros();
        bridge.connect();
    }

    public synchronized void switchToOffboard()
    {
        Service offboard_mode = new Service(bridge, "/mavros/set_mode", "mavros_msgs/SetMode");
        String offboard_message = "{\"base_mode\": 0, \"custom_mode\": \"OFFBOARD\" }";
        ServiceRequest offboard_request = new ServiceRequest(offboard_message);
        ServiceResponse offboard_response = offboard_mode.callServiceAndWait(offboard_request);
        System.out.println("Paso a modo offboard: " +  offboard_response.toString());
    }

    public synchronized void switchToStabilized()
    {
        Service stabilized = new Service(bridge, "/mavros/set_mode", "mavros_msgs/SetMode");
        String stabilized_message = "{\"base_mode\": 0, \"custom_mode\": \"STABILIZED\" }";
        ServiceRequest stabilized_request = new ServiceRequest(stabilized_message);
        ServiceResponse stabilized_response = stabilized.callServiceAndWait(stabilized_request);
        System.out.println("Paso a modo stabilized: " +  stabilized_response.toString());
    }

    public synchronized void switchToLoiter()
    {
        Service loiter_mode = new Service(bridge, "/mavros/set_mode", "mavros_msgs/SetMode");
        String loiter_message = "{\"base_mode\": 0, \"custom_mode\": \"AUTO.LOITER\" }";
        ServiceRequest loiter_request = new ServiceRequest(loiter_message);
        ServiceResponse loiter_response = loiter_mode.callServiceAndWait(loiter_request);
        System.out.println("Paso a modo loiter: " + loiter_response.toString());
    }

    public synchronized void switchToPosCtl()
    {
        Service loiter_mode = new Service(bridge, "/mavros/set_mode", "mavros_msgs/SetMode");
        String loiter_message = "{\"base_mode\": 0, \"custom_mode\": \"POSCTL\" }";
        ServiceRequest loiter_request = new ServiceRequest(loiter_message);
        ServiceResponse loiter_response = loiter_mode.callServiceAndWait(loiter_request);
        System.out.println("Paso a modo loiter: " + loiter_response.toString());
    }

    public synchronized void takeoff()
    {


        /*
        cd ~/catkin_ws/src/px4
        make posix_sitl_default gazebo

        cd ~/catkin_ws/src/px4
        source Tools/setup_gazebo.bash $(pwd) $(pwd)/build_posix_sitl_default
        export ROS_PACKAGE_PATH=$ROS_PACKAGE_PATH:$(pwd)
        export ROS_PACKAGE_PATH=$ROS_PACKAGE_PATH:$(pwd)/Tools/sitl_gazebo
        roslaunch px4 mavros_posix_sitl.launch
        */

        Service arm = new Service(bridge, "/mavros/cmd/arming", "mavros_msgs/CommandBool");
        String arm_message = "{ \"value\": true }";
        ServiceRequest arm_request = new ServiceRequest(arm_message);
        ServiceResponse arm_response = arm.callServiceAndWait(arm_request);
        System.out.println("Respuesta arming: " + arm_response.toString());

        Service takeoff = new Service(bridge, "/mavros/cmd/takeoff", "mavros_msgs/CommandTOL");
        String  takeoff_message = "{ \"min_pitch\": 0.0, \"yaw\": 0.0, \"latitude\": 0.0, \"longitude\": 0.0, \"altitude\": 5.0}";
        ServiceRequest takeoff_request = new ServiceRequest(takeoff_message);
        ServiceResponse takeoff_response = takeoff.callServiceAndWait(takeoff_request);
        System.out.println("Respuesta takeoff: " + takeoff_response.toString());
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
        //TODO: find blink alternative in gazebo/px4
    }

    //TODO: implement moveTo0 and moveTo1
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
        /*
        <description>Navigate to waypoint.</description>
        <param index="1">Hold time in decimal seconds. (ignored by fixed wing, time to stay at waypoint for rotary wing)</param>
        <param index="2">Acceptance radius in meters (if the sphere with this radius is hit, the waypoint counts as reached)</param>
        <param index="3">0 to pass through the WP, if &gt; 0 radius in meters to pass by WP. Positive value for clockwise orbit, negative value for counter-clockwise orbit. Allows trajectory control.</param>
        <param index="4">Desired yaw angle at waypoint (rotary wing)</param>
        <param index="5">Latitude</param>
        <param index="6">Longitude</param>
        <param index="7">Altitude</param>
         */


        /*
        # see enum MAV_FRAME
        uint8 frame
        uint8 FRAME_GLOBAL = 0
        uint8 FRAME_LOCAL_NED = 1
        uint8 FRAME_MISSION = 2
        uint8 FRAME_GLOBAL_REL_ALT = 3
        uint8 FRAME_LOCAL_ENU = 4

        # see enum MAV_CMD and CommandCode.msg
        uint16 command

        bool is_current
        bool autocontinue
        # meaning of this params described in enum MAV_CMD
        float32 param1
        float32 param2
        float32 param3
        float32 param4
        float64 x_lat
        float64 y_long
        float64 z_alt
        */


        String waypoint = "{\"frame\": 0, \"command\": 16, \"is_current\": true, \"autocontinue\": true, " +
                          " \"param1\": 2, \"param2\": 0.1, \"param3\": 0, \"param4\": 0.0, \"x_lat\": 20.0, \"y_long\": 20.0, \"z_alt\": 5.0}";


        //Paso a modo mision
        Service mission_mode = new Service(bridge, "/mavros/set_mode", "mavros_msgs/SetMode");
        String mission_message = "{\"custom_mode\": \"AUTO.MISSION\" }";
        ServiceRequest mission_request = new ServiceRequest(mission_message);
        ServiceResponse mission_response = mission_mode.callServiceAndWait(mission_request);
        System.out.println("Paso a modo mission: " +  mission_response.toString());


        Service waypoint_push = new Service(bridge, "/mavros/mission/push", "mavros_msgs/WaypointPush");
        String  waypoint_list = "{ \"waypoints\": [" + waypoint + "]}";
        ServiceRequest waypoint_push_request = new ServiceRequest(waypoint_list);
        ServiceResponse waypoint_push_response = waypoint_push.callServiceAndWait(waypoint_push_request);
        System.out.println("Respuesta waypoint push: " + waypoint_push_response.toString());

        //Set current waypoint?

        Service set_current = new Service(bridge, "/mavros/mission/set_current", "mavros_msgs/WaypointSetCurrent");
        String  set_current_message = "{\"wp_seq\":0}";
        ServiceRequest set_current_request = new ServiceRequest(set_current_message);
        ServiceResponse set_current_response = set_current.callServiceAndWait(set_current_request);
        System.out.println("Respuesta set_current: " + set_current_response.toString());



        //Request updated waypoint list
        Service waypoint_pull = new Service(bridge, "/mavros/mission/pull", "mavros_msgs/WaypointPull");
        String  waypoint_pull_message = "{}";
        ServiceRequest waypoint_pull_request = new ServiceRequest(waypoint_pull_message);
        ServiceResponse waypoint_pull_response = waypoint_pull.callServiceAndWait(waypoint_pull_request);
        System.out.println("Respuesta waypoint pull: " + waypoint_pull_response.toString());


        /*
        http://forum.erlerobotics.com/t/solved-waypoint-for-ros-take-off-land-script/611/9
        */
        /*
        for(int i = 0; i<5; i++)
        {
            Quaternion quaternion = new Quaternion(5.0, 5.0, 5.0, 5.0);
            Point point = new Point(50 + i*10, 20.0+i*10, 20.0);
            Pose pose = new Pose(point, quaternion);
            Header header = new Header();
            PoseStamped poseStamped = new PoseStamped(header, pose);

            System.out.println("SENDING POSITION " + i);
            Topic setpoint = new Topic(bridge, "/mavros/setpoint_position/local", "geometry_msgs/PoseStamped");
            setpoint.publish(poseStamped);

        }
        */


        // AUTO.TAKEOFF
        // AUTO.LAND
        // VER ESTOS MODOS

        //http://wiki.ros.org/mavros#mavros.2BAC8-Plugins.setpoint_position
        //https://github.com/mavlink/mavros/issues/727
        //http://forum.erlerobotics.com/t/solved-waypoint-for-ros-take-off-land-script/611/9
        //https://gitter.im/mavlink/mavros/archives/2015/11/02


    }

    public synchronized void moveTo1()
    {
        for(int i = 0; i<5; i++)
        {
            Quaternion quaternion = new Quaternion(5.0, 5.0, 5.0, 5.0);
            Point point = new Point(70 + i*10, 80+i*10, 20.0);
            Pose pose = new Pose(point, quaternion);
            Header header = new Header();
            PoseStamped poseStamped = new PoseStamped(header, pose);

            System.out.println("SENDING POSITION " + i);
            Topic setpoint = new Topic(bridge, "/mavros/setpoint_position/local", "geometry_msgs/PoseStamped");
            setpoint.publish(poseStamped);

        }

    }

    public synchronized void stop()
    {
        bridge.disconnect();
    }


}
