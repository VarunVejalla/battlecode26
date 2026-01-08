package basebot;

import battlecode.common.*;

enum SymmetryType {
    HORIZONTAL,
    VERTICAL,
    ROTATIONAL
}
public class Brat extends Robot {

    MapInfo[][] mapInfos;

    SymmetryType[] possibleSymmetries = {SymmetryType.HORIZONTAL, SymmetryType.VERTICAL, SymmetryType.ROTATIONAL};

    Navigation navigation;
    MapLocation targetLocation;

    public Brat(RobotController rc) throws GameActionException {
        super(rc);

        mapInfos = new MapInfo[rc.getMapWidth()][rc.getMapHeight()];

        navigation = new Navigation(rc, this);
    }

    public void testSymmetries(MapInfo[] nearLocInfos) {
        System.out.print("Bytecode before testing: " + Clock.getBytecodesLeft());
        for (int i = 0; i < possibleSymmetries.length; i++) {
            SymmetryType sym = possibleSymmetries[i];
            if (sym == null) continue;

            for (MapInfo mapInfo : nearLocInfos) { //3*22*
                int feature = Util.mapInfo2int(mapInfo);
                MapLocation loc = mapInfo.getMapLocation();
                MapLocation symLoc = Util.applySymmetry(loc, sym);
                MapInfo symMapInfo = mapInfos[symLoc.x][symLoc.y];
                if (symMapInfo == null) continue;
                int symFeature = Util.mapInfo2int(symMapInfo);

                if (feature != symFeature) {
                    possibleSymmetries[i] = null;
                    break;
                }
            }
        }
        System.out.print("Bytecode after testing: " + Clock.getBytecodesLeft());
    }

    public void run() throws GameActionException {
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();

        for (MapInfo mi : nearLocInfos) {
            MapLocation mapLoc = mi.getMapLocation();
            mapInfos[mapLoc.x][mapLoc.y] = mi;
        }

        // testSymmetries(nearLocInfos);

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
    }
}
