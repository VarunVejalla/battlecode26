package ogbasebot5;

import battlecode.common.*;

public class Fuzzynav {
    
    RobotController rc;
    Robot robot;

    public Fuzzynav(RobotController rc, Robot robot) {
        this.rc = rc;
        this.robot = robot;
    }

    public Direction goTo(MapLocation targetLoc) throws GameActionException {
        Util.addToIndicatorString("FZ" + targetLoc.toString());

        Direction targetDir = rc.getLocation().directionTo(targetLoc);
        Direction[] dirOrder = {targetDir,
                              targetDir.rotateLeft(),
                              targetDir.rotateRight(),
                              targetDir.rotateLeft().rotateLeft(),
                              targetDir.rotateRight().rotateRight()};

        Direction bestDir = null;
        int bestHeuristic = Integer.MAX_VALUE;

        Direction[] unsenseable = new Direction[dirOrder.length];
        Direction bestDirUnsenseable = null;
        int bestHeuristicUnsenseable = Integer.MAX_VALUE;

        for (int i = dirOrder.length; i-- > 0;) {
            Direction dir = dirOrder[i];
            MapLocation newLoc = robot.myLoc.add(dir);

            int numMoves = Util.minMovesToReach(newLoc, targetLoc);
            int distanceSquared = newLoc.distanceSquaredTo(targetLoc);
            int heuristic = numMoves * 10000 + distanceSquared; // prioritize num moves over distance

            if(!rc.onTheMap(newLoc)){
                continue;
            }

            if (dir != Direction.CENTER && !rc.canSenseLocation(newLoc)) {
                unsenseable[i] = dir;
                if(heuristic < bestHeuristicUnsenseable) {
                    bestHeuristicUnsenseable = heuristic;
                    bestDirUnsenseable = dir;
                }
                continue;
            }

            if (!rc.sensePassability(newLoc)) {
                continue;
            }

            if(heuristic < bestHeuristic) {
                bestHeuristic = heuristic;
                bestDir = dir;
            }
        }

        if(bestDir != null){
            if(rc.getDirection() != bestDir){
                Util.addToIndicatorString("FZN TURN: " + bestDir);
            } else{
                Util.addToIndicatorString("FZN FWD");
            }
            return bestDir;
        } else if(bestDirUnsenseable != null){
            Util.addToIndicatorString("FZN UNS: " + bestDirUnsenseable);
            return bestDirUnsenseable;
        } else {
            System.out.println("FUZZY NAV FAILED TO FIND A MOVE DIRECTION");
            Util.addToIndicatorString("FZN STUCK: " + targetLoc.toString());
        }
        return null;

    }

}
