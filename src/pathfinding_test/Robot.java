package pathfinding_test;

import battlecode.common.*;

import java.util.Random;

public class Robot {
    RobotController rc;
    int mapWidth;
    int mapHeight;
    Team myTeam;
    MapLocation myLoc;
    LocalMapInfoArray localMapInfos = new LocalMapInfoArray();
    Pathfinding pathfinding;
    String indicatorString = "";

    // 1.5k bytecode.
    public Robot(RobotController rc) throws GameActionException {
        mapWidth = rc.getMapWidth();
        mapHeight = rc.getMapHeight();
        this.rc = rc;
        Util.rc = rc;
        Util.robot = this;
        this.myTeam = rc.getTeam();
        pathfinding = new Pathfinding(this);
    }

    public void run() throws GameActionException {
        indicatorString = "";
        myLoc = rc.getLocation();
        if(rc.getType() == UnitType.RAT_KING) {
            if(rc.getRoundNum() > 1) {
                return;
            }
            MapLocation buildTarget = myLoc.translate(0, 2);
            if(rc.canBuildRat(buildTarget)) {
                rc.buildRat(buildTarget);
            }
        } else {
            MapLocation targetLoc = new MapLocation(2, mapHeight - 2);
            updateLocalMap();
            // pathfinding.goTo(targetLoc);
            pathfinding.goToSolo(targetLoc);
        }
    }
    
    public int getMapLocationAsInt(MapLocation loc) {
        return loc.y * mapWidth + loc.x;
    }

    public void updateLocalMap() throws GameActionException {
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();
        MapInfo mi;
        MapLocation mapLoc;
        int mapLocIdx;
        for (int i = 0; i < nearLocInfos.length; i++) {
            mi = nearLocInfos[i];
            mapLoc = mi.getMapLocation();
            mapLocIdx = getMapLocationAsInt(mapLoc);
            LocalMapInfo localMapInfo = localMapInfos.getLocalMapInfo(mapLocIdx);

            if(localMapInfo == null) {
                localMapInfos.setLocalMapInfo(mapLocIdx, mi, -1, 0);
                localMapInfo = localMapInfos.getLocalMapInfo(mapLocIdx);
            }

            localMapInfo.mapInfo = mi;
        }
    }

}