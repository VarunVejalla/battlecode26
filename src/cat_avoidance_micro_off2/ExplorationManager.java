package cat_avoidance_micro_off2;

import battlecode.common.GameActionException;
import battlecode.common.MapLocation;

public class ExplorationManager {

    public static Robot robot;

    public static MapLocation projectLocationToEdge(MapLocation start, int dx, int dy) {
        // Calculate steps needed to reach each boundary
        int stepsToXEdge = (dx > 0) ? (robot.mapWidth - 1 - start.x) / dx : 
                        (dx < 0) ? -start.x / dx : Integer.MAX_VALUE;
        int stepsToYEdge = (dy > 0) ? (robot.mapHeight - 1 - start.y) / dy : 
                        (dy < 0) ? -start.y / dy : Integer.MAX_VALUE;
        
        // Take the minimum steps to reach any edge
        int steps = Math.min(stepsToXEdge, stepsToYEdge);
        return projectLocationToEdge(start, dx, dy, steps);
    }

    public static MapLocation projectLocationToEdge(MapLocation start, int dx, int dy, int steps) {
        // Calculate the last valid position
        int prevX = start.x + steps * dx;
        int prevY = start.y + steps * dy;
        int currX = prevX + dx;
        int currY = prevY + dy;

        if(currX < 0) {
            double percent = (double)prevX / (double)dx;
            currX = 0;
            currY = (int)(prevY + percent * dy);
        } else if(currX >= robot.mapWidth) {
            double percent = (double)(robot.mapWidth - 1 - prevX) / (double)dx;
            currX = robot.mapWidth - 1;
            currY = (int)(prevY + percent * dy);
        }
        
        if(currY < 0) {
            double percent = (double)prevY / (double)dy;
            currX = (int)(prevX + percent * dx);
            currY = 0;
        } else if(currY >= robot.mapHeight) {
            double percent = (double)(robot.mapHeight - 1 - prevY) / (double)dy;
            currX = (int)(prevX + percent * dx);
            currY = robot.mapHeight - 1;
        }

        return new MapLocation(currX, currY);
    }    

    public static MapLocation getBestTargetLocationToExplore() throws GameActionException {
        // Move in spawn direction.
        if(robot.rc.getRoundNum() == robot.roundSpawned) {
            MapLocation kratLoc = Util.findNearestKrat(null);
            int dx = robot.rc.getLocation().x - kratLoc.x;
            int dy = robot.rc.getLocation().y - kratLoc.y;
            return ExplorationManager.projectLocationToEdge(robot.rc.getLocation(), dx, dy);
        }

        // TODO: Test out choosing random unexplored location?
        MapLocation randomLoc = MapManager.getRandomMapLocation();
        int dx = randomLoc.x - robot.rc.getLocation().x;
        int dy = randomLoc.y - robot.rc.getLocation().y;
        return ExplorationManager.projectLocationToEdge(robot.rc.getLocation(), dx, dy);
    }
}
