package basebot;

import battlecode.common.*;

public class Bugnav {
    RobotController rc;
    Robot robot;

    static int H,W;
    static final int IMPASSABLE = 0;
    static final int PASSABLE = 1;
    static final int DIRT = 2;

    Bugnav(RobotController rc, Robot robot){
        this.rc = rc;
        H = rc.getMapHeight(); W = rc.getMapWidth();
        states = new int[W][H];
    }

    int bugPathIndex = 0;

    Boolean rotateRight = null; //if I should rotate right or left
    //Boolean rotateRightAux = null;
    MapLocation lastObstacleFound = null; //latest obstacle I've found in my way

    MapLocation lastCurrent = null;
    int minDistToTarget = Constants.INF; //minimum distance I've been to the enemy while going around an obstacle
    MapLocation minLocationToTarget = null;
    MapLocation prevTarget = null; //previous target
    Direction[] dirs = Direction.values();
    //HashSet<Integer> states = new HashSet<>();

    int[][] states;

    MapLocation myLoc;
    int[] moveArray;
    int round;

    int turnsMovingToObstacle = 0;
    final int MAX_TURNS_MOVING_TO_OBSTACLE = 2;
    final int MIN_DIST_RESET = 3;

    void update(){
        if (!rc.isMovementReady()) return;
        moveArray = new int[9];
        myLoc = rc.getLocation();
        round = rc.getRoundNum();

        for (Direction dir : Constants.directions){
            if (rc.canMove(dir)) moveArray[dir.ordinal()] = PASSABLE;
            else {
                moveArray[dir.ordinal()] = IMPASSABLE;
                // TODO: can add logic for other stuff here

                // MapLocation newLoc = myLoc.add(dir); 
                // if (!rc.onTheMap(newLoc)){
                //     moveArray[dir.ordinal()] = IMPASSABLE;
                //     continue;
                // }
                // RobotInfo r = rc.senseRobotAtLocation(newLoc);
                // if (r == null) movementTypes[dir.ordinal()] = FILL_PASSABLE;
                // else movementTypes[dir.ordinal()] = IMPASSABLE;
            }
        }
        moveArray[Direction.CENTER.ordinal()] = PASSABLE;
    }

    boolean canMove(Direction dir){
        return moveArray[dir.ordinal()] != IMPASSABLE;
    }

    void turnAndMove(Direction dir) throws GameActionException {
        if (dir == Direction.CENTER) return;
        if (rc.canTurn()) rc.turn(dir);
        rc.move(dir);
    }

    void move(Direction dir) throws GameActionException {
        if (dir == Direction.CENTER) return;
        rc.move(dir);
    }

    void debugMovement(){
        try{
            for (Direction dir : dirs){
                MapLocation newLoc = myLoc.add(dir);
                if (rc.canSenseLocation(newLoc) && canMove(dir)) rc.setIndicatorDot(newLoc, 0, 0, 255);
            }
        } catch (Throwable t){
            t.printStackTrace();
        }
    }

    void goTo(MapLocation target){

        // Robot.bytecodeDebug += "BC_BUG_BEGIN = " + Clock.getBytecodeNum() + " ";

        //No target? ==> bye!
        if (!rc.isMovementReady()) return;
        if (target == null) target = rc.getLocation();
        //if (Constants.DEBUG == 1)
        //rc.setIndicatorLine(rc.getLocation(), target, 255, 0, 255);

        update();
        //if (target == null) return;


        //different target? ==> previous data does not help!
        if (prevTarget == null){
            if (Constants.DEBUG_BUGPATH == 1) System.out.println("Previous target is null! reset!");
            resetPathfinding();
            rotateRight = null;
            //rotateRightAux = null;
        }


        else {
            int distTargets = target.distanceSquaredTo(prevTarget);
            if (distTargets > 0) {
                if (Constants.DEBUG_BUGPATH == 1) System.out.println("Different target!! Reset!");
                if (distTargets >= MIN_DIST_RESET){
                    rotateRight = null;
                    //rotateRightAux = null;
                    resetPathfinding();
                }
                else{
                    if (Constants.DEBUG_BUGPATH == 1) System.out.println("Different target!! Soft Reset!");
                    softReset(target);
                }
            }
        }

        // Robot.bytecodeDebug += "BC_BUG_1 = " + Clock.getBytecodeNum() + " ";

        //Update data
        prevTarget = target;

        checkState();
        myLoc = rc.getLocation();

        // Robot.bytecodeDebug += "BC_BUG_12 = " + Clock.getBytecodeNum() + " ";


        int d = myLoc.distanceSquaredTo(target);
        if (d == 0){
            return;
        }

        //If I'm at a minimum distance to the target, I'm free!
        if (d < minDistToTarget){
            if (Constants.DEBUG_BUGPATH == 1) System.out.println("resetting on d < mindist");
            resetPathfinding();
            minDistToTarget = d;
            minLocationToTarget = myLoc;
        }

        //If there's an obstacle I try to go around it [until I'm free] instead of going to the target directly
        Direction dir = myLoc.directionTo(target);
        if (lastObstacleFound == null){
            if (tryGreedyMove()){
                if (Constants.DEBUG_BUGPATH == 1) System.out.println("No obstacle and could move greedily :)");
                resetPathfinding();
                return;
            }
        }
        else{
            dir = myLoc.directionTo(lastObstacleFound);
            //rc.setIndicatorDot(lastObstacleFound, 0, 255, 0);
            //if (lastCurrent != null) rc.setIndicatorDot(lastCurrent, 255, 0, 0);
        }

        // Robot.bytecodeDebug += "BC_BUG_2 = " + Clock.getBytecodeNum() + " ";

        try {

            if (canMove(dir)){
                turnAndMove(dir);
                if (lastObstacleFound != null) {
                    if (Constants.DEBUG_BUGPATH == 1) System.out.println("Could move to obstacle?!");
                    ++turnsMovingToObstacle;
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

            //I rotate clockwise or counterclockwise (depends on 'rotateRight'). If I try to go out of the map I change the orientation
            //Note that we have to try at most 16 times since we can switch orientation in the middle of the loop. (It can be done more efficiently)
            int i = 16;
            while (i-- > 0) {
                if (canMove(dir)) {
                    move(dir);
                    // Robot.bytecodeDebug += "BC_BUG_END = " + i + " " + Clock.getBytecodeNum() + " ";
                    return;
                }
                MapLocation newLoc = myLoc.add(dir);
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
            //if (rotateRightAux != null) return false;
            MapLocation myLoc = rc.getLocation();
            Direction dir = myLoc.directionTo(prevTarget);
            if (canMove(dir)) {
                turnAndMove(dir);
                return true;
            }
            int dist = myLoc.distanceSquaredTo(prevTarget);
            int dist1 = Constants.INF, dist2 = Constants.INF;
            Direction dir1 = dir.rotateRight();
            MapLocation newLoc = myLoc.add(dir1);
            if (canMove(dir1)) dist1 = newLoc.distanceSquaredTo(prevTarget);
            Direction dir2 = dir.rotateLeft();
            newLoc = myLoc.add(dir2);
            if (canMove(dir2)) dist2 = newLoc.distanceSquaredTo(prevTarget);
            if (dist1 < dist && dist1 < dist2) {
                //rotateRightAux = true;
                turnAndMove(dir1);
                return true;
            }
            if (dist2 < dist && dist2 < dist1) {
                ;//rotateRightAux = false;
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
        int distLeft = myLoc.add(dirLeft).distanceSquaredTo(prevTarget), distRight = myLoc.add(dirRight).distanceSquaredTo(prevTarget);
        if (distRight < distLeft) rotateRight = true;
        else rotateRight = false;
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
        /*if (rc.getType() == RobotType.AMPLIFIER){
            resetPathfinding();
            return;
        }*/
        if (Constants.DEBUG_BUGPATH == 1) System.out.println("soft reset!");
        if (minLocationToTarget != null) minDistToTarget = minLocationToTarget.distanceSquaredTo(target);
        else resetPathfinding();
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
        if (states[myLoc.x][myLoc.y] == state){
            resetPathfinding();
        }

        states[myLoc.x][myLoc.y] = state;
    }
}
