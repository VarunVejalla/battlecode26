package explore2;

import battlecode.common.*;

public class BugPathing {
    RobotController rc;
    Robot robot;

    static final int IMPASSABLE = 0;
    static final int PASSABLE = 1;

    BugPathing(RobotController rc, Robot robot){
        this.rc = rc;
        this.robot = robot;
    }

    MapLocation bugTarget = null;
    int bugPathIndex = 0;

    Boolean rotateRight = null; //if I should rotate right or left
    MapLocation lastObstacleFound = null; //latest obstacle I've found in my way

    MapLocation lastCurrent = null;
    int minDistToTarget = Constants.INF; //minimum distance I've been to the enemy while going around an obstacle
    MapLocation minLocationToTarget = null;

    int[] moveArray = new int[9];;

    MapLocation prevTarget = null; //previous target

    int turnsMovingToObstacle = 0;
    final int MAX_TURNS_MOVING_TO_OBSTACLE = 2;
    final int MIN_DIST_RESET = 3;

    boolean canMove(Direction dir){
        return moveArray[dir.ordinal()] != IMPASSABLE;
    }

    void debug(String msg) {
        if(Constants.DEBUG_BUGPATH) {
            System.out.println(msg);
            Util.addToIndicatorString(msg);
        }
    }

    //clear some of the previous data
    void resetPathfinding(){
        debug("reset!");
        lastObstacleFound = null;
        minDistToTarget = Constants.INF;
        ++bugPathIndex;
        turnsMovingToObstacle = 0;
    }

    void softReset(MapLocation target){
        debug("soft reset!");
        if (minLocationToTarget != null) minDistToTarget = minLocationToTarget.distanceSquaredTo(target);
        else resetPathfinding();
    }

    boolean updateMoveArray(MapLocation centerLoc) {
        for (Direction dir : Constants.directions){
            MapLocation adjLoc = centerLoc.add(dir);
            if(!rc.onTheMap(adjLoc)) {
                moveArray[dir.ordinal()] = IMPASSABLE;
                continue;
            }

            int adjLocMapIdx = Util.getMapLocationAsInt(adjLoc);
            moveArray[dir.ordinal()] = (robot.localMapInfos[adjLocMapIdx] != null && robot.localMapInfos[adjLocMapIdx].mapInfo != null && robot.localMapInfos[adjLocMapIdx].mapInfo.isWall()) ? IMPASSABLE : PASSABLE;
        }

        moveArray[Direction.CENTER.ordinal()] = PASSABLE;
        return true;
    }

    void moveBugTarget(Direction dir) {
        bugTarget = bugTarget.add(dir);
        Util.addToIndicatorString("BT: " + bugTarget);
    }

    void updateBugTarget() throws GameActionException {
        // Update data
        updateMoveArray(bugTarget);
        checkState(bugTarget);

        int dist = bugTarget.distanceSquaredTo(prevTarget);

        // If I'm at a minimum distance to the target, I'm free!
        if (dist < minDistToTarget){
            debug("resetting on " + dist + " < " + minDistToTarget);
            resetPathfinding();
            minDistToTarget = dist;
            minLocationToTarget = bugTarget;
        }

        // If there's an obstacle I try to go around it [until I'm free] instead of going to the target directly
        Direction dir = bugTarget.directionTo(prevTarget);
        if (lastObstacleFound == null){
            if (tryGreedyMove()){
                debug("No obstacle and could move greedily :)");
                resetPathfinding();
                return;
            }
        }
        else{
            dir = bugTarget.directionTo(lastObstacleFound);
        }

        Util.addToIndicatorString("LOF: " + lastObstacleFound);

        if (canMove(dir)){
            moveBugTarget(dir);
            if (lastObstacleFound != null) {
                turnsMovingToObstacle++;
                lastObstacleFound = bugTarget.add(dir);
                if (turnsMovingToObstacle >= MAX_TURNS_MOVING_TO_OBSTACLE){
                    resetPathfinding();
                } else if (!rc.onTheMap(lastObstacleFound)){
                    resetPathfinding();
                }
            }
            return;
        } else turnsMovingToObstacle = 0;

        checkRotate(dir);

        debug(rotateRight + " " + dir.name());

        // I rotate clockwise or counterclockwise (depends on 'rotateRight'). If I try to go out of the map I change the orientation
        // Note that we have to try at most 16 times since we can switch orientation in the middle of the loop. (It can be done more efficiently)
        int i = 16;
        while (i-- > 0) {
            Util.addToIndicatorString("CD: " + dir);
            if (canMove(dir)) {
                Util.addToIndicatorString("Dir: " + dir + ", lastObstacleFound: " + lastObstacleFound);
                moveBugTarget(dir);
                return;
            }
            MapLocation newLoc = bugTarget.add(dir);
            if (!rc.onTheMap(newLoc)) rotateRight = !rotateRight;
                //If I could not go in that direction and it was not outside of the map, then this is the latest obstacle found
            else lastObstacleFound = newLoc;
            if (rotateRight) dir = dir.rotateRight();
            else dir = dir.rotateLeft();
        }

        if  (canMove(dir)){
            moveBugTarget(dir);
            return;
        }

        if (Constants.DEBUG_BUGPATH) rc.setIndicatorLine(rc.getLocation(), prevTarget, 0, 0, 255);
    }


    boolean tryGreedyMove(){
        try {
            Direction dir = bugTarget.directionTo(prevTarget);
            if (canMove(dir)) {
                moveBugTarget(dir);
                return true;
            }
            int dist = bugTarget.distanceSquaredTo(prevTarget);
            int dist1 = Constants.INF, dist2 = Constants.INF;
            Direction dir1 = dir.rotateRight();
            MapLocation newLoc = bugTarget.add(dir1);
            if (canMove(dir1)) dist1 = newLoc.distanceSquaredTo(prevTarget);
            Direction dir2 = dir.rotateLeft();
            newLoc = bugTarget.add(dir2);
            if (canMove(dir2)) dist2 = newLoc.distanceSquaredTo(prevTarget);
            if (dist1 < dist && dist1 < dist2) {
                Util.addToIndicatorString("CDIR 1");
                moveBugTarget(dir1);
                return true;
            }
            if (dist2 < dist && dist2 < dist1) {
                Util.addToIndicatorString("CDIR 2");
                moveBugTarget(dir2);
                return true;
            }
        } catch(Throwable t){
            t.printStackTrace();
        }
        Util.addToIndicatorString("GREEDY FAILED");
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
        int distLeft = bugTarget.add(dirLeft).distanceSquaredTo(prevTarget), distRight = bugTarget.add(dirRight).distanceSquaredTo(prevTarget);
        Util.addToIndicatorString("DL: " + distLeft + ", DR: " + distRight);
        if (distRight < distLeft) rotateRight = true;
        else if(distLeft < distRight) rotateRight = false;
        else if (robot.rng.nextBoolean()) rotateRight = true;
        else rotateRight = false;
    }

    void checkState(MapLocation loc){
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

        int locIdx = Util.getMapLocationAsInt(loc);
        if(robot.localMapInfos[locIdx] == null) {
            robot.localMapInfos[locIdx] = new LocalMapInfo(null, -1, 0);
        }

        if (robot.localMapInfos[locIdx].state == state){
            resetPathfinding();
        }

        robot.localMapInfos[locIdx].state = state;
    }
}
