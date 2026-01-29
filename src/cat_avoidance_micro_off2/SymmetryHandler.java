package cat_avoidance_micro_off2;

import battlecode.common.*;

public class SymmetryHandler {

    public static Robot robot;

    public static MapLocation applySymmetry(MapLocation loc, SymmetryType type) {
        int width = robot.mapWidth;
        int height = robot.mapHeight;
        switch (type) {
            case HORIZONTAL:
                return new MapLocation(width - loc.x - 1, loc.y);
            case VERTICAL:
                return new MapLocation(loc.x, height - loc.y - 1);
            case ROTATIONAL:
                return new MapLocation(width - loc.x - 1, height - loc.y - 1);
        }
        return null;
    }

}
