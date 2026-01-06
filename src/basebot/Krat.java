package basebot;

import battlecode.common.*;

public class Krat extends Robot{
    public Krat(RobotController rc) throws GameActionException{
        super(rc);
    }

    public void run() throws GameActionException {
        for(Direction dir : Constants.directions){
            MapLocation buildLoc = myLoc.add(dir);
            if(rc.canBuildRat(buildLoc)){
                rc.buildRat(buildLoc);
            }
        }
    }


}
