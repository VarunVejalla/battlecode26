package explore2;

import battlecode.common.*;

public class CombinedNav {

    RobotController rc;
    Robot robot;

    BugPathing bugpathing;
    MapLocation targetLoc = null;

    CombinedNav(RobotController rc, Robot robot){
        this.rc = rc;
        this.robot = robot;
        this.bugpathing = new BugPathing(rc, robot);
        this.bugpathing.bugTarget = rc.getLocation();
    }

    void turnAndMove(Direction dir) throws GameActionException {
        Util.addToIndicatorString("Trying to move " + dir);
        if (dir == Direction.CENTER) return;
        if (rc.canTurn() && rc.getDirection() != dir) rc.turn(dir);
        MapLocation adjLoc = rc.getLocation().add(dir);
        if(rc.canRemoveDirt(adjLoc)) {
            rc.removeDirt(adjLoc);
        }
        if(rc.canMove(dir)){
            rc.move(dir);
        }
    }

    boolean surroundingsKnown(MapLocation loc) {
        for (Direction dir : Constants.directions) {
            MapLocation checkLoc = loc.add(dir);
            if(!rc.onTheMap(checkLoc)){
                continue;
            }
            int idx = Util.getMapLocationAsInt(checkLoc);
            if (robot.localMapInfos[idx] == null || robot.localMapInfos[idx].mapInfo == null) {
                return false;
            }
        }
        return true;
    }

    void goTo(MapLocation loc) throws GameActionException {
        if (targetLoc == null || targetLoc.distanceSquaredTo(loc) >= bugpathing.MIN_DIST_RESET) {
            bugpathing.resetPathfinding();
            bugpathing.bugTarget = rc.getLocation();
        } else if(!targetLoc.equals(loc)) {
            bugpathing.softReset(loc);
        }
        targetLoc = loc;
        bugpathing.prevTarget = loc;

        while((bugpathing.bugTarget.equals(rc.getLocation()) || surroundingsKnown(bugpathing.bugTarget)) && !bugpathing.bugTarget.equals(targetLoc)) {
            MapLocation prevBugTarget = bugpathing.bugTarget;
            bugpathing.updateBugTarget();
            rc.setIndicatorLine(prevBugTarget, bugpathing.bugTarget, 255, 0, 0);
        }

        rc.setIndicatorDot(bugpathing.bugTarget, 0, 255, 0);
        // TODO: BFS here
        Direction dirToBugTarget = rc.getLocation().directionTo(bugpathing.bugTarget);
        turnAndMove(dirToBugTarget);

        rc.setIndicatorLine(rc.getLocation(), targetLoc, 0, 0, 255);

    }
}
