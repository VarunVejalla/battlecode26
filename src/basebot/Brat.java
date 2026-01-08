package basebot;

import battlecode.common.*;

public class Brat extends Robot {

    MapInfo[][] seenMap;

    Navigation navigation;
    MapLocation targetLocation;

    public Brat(RobotController rc) throws GameActionException {
        super(rc);

        seenMap = new MapInfo[this.mapWidth][this.mapHeight];

        navigation = new Navigation(rc, this);
    }

    public void run() throws GameActionException {
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();
        for (MapInfo mi : nearLocInfos) {
            MapLocation mapLoc = mi.getMapLocation();
            seenMap[mapLoc.x][mapLoc.y] = mi;
        }

        if (targetLocation == null) {

            int numRats = 8;

            int xLeftRange, xRightRange, yLeftRange, yRightRange;

            // if you are close enough to the middle of the map you want to explore the full
            // width of that dimension
            if (Math.abs((double) rc.getLocation().x / rc.getMapWidth() - 0.5) < 0.2) {
                xLeftRange = 1;
                xRightRange = rc.getMapWidth();
            } else {
                // Otherwise just explore the half you are in
                if (rc.getLocation().x < rc.getMapWidth() / 2) {
                    xLeftRange = 1;
                    xRightRange = rc.getMapWidth() / 2;
                } else {
                    xLeftRange = rc.getMapWidth() / 2;
                    xRightRange = rc.getMapWidth();
                }
            }
            if (Math.abs((double) rc.getLocation().y / rc.getMapHeight() - 0.5) < 0.2) {
                yLeftRange = 1;
                yRightRange = rc.getMapHeight();
            } else {
                if (rc.getLocation().y < rc.getMapHeight() / 2) {
                    yLeftRange = 1;
                    yRightRange = rc.getMapHeight() / 2;
                } else {
                    yLeftRange = rc.getMapHeight() / 2;
                    yRightRange = rc.getMapHeight();
                }
            }

            int numHorizontalRats, numVerticalRats;

            if (yRightRange - yLeftRange > xRightRange - xLeftRange) {
                numVerticalRats = 4;
                numHorizontalRats = 2;
            } else {
                numHorizontalRats = 2;
                numVerticalRats = 4;
            }

            int id = roundSpawned % numRats;

            targetLocation = new MapLocation(
                    xLeftRange + ((id % numHorizontalRats) * (xRightRange - xLeftRange)) / numHorizontalRats,
                    yLeftRange + ((id / numHorizontalRats) * (yRightRange - yLeftRange)) / numVerticalRats);
        }

        Direction dir = navigation.bugNav(targetLocation);

        if (dir != null && rc.canMove(dir)) {
            rc.move(dir);
        }

        // if (rc.canTurn()) {
        // rc.turn(Constants.directions[roundSpawned%8]);
        // }
        // rc.squeak(67);
    }
}
