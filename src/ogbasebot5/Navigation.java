package ogbasebot5;

import battlecode.common.*;

enum NavigationMode {
    FUZZYNAV, BUGNAV;
}

public class Navigation {

    RobotController rc;
    Robot robot;

    Fuzzynav fuzzynav; // Realistically shouldn't ever be used.
    Bugnav bugnav;

    public Navigation(RobotController rc, Robot robot) {
        this.rc = rc;
        this.robot = robot;
        fuzzynav = new Fuzzynav(rc, robot);
        bugnav = new Bugnav(rc, robot);
    }

    public void resetBugNav() {
        bugnav.resetPathfinding();
    }

    public void goTo(MapLocation target, NavigationMode mode) throws GameActionException {
        int prevMovementCooldown = -1;
        int prevTurningCooldown = -1;

        // If we did some action, try navigation again.
        while(rc.getMovementCooldownTurns() != prevMovementCooldown ||
              rc.getTurningCooldownTurns() != prevTurningCooldown) {

            prevMovementCooldown = rc.getMovementCooldownTurns();
            prevTurningCooldown = rc.getTurningCooldownTurns();
            if(mode == NavigationMode.FUZZYNAV){
                fuzzynav.goTo(target);
            } else {
                bugnav.goTo(target);
            }
        }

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
                rc.setIndicatorString("Checking if robotmoved");
                break;
            }
        }
    }
}