package refactored_final3_off;

import avoiding_standoff.Bugnav;
import battlecode.common.*;

enum NavigationMode {
    BUGNAV;
}

public class Navigation {

    RobotController rc;
    Robot robot;

    // Bugnav bugnav;
    BugnavSolo bugnav;
    boolean allowTurning = true;
    Direction[] defaultDisallowedDirections = new Direction[0];
    int disallowedInjection = 0;

    public Navigation(RobotController rc, Robot robot) {
        this.rc = rc;
        this.robot = robot;
        // bugnav = new Bugnav(rc, robot);
        bugnav = new BugnavSolo(robot);
    }

    public void resetInjection() {
        disallowedInjection = 0;
    }

    public void inject(Direction dir){
        disallowedInjection |= (1 << dir.ordinal());
    }

    public void resetBugNav() {
        bugnav.resetPathfinding();
    }

    public void goTo(MapLocation target, NavigationMode mode, Direction[] disallowed) throws GameActionException {
        int prevMovementCooldown = -1;
        int prevTurningCooldown = -1;

        int mask = disallowedInjection;;

        for(Direction dir : disallowed){
            mask |= (1 << dir.ordinal());
        }

        int cnt = Integer.bitCount(mask);
        Direction finalDisallowed [] = new Direction[cnt];
        int idx = 0;
        for(Direction dir : Direction.values()){
            if(((1 << dir.ordinal()) & mask) != 0){
                finalDisallowed[idx++] = dir;
            }
        }

        // If we did some action, try navigation again.
        while(rc.getMovementCooldownTurns() != prevMovementCooldown ||
              rc.getTurningCooldownTurns() != prevTurningCooldown) {

            prevMovementCooldown = rc.getMovementCooldownTurns();
            prevTurningCooldown = rc.getTurningCooldownTurns();
            if(mode == NavigationMode.BUGNAV){
                bugnav.allowTurning = this.allowTurning;
                bugnav.goTo(target, finalDisallowed);
            } else {
                // Util.logError("WTF");
            }
        }
    }

    public void goTo(MapLocation target, NavigationMode mode) throws GameActionException {
        goTo(target, mode, defaultDisallowedDirections);
    }

    public boolean circle(MapLocation center, int minDist, int maxDist) throws GameActionException {
        if(circle(center, minDist, maxDist, true)){
            return true;
        }
        return circle(center, minDist, maxDist, false);
    }

    // from: https://github.com/srikarg89/Battlecode2022/blob/main/src/cracked4BuildOrder/Navigation.java
    public boolean circle(MapLocation center, int minDist, int maxDist, boolean ccw) throws GameActionException {
        MapLocation myLoc = robot.myLoc;

        // If too far, move closer.
        if(Util.minMovesToReach(myLoc, center) > maxDist){
            goTo(center, NavigationMode.BUGNAV);
            if(Util.minMovesToReach(myLoc, center) > maxDist){
                return false;
            }
        }

        // If too close, move away.
        if(Util.minMovesToReach(myLoc, center) < minDist){
            Direction centerDir = myLoc.directionTo(center);
            MapLocation target = myLoc.subtract(centerDir).subtract(centerDir).subtract(centerDir).subtract(centerDir).subtract(centerDir);
            goTo(target, NavigationMode.BUGNAV);
            return false;
        }

        // Go in a circle.
        int dx = myLoc.x - center.x;
        int dy = myLoc.y - center.y;
        double theta = Math.atan2(dy, dx);
        theta += (ccw ? 0.5 : -0.5);
        int avgDist = (minDist + maxDist) / 2;

        int x = (int)((double)avgDist * Math.cos(theta));
        int y = (int)((double)avgDist * Math.sin(theta));
        MapLocation target = center.translate(x, y);
        Direction targetDir = myLoc.directionTo(target);

        Direction[] options = {targetDir, targetDir.rotateRight(), targetDir.rotateLeft(), targetDir.rotateRight().rotateRight(), targetDir.rotateLeft().rotateLeft()};
        Direction bestDirection = null;
        int bestHeuristic = Integer.MAX_VALUE;
        for(int i = 0; i < options.length; i++){
            if(!rc.canMove(options[i])){
                continue;
            }
            MapLocation newLoc = myLoc.add(options[i]);
            int heuristic = i * 10;
            int centerDist = Util.minMovesToReach(center, newLoc);
            heuristic += Math.abs(centerDist - avgDist) * 15;
            if(Util.minMovesToReach(center, newLoc) < minDist || Util.minMovesToReach(center, newLoc) > maxDist){
                continue;
            }
            if(heuristic < bestHeuristic){
                bestDirection = options[i];
                bestHeuristic = heuristic;
            }
        }
        if(bestDirection != null){
            Util.tryMove(bestDirection);
            return true;
        }
        return false;
    }
    public void moveAwayFrom(MapLocation targetLoc) throws GameActionException {
        Direction dir = robot.myLoc.directionTo(targetLoc);
        Direction[] oppDirections = Util.closeDirections(dir.opposite());
        // how does this work? closeDirections?
        
        for(Direction tryDirection: oppDirections){
            boolean check = Util.tryMove(tryDirection);
            if(check){
                // Util.addToIndicatorString("Checking if robotmoved");
                break;
            }
        }
    }

    // TODO: Actually use this.
    void runScanningLogic() throws GameActionException {
        if(!rc.canTurn()) return;

        // Look around while moving.
        Direction leftDir = rc.getDirection().rotateLeft().rotateLeft();
        Direction rightDir = rc.getDirection().rotateRight().rotateRight();

        // Don't scan in a direction if you won't gain any new information.
        int locX = rc.getLocation().x;
        int locY = rc.getLocation().y;
        int mapWidth = robot.mapWidth;
        int mapHeight = robot.mapHeight;

        // Delete useless cardinal directions.
        if(locX <= 2 && (leftDir == Direction.WEST || rightDir == Direction.WEST)) {
            leftDir = Direction.EAST;
            rightDir = Direction.EAST;
        }
        if(locX >= mapWidth - 3 && (leftDir == Direction.EAST || rightDir == Direction.EAST)) {
            leftDir = Direction.WEST;
            rightDir = Direction.WEST;
        }
        if(locY <= 2 && (leftDir == Direction.SOUTH || rightDir == Direction.SOUTH)) {
            leftDir = Direction.NORTH;
            rightDir = Direction.NORTH;
        }
        if(locY >= mapHeight - 3 && (leftDir == Direction.NORTH || rightDir == Direction.NORTH)) {
            leftDir = Direction.SOUTH;
            rightDir = Direction.SOUTH;
        }

        if((locX <= 1 || locY <= 1) && (leftDir == Direction.SOUTHWEST || rightDir == Direction.SOUTHWEST)) {
            leftDir = Direction.NORTHEAST;
            rightDir = Direction.NORTHEAST;
        }
        if((locX >= mapWidth - 2 || locY <= 1) && (leftDir == Direction.SOUTHEAST || rightDir == Direction.SOUTHEAST)) {
            leftDir = Direction.NORTHWEST;
            rightDir = Direction.NORTHWEST;
        }
        if((locX <= 1 || locY >= mapHeight - 2) && (leftDir == Direction.NORTHWEST || rightDir == Direction.NORTHWEST)) {
            leftDir = Direction.SOUTHEAST;
            rightDir = Direction.SOUTHEAST;
        }
        if((locX >= mapWidth - 2 || locY >= mapHeight - 2) && (leftDir == Direction.NORTHEAST || rightDir == Direction.NORTHEAST)) {
            leftDir = Direction.SOUTHWEST;
            rightDir = Direction.SOUTHWEST;
        }

        // Delete useless non-cardinal directions.

        if(robot.lastRoundDirectionSeen[leftDir.ordinal()] < robot.lastRoundDirectionSeen[rightDir.ordinal()]) {
            rc.turn(leftDir);
        } else {
            rc.turn(rightDir);
        }
        robot.lastRoundDirectionSeen[rc.getDirection().ordinal()] = rc.getRoundNum();
    }
}