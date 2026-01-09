package basebot;

import battlecode.common.*;
import battlecode.schema.RobotType;

public class Krat extends Robot{
    final static MapLocation[] relativeBuildLocs = {
            new MapLocation(-3, 0),
            new MapLocation(3, 0),
            new MapLocation(0, -3),
            new MapLocation(0, 3),
            new MapLocation(-2, -2),
            new MapLocation(-2, -1),
            new MapLocation(-2, 0),
            new MapLocation(-2, 1),
            new MapLocation(-2, 2),
            new MapLocation(-1, 2),
            new MapLocation(0, 2),
            new MapLocation(1, 2),
            new MapLocation(2, 2),
            new MapLocation(2, 1),
            new MapLocation(2, 0),
            new MapLocation(2, -1),
            new MapLocation(2, -2),
            new MapLocation(1, -2),
            new MapLocation(0, -2),
            new MapLocation(-1, -2)
    };


    public Krat(RobotController rc) throws GameActionException{
        super(rc);
        int KratID;
        for (int i=0; i<5; i++) {
            if (comms.getTeamKratLoc(i) == null) {
                comms.writeTeamKratLoc(this.myLoc, i);
                comms.commitWrite();
                KratID = i;
                break;
            }
        }
    }

    public void run() throws GameActionException {
        super.run();
        Util.addToIndicatorString("Global Cheese Count: " + rc.getGlobalCheese());
        MapLocation buildLoc;

        for(MapLocation relLoc : relativeBuildLocs){
            buildLoc = myLoc.translate(relLoc.x, relLoc.y);
            if(rc.canBuildRat(buildLoc) && rc.getCurrentRatCost() < 30){ // cheese economy is scarce
                rc.buildRat(buildLoc);
            }
        }
    }

}
