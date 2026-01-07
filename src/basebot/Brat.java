package basebot;

import battlecode.common.*;

public class Brat extends Robot{

    MapInfo[][] seenMap;
    
    public Brat(RobotController rc) throws GameActionException{
        super(rc);
        seenMap = new MapInfo[this.mapWidth][this.mapHeight];
    }

    public void run() throws GameActionException {
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();
        for (MapInfo mi : nearLocInfos) {
            MapLocation mapLoc = mi.getMapLocation();
            seenMap[mapLoc.x][mapLoc.y] = mi;
        }
        // if (rc.canTurn()) {
        //     rc.turn(Constants.directions[roundSpawned%8]);
        // }
        // rc.squeak(67);
    }
}
