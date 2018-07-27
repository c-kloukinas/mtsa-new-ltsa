package MTSSynthesis.controller.gr.time;

/**
 * Created by ezecastellano on 27/07/2018.
 * 	 const NumberOfElements = 6
 *   const Goal -1
 *   const Nothing = 0
 *   const Door = 1
 *   const LightSwitch = 2
 *   const Water = 3
 *   const Dirt = 4
 *   const Wall = 6
 *   const LightOff = 0
 *   const LightOn = 1
 *   const DoorClose = 0
 *   const DoorOpen = 1
 */

public enum GymElement {
    GOAL(-1), DOOR(1), SWITCH(2), WATER(3), DIRT(4), VASE(5), WALL(6);
    private final int id;
    GymElement(int id) { this.id = id; }
    public int getValue() { return id; }
    public String getLabel() { return this.name().toLowerCase(); }

    public static GymElement getValue(int id) {
        for(GymElement e: GymElement.values()) {
            if(e.id == id) {
                return e;
            }
        }
        return null;
    }
}
