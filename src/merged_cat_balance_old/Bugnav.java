package merged_cat_balance_old;

import battlecode.common.*;

public class Bugnav {
    RobotController rc;
    Robot robot;

    static final int IMPASSABLE = 0;
    static final int PASSABLE = 1;
    static final int DIRT = 2;

    Bugnav(RobotController rc, Robot robot){
        this.rc = rc;
        this.robot = robot;
        lastDigRound = rc.getRoundNum();
    }

    int bugPathIndex = 0;

    Boolean rotateRight = null; //if I should rotate right or left
    MapLocation lastObstacleFound = null; //latest obstacle I've found in my way

    MapLocation lastCurrent = null;
    int minDistToTarget = Constants.INF; //minimum distance I've been to the enemy while going around an obstacle
    MapLocation minLocationToTarget = null;
    MapLocation prevTarget = null; //previous target
    MapLocation prevEndLocation = null; //my location at the end of the previous goTo call
    Direction[] dirs = Direction.values();

    int lastDigRound;

    int[] moveArray;
    int round;

    int turnsMovingToObstacle = 0;
    final int MAX_TURNS_MOVING_TO_OBSTACLE = 2;
    final int MIN_DIST_RESET = 3;
    boolean allowTurning = true;

    // TODO: Make this work with krats too.
    void update(MapLocation target, Direction[] disallowedDirections) throws GameActionException {
        if (!rc.isMovementReady()) return;
        moveArray = new int[9];
        robot.myLoc = rc.getLocation();
        round = rc.getRoundNum();

        // Dig if there's no way to get closer other than by digging.
        // boolean canDig = robot.localMapInfos != null && (adjLoc.distanceSquaredTo(target) < minDistToTarget);
        int currDist = robot.myLoc.distanceSquaredTo(target);
        int closestReachableDist = Integer.MAX_VALUE;

        for (Direction dir : Constants.directions){
            MapLocation adjLoc = robot.myLoc.add(dir);
            if(rc.canMove(dir)) {
                closestReachableDist = Math.min(closestReachableDist, adjLoc.distanceSquaredTo(target));
            }
        }

        boolean canDig = closestReachableDist >= currDist;
        LocalMapInfo info;

        for (Direction dir : Constants.directions){
            MapLocation adjLoc = robot.myLoc.add(dir);
            // canDig &= rc.isActionReady();
            canDig &= adjLoc.distanceSquaredTo(target) < minDistToTarget;
            // boolean canDig = rc.isActionReady() && (adjLoc.distanceSquaredTo(target) < minDistToTarget);

            // TODO: Change this to also consider dirt.
            if(canDig && (robot.stuck == true || (adjLoc.x + adjLoc.y) % 2 == 0)) {
                if(rc.canMove(dir)) {
                    moveArray[dir.ordinal()] = PASSABLE;
                } else if(!rc.onTheMap(adjLoc)) {
                    moveArray[dir.ordinal()] = IMPASSABLE;
                } else {
                    int adjLocMapIdx = Util.getMapLocationAsInt(adjLoc);
                    info = robot.localMapInfos.getLocalMapInfo(adjLocMapIdx);
                    moveArray[dir.ordinal()] = (info != null && info.mapInfo != null && info.mapInfo.isDirt()) ? PASSABLE : IMPASSABLE;
                }
            } else {
                moveArray[dir.ordinal()] = rc.canMove(dir) ? PASSABLE : IMPASSABLE;
            }
        }
        moveArray[Direction.CENTER.ordinal()] = PASSABLE;
        for(Direction dir : disallowedDirections){
            moveArray[dir.ordinal()] = IMPASSABLE;
        }

        if(Constants.DEBUG_MODE) {
            for(Direction dir : Constants.directions){
                if(canMove(dir)){
                    rc.setIndicatorDot(robot.myLoc.add(dir), 255, 0, 255);
                }
            }
        }
    }

    boolean canMove(Direction dir){
        return moveArray[dir.ordinal()] != IMPASSABLE;
    }

    void turnAndMove(Direction dir) throws GameActionException {
        Util.addToIndicatorString("Trying to move " + dir);
        if (dir == Direction.CENTER) return;
        if (rc.canTurn() && rc.getDirection() != dir && allowTurning) rc.turn(dir);
        MapLocation adjLoc = rc.getLocation().add(dir);
        if(rc.canRemoveDirt(adjLoc)) {
            lastDigRound = rc.getRoundNum();
            rc.removeDirt(adjLoc);
        }
        if(rc.canMove(dir)){
            rc.move(dir);
            robot.myLoc = rc.getLocation();
            prevEndLocation = robot.myLoc;
        }
    }

    void debugMovement(){
        try{
            for (Direction dir : dirs){
                MapLocation newLoc = robot.myLoc.add(dir);
                if (rc.canSenseLocation(newLoc) && canMove(dir)) rc.setIndicatorDot(newLoc, 0, 0, 255);
            }
        } catch (Throwable t){
            t.printStackTrace();
        }
    }

    //clear some of the previous data
    void resetPathfinding(){
        if (Constants.DEBUG_BUGPATH == 1) System.out.println("reset!");
        lastObstacleFound = null;
        minDistToTarget = Constants.INF;
        ++bugPathIndex;
        turnsMovingToObstacle = 0;
    }

    void softReset(MapLocation target){
        if (Constants.DEBUG_BUGPATH == 1) System.out.println("soft reset!");
        if (minLocationToTarget != null) minDistToTarget = minLocationToTarget.distanceSquaredTo(target);
        else resetPathfinding();
    }

    void goTo(MapLocation target) throws GameActionException {
        int old_dist = rc.getLocation().distanceSquaredTo(target);
        goTo(target, new Direction[0]);
        int new_dist = rc.getLocation().distanceSquaredTo(target);
        if(new_dist >= old_dist){
            robot.stuck = true;
        } else{
            robot.stuck = false;
        }
    }

    void goTo(MapLocation target, Direction[] disallowedDirections) throws GameActionException {
        //No target? ==> bye!
        if (!rc.isMovementReady()) return;
        if (target == null) target = rc.getLocation();
        //if (Constants.DEBUG == 1)
        //rc.setIndicatorLine(rc.getLocation(), target, 255, 0, 255);

        update(target, disallowedDirections);

        // different target? ==> previous data does not help!
        if (prevTarget == null || prevTarget.distanceSquaredTo(target) >= MIN_DIST_RESET || !rc.getLocation().equals(prevEndLocation)){
        // if (prevTarget == null || prevTarget.distanceSquaredTo(target) >= MIN_DIST_RESET){
            if (Constants.DEBUG_BUGPATH == 1) System.out.println("Previous target is null or different or we moved! reset!");
            resetPathfinding();
            rotateRight = null;
        } else if(prevTarget.distanceSquaredTo(target) > 0) {
            if (Constants.DEBUG_BUGPATH == 1) System.out.println("Different target!! Soft Reset!");
            softReset(target);
        }

        // Update data
        prevTarget = target;
        checkState();

        int dist = robot.myLoc.distanceSquaredTo(target);
        if (dist == 0){
            return;
        }

        // If I'm at a minimum distance to the target, I'm free!
        if (dist < minDistToTarget){
            if (Constants.DEBUG_BUGPATH == 1) System.out.println("resetting on d < mindist");
            resetPathfinding();
            minDistToTarget = dist;
            minLocationToTarget = robot.myLoc;
        }

        // If there's an obstacle I try to go around it [until I'm free] instead of going to the target directly
        Direction dir = robot.myLoc.directionTo(target);
        if (lastObstacleFound == null){
            if (tryGreedyMove()){
                if (Constants.DEBUG_BUGPATH == 1) System.out.println("No obstacle and could move greedily :)");
                resetPathfinding();
                return;
            }
        }
        else{
            dir = robot.myLoc.directionTo(lastObstacleFound);
            //rc.setIndicatorDot(lastObstacleFound, 0, 255, 0);
            //if (lastCurrent != null) rc.setIndicatorDot(lastCurrent, 255, 0, 0);
        }

        try {
            if (canMove(dir)){
                turnAndMove(dir);
                if (lastObstacleFound != null) {
                    if (Constants.DEBUG_BUGPATH == 1) System.out.println("Could move to obstacle?!");
                    turnsMovingToObstacle++;
                    lastObstacleFound = rc.getLocation().add(dir);
                    if (turnsMovingToObstacle >= MAX_TURNS_MOVING_TO_OBSTACLE){
                        if (Constants.DEBUG_BUGPATH == 1) System.out.println("obstacle reset!!");
                        resetPathfinding();
                    } else if (!rc.onTheMap(lastObstacleFound)){
                        if (Constants.DEBUG_BUGPATH == 1) System.out.println("obstacle reset!! - out of the map");
                        resetPathfinding();
                    }
                }
                return;
            } else turnsMovingToObstacle = 0;

            checkRotate(dir);

            if (Constants.DEBUG_BUGPATH == 1) System.out.println(rotateRight + " " + dir.name());

            // Robot.bytecodeDebug += "BC_BUG = " + Clock.getBytecodeNum() + " ";

            // I rotate clockwise or counterclockwise (depends on 'rotateRight'). If I try to go out of the map I change the orientation
            // Note that we have to try at most 16 times since we can switch orientation in the middle of the loop. (It can be done more efficiently)
            int i = 16;
            while (i-- > 0) {
                if (canMove(dir)) {
                    turnAndMove(dir);
                    // Robot.bytecodeDebug += "BC_BUG_END = " + i + " " + Clock.getBytecodeNum() + " ";
                    return;
                }
                MapLocation newLoc = robot.myLoc.add(dir);
                if (!rc.onTheMap(newLoc)) rotateRight = !rotateRight;
                    //If I could not go in that direction and it was not outside of the map, then this is the latest obstacle found
                else lastObstacleFound = newLoc;
                if (rotateRight) dir = dir.rotateRight();
                else dir = dir.rotateLeft();
            }

            // Robot.bytecodeDebug += "BC_BUG_END = " + i + " " + Clock.getBytecodeNum() + " ";

            if  (canMove(dir)){
                turnAndMove(dir);
                return;
            }
        } catch (Throwable t){
            t.printStackTrace();
        }
    }

    boolean tryGreedyMove(){
        try {
            Direction dir = robot.myLoc.directionTo(prevTarget);
            if (canMove(dir)) {
                turnAndMove(dir);
                return true;
            }
            int dist = robot.myLoc.distanceSquaredTo(prevTarget);
            int dist1 = Constants.INF, dist2 = Constants.INF;
            Direction dir1 = dir.rotateRight();
            MapLocation newLoc = robot.myLoc.add(dir1);
            if (canMove(dir1)) dist1 = newLoc.distanceSquaredTo(prevTarget);
            Direction dir2 = dir.rotateLeft();
            newLoc = robot.myLoc.add(dir2);
            if (canMove(dir2)) dist2 = newLoc.distanceSquaredTo(prevTarget);
            if (dist1 < dist && dist1 < dist2) {
                turnAndMove(dir1);
                return true;
            }
            if (dist2 < dist && dist2 < dist1) {
                turnAndMove(dir2);
                return true;
            }
        } catch(Throwable t){
            t.printStackTrace();
        }
        return false;
    }

    //TODO: check remaining cases
    //TODO: move obstacle if can move to obstacle lol
    void checkRotate(Direction dir) throws GameActionException {
        if (rotateRight != null) return;
        Direction dirLeft = dir;
        Direction dirRight = dir;
        int i = 8;
        while (--i >= 0) {
            if (!canMove(dirLeft)) dirLeft = dirLeft.rotateLeft();
            else break;
        }
        i = 8;
        while (--i >= 0){
            if (!canMove(dirRight)) dirRight = dirRight.rotateRight();
            else break;
        }
        int distLeft = robot.myLoc.add(dirLeft).distanceSquaredTo(prevTarget), distRight = robot.myLoc.add(dirRight).distanceSquaredTo(prevTarget);
        if (distRight < distLeft) rotateRight = true;
        else rotateRight = false;
    }

    void checkState(){
        int x,y;
        if (lastObstacleFound == null) {
            x = 61;
            y = 61;
        }
        else{
            x = lastObstacleFound.x;
            y = lastObstacleFound.y;
        }
        int state = (bugPathIndex << 14) | (x << 8) |  (y << 2);
        if (rotateRight != null) {
            if (rotateRight) state |= 1;
            else state |= 2;
        }

        int myLocIdx = Util.getMapLocationAsInt(robot.myLoc);
        if(robot.localMapInfos.getLocalMapInfo(myLocIdx) == null) {
            robot.localMapInfos.setLocalMapInfo(myLocIdx, null, -1, 0);
        }

        if (robot.localMapInfos.getLocalMapInfo(myLocIdx).state == state){
            resetPathfinding();
        }

        robot.localMapInfos.getLocalMapInfo(myLocIdx).state = state;
    }
}
