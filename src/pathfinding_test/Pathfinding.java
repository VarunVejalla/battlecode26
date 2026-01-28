package pathfinding_test;

import battlecode.common.*;

public class Pathfinding {

    RobotController rc;
    Robot robot;

    BugnavSimple bugnav_lookahead;
    BugnavSolo bugnav_solo;

    public Pathfinding(Robot robot) {
        this.robot = robot;
        this.rc = robot.rc;
        bugnav_lookahead = new BugnavSimple(robot);
        bugnav_solo = new BugnavSolo(robot);
    }

    // disallowed not used rn.
    public void goTo(MapLocation target, Direction[] disallowed) throws GameActionException {
        int bytecodeStart = Clock.getBytecodeNum();
        int numIterations = 1;
        // 7-800 bytecode per iteration
        while(bugnav_lookahead.progressBugLoc(target)) {
            System.out.println("Updated for round " + rc.getRoundNum() + ", bugLoc: " + bugnav_lookahead.bugLoc);
            numIterations++;
        };
        int numBytecodeTaken = Clock.getBytecodeNum() - bytecodeStart;
        rc.setIndicatorDot(bugnav_lookahead.bugLoc, 255, 0, 0);
        System.out.println("Bytecode taken: " + numBytecodeTaken + " for " + numIterations + " iterations.");
        fuzzyBFS(bugnav_lookahead.bugLoc);
        // rc.resign();
    }

    public void goToSolo(MapLocation target) throws GameActionException {
        bugnav_solo.goTo(target);
    }

    public void tryMove(Direction dir) throws GameActionException{
        if(rc.canMove(dir)) {
            if(rc.canTurn() && rc.getDirection() != dir) {
                rc.turn(dir);
            }
            if(rc.getDirection() == dir) {
                rc.moveForward();
            } else {
                rc.move(dir);
            }
        }
    }

    public void fuzzyBFS(MapLocation target) throws GameActionException {
        Direction targetDir = rc.getLocation().directionTo(target);
        Direction[] dirsToTry = {
            targetDir,
            targetDir.rotateLeft(),
            targetDir.rotateRight(),
            targetDir.rotateLeft().rotateLeft(),
            targetDir.rotateRight().rotateRight()
        };
        for(Direction dir : dirsToTry) {
            tryMove(dir);
            if(!rc.isMovementReady()) {
                return;
            }
        }
    }

    public void goTo(MapLocation target) throws GameActionException {
        goTo(target, new Direction[0]);
    }
}