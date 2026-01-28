package pathfinding_test;

import battlecode.common.*;

public class BugnavSimple {
    RobotController rc;
    Robot robot;

    static final int IMPASSABLE = 0;
    static final int PASSABLE = 1;
    static final int UNKNOWN = 2;

    BugnavSimple(Robot robot){
        this.robot = robot;
        this.rc = robot.rc;
    }

    int bugPathIndex = 0;

    Boolean rotateRight = null; //if I should rotate right or left
    MapLocation lastObstacleFound = null; //latest obstacle I've found in my way

    int minDistToTarget = Constants.INF; //minimum distance I've been to the enemy while going around an obstacle
    MapLocation minLocationToTarget = null;
    MapLocation prevTarget = null; //previous target

    int[] moveArray;

    final int MIN_DIST_RESET = 3;

    MapLocation bugLoc = null;

    int bytecode1 = 0;
    int bytecode2 = 0;
    int bytecode3 = 0;
    int bytecode4 = 0;
    int bytecode5 = 0;
    int bytecode6 = 0;

    // TODO: Make this work with krats too.
    void update(MapLocation target) throws GameActionException {
        if (!rc.isMovementReady()) return;
        moveArray = new int[9];

        LocalMapInfo info;

        for (Direction dir : Constants.directions){
            MapLocation adjLoc = bugLoc.add(dir);

            if(rc.getLocation().isAdjacentTo(adjLoc) && rc.canMove(rc.getLocation().directionTo(adjLoc))) {
                moveArray[dir.ordinal()] = PASSABLE;
            } else if(!rc.onTheMap(adjLoc)) {
                moveArray[dir.ordinal()] = IMPASSABLE;
            } else {
                // int adjLocMapIdx = MapManager.getMapLocationAsInt(adjLoc);
                int adjLocMapIdx = robot.getMapLocationAsInt(adjLoc);
                info = robot.localMapInfos.getLocalMapInfo(adjLocMapIdx);
                // Dirt is allowed, robots are allowed.
                if(info == null || info.mapInfo == null) {
                    moveArray[dir.ordinal()] = UNKNOWN;
                }
                else if(info.mapInfo.isWall()) {
                    moveArray[dir.ordinal()] = IMPASSABLE;
                } else {
                    moveArray[dir.ordinal()] = PASSABLE;
                }
            }
        }

        moveArray[Direction.CENTER.ordinal()] = PASSABLE;

        // TODO: Pass in the disallowedDirections into BFS.
        // for(Direction dir : disallowedDirections){
        //     moveArray[dir.ordinal()] = IMPASSABLE;
        // }
    }

    boolean canMove(Direction dir){
        return moveArray[dir.ordinal()] != IMPASSABLE;
    }

    boolean moveBugloc(Direction dir) throws GameActionException {
        if(moveArray[dir.ordinal()] == UNKNOWN) {
            return false;
        }

        bugLoc = bugLoc.add(dir);
        return true;
    }

    void resetObstacleAvoidance(){
        lastObstacleFound = null;
        ++bugPathIndex;
        rotateRight = null;
    }

    //clear some of the previous data
    void resetPathfinding(){
        Util.addToIndicatorString("reset!");
        resetObstacleAvoidance();
        minDistToTarget = Constants.INF;
        bugLoc = rc.getLocation();
    }

    public boolean progressBugLoc(MapLocation target) throws GameActionException {
        int startBytecode = Clock.getBytecodeNum();
        //No target? ==> bye!
        if (target == null) {
            Util.logError("Why is target null??");
            return false;
        }

        // different target? ==> previous data does not help!
        if (prevTarget == null || prevTarget.distanceSquaredTo(target) >= MIN_DIST_RESET){
            resetPathfinding();
        }

        // Update data
        prevTarget = target;
        update(target);

        System.out.println("Bytecode 1: " + (Clock.getBytecodeNum() - startBytecode));
        startBytecode = Clock.getBytecodeNum();

        int dist = bugLoc.distanceSquaredTo(target);
        if (dist == 0){
            return false;
        }

        // If I'm at a minimum distance to the target, I'm free!
        if (dist < minDistToTarget){
            resetObstacleAvoidance();
            minDistToTarget = dist;
            minLocationToTarget = bugLoc;
        }

        System.out.println("Bytecode 2: " + (Clock.getBytecodeNum() - startBytecode));
        startBytecode = Clock.getBytecodeNum();

        // Try going directly to the target.
        if (lastObstacleFound == null){
            // Try moving forwards.
            Direction dir = bugLoc.directionTo(prevTarget);
            if (canMove(dir)) {
                if(moveBugloc(dir)) {
                    Util.addToIndicatorString("Greedy move worked!");
                    minDistToTarget = bugLoc.distanceSquaredTo(target);
                    minLocationToTarget = bugLoc;
                    return true;
                }
                return false;
            }

            // Try movin left or right if it improves our distance to the goal.
            Direction dir1 = dir.rotateRight(); Direction dir2 = dir.rotateLeft();
            int dist1 = canMove(dir1) ? bugLoc.add(dir1).distanceSquaredTo(prevTarget) : Constants.INF;
            int dist2 = canMove(dir2) ? bugLoc.add(dir2).distanceSquaredTo(prevTarget) : Constants.INF;

            if (dist1 < dist && dist1 < dist2) {
                if(moveBugloc(dir1)) {
                    Util.addToIndicatorString("Greedy move worked!");
                    minDistToTarget = bugLoc.distanceSquaredTo(target);
                    minLocationToTarget = bugLoc;
                    return true;
                }
                return false;
            }
            else if (dist2 < dist && dist2 < dist1) {
                if(moveBugloc(dir2)) {
                    Util.addToIndicatorString("Greedy move worked!");
                    minDistToTarget = bugLoc.distanceSquaredTo(target);
                    minLocationToTarget = bugLoc;
                    return true;
                }
                return false;
            }
            checkRotate();
        }

        System.out.println("Bytecode 3: " + (Clock.getBytecodeNum() - startBytecode));
        startBytecode = Clock.getBytecodeNum();

        // If there's an obstacle I try to go around it [until I'm free] instead of going to the target directly
        Direction dirToObs = (lastObstacleFound == null) ? bugLoc.directionTo(prevTarget) : bugLoc.directionTo(lastObstacleFound);
        rc.setIndicatorDot(bugLoc.add(dirToObs), 0, 255, 0);

        // I rotate clockwise or counterclockwise (depends on 'rotateRight'). If I try to go out of the map I change the orientation
        // Note that we have to try at most 16 times since we can switch orientation in the middle of the loop. (It can be done more efficiently)
        int i = 16;
        while (i-- > 0) {
            if (canMove(dirToObs)) {
                Util.addToIndicatorString("Tryna move towards obstacle dist");
                System.out.println("Bytecode 4 (" + (16 - i) + "): " + (Clock.getBytecodeNum() - startBytecode));
                startBytecode = Clock.getBytecodeNum();
                return moveBugloc(dirToObs);
            }

            // If newLoc is off the map, change rotation direction
            MapLocation newLoc = bugLoc.add(dirToObs);
            if (!rc.onTheMap(newLoc)) {
                rotateRight = !rotateRight;
            }

            // If I could not go in that direction and it was not outside of the map, then this is the latest obstacle found
            else {
                lastObstacleFound = newLoc;
            }

            dirToObs = rotateRight ? dirToObs.rotateRight() : dirToObs.rotateLeft();
        }

        System.out.println("Bytecode 4: " + (Clock.getBytecodeNum() - startBytecode));
        startBytecode = Clock.getBytecodeNum();

        return true;
    }

    void checkRotate() throws GameActionException {
        Direction dirLeft = bugLoc.directionTo(prevTarget);
        Direction dirRight = bugLoc.directionTo(prevTarget);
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
        int distLeft = bugLoc.add(dirLeft).distanceSquaredTo(prevTarget), distRight = bugLoc.add(dirRight).distanceSquaredTo(prevTarget);
        if (distRight < distLeft) rotateRight = true;
        else rotateRight = false;
    }
}
