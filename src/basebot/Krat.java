package basebot;

import battlecode.common.*;

public class Krat extends Robot{
    public Krat(RobotController rc) throws GameActionException{
        super(rc);
    }

    public void run() throws GameActionException {
        rc.setIndicatorString("Global Cheese Count: " + rc.getGlobalCheese());
        MapLocation buildLoc;

        for(Direction dir : Constants.directions) {
            buildLoc = myLoc.add(dir).add(dir); // rat king is 3x3
            if(rc.canBuildRat(buildLoc) && rc.getCurrentRatCost() < 30){ // cheese economy is scarce
                rc.buildRat(buildLoc);
            }
        }
    }
}
