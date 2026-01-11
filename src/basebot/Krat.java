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

    int kratIndex = -1;

    public Krat(RobotController rc) throws GameActionException{
        super(rc);
        for (int i = 0; i < 5; i++) {
            if (comms.getTeamKratLoc(i) == null) {
                comms.writeTeamKratLoc(this.myLoc, i);
                comms.commitWrite();
                kratIndex = i;
                break;
            }
        }
        if(kratIndex == -1){
            System.out.println("No available krat index!");
            Util.addToIndicatorString("NAKI");
            rc.resign(); // should never happen
        }
    }

    public void run() throws GameActionException {
        super.run();

        // Comms functions.
        // TODO: Filter out squeaks from opposing team.
        Message[] incomingSqueaks = rc.readSqueaks(rc.getRoundNum() - 1);
        for (Message msg : incomingSqueaks) {
            comms.updateSymmetryInfo(msg.getBytes(), possibleSymmetries);
        }

        comms.writeSymmetryInfoSharedArray(possibleSymmetries);
        comms.writeTeamKratLoc(this.myLoc, kratIndex);
        comms.commitWrite();

        // Building functions.
        Util.addToIndicatorString("GCC: " + rc.getGlobalCheese());
        MapLocation buildLoc;

        for(MapLocation relLoc : relativeBuildLocs){
            buildLoc = myLoc.translate(relLoc.x, relLoc.y);
            if(rc.canBuildRat(buildLoc) && rc.getCurrentRatCost() < 30){ // cheese economy is scarce
                rc.buildRat(buildLoc);
            }
        }
    }

}
