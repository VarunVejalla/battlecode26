package pathfinding_test;

import battlecode.common.*;

public class Util {
    static RobotController rc;
    static Robot robot;

    public static void addToIndicatorString(String str) {
        robot.indicatorString += str + ";";
        rc.setIndicatorString(robot.indicatorString);
    }

    public static void log(String str) {
        System.out.println(str);
    }

    public static void logBytecode(String prefix) {
        Util.log(prefix + ": " + Clock.getBytecodesLeft());
    }

    public static void logError(String str) {
        System.out.println(str);
        rc.resign();
    }
}
