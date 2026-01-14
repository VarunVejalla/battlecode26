package test;

import battlecode.common.*;

import java.util.Random;

import basebot.Comms;

enum SymmetryType {
    HORIZONTAL,
    VERTICAL,
    ROTATIONAL
}

// enum SectorStatus {
//     UNEXPLORED,
//     EXPLORED,
//     CHEESE_MINE,
//     GOT_NEW_INFO // Only used temporarily in Brat.java.
// }

public class Robot {
    RobotController rc;
    Navigation nav;
    SharedArrayComms sharedComms;
    SqueakingComms squeakingComms;
    MapLocation myLoc; // current loc of robot
    MapInfo myLocInfo;
    int mapWidth, mapHeight;
    Random rng;
    String indicatorString = "";
    Team myTeam;
    Team oppTeam;
    int roundSpawned;
    SymmetryType[] possibleSymmetries = {SymmetryType.HORIZONTAL, SymmetryType.VERTICAL, SymmetryType.ROTATIONAL};
    boolean symmetryDetermined = false;
    // SectorStatus[] sectorStatuses; // indexed by sector id
    // Sector statuses: bit of 1 corresponds to that cell being explored, bit of 0 unexplored. If the sector is -1, then there is a cheese mine there.
    // 0 1 2
    // 3 4 5
    // 6 7 8
    int numSectors;
    int[] seenStatuses;
    boolean[] sectorStatusesGloballyUpdated;
    boolean allSectorsExplored = false;
    int[] sectorStatusesBuffer;
    int[] sectorStatusesBufferGloballyUpdated;

    public Robot(RobotController rc) throws GameActionException {
        this.rc = rc;
        Util.rc = rc;
        Util.robot = this;
        Unrolled.rc = rc;
        Unrolled.robot = this;
        myTeam = rc.getTeam();
        oppTeam = rc.getTeam().opponent();
        this.nav = new Navigation(rc, this);
        this.sharedComms = new SharedArrayComms(rc, this);
        this.squeakingComms = new SqueakingComms(rc, this);
        rng = new Random(rc.getID()); // seed the random number generator with the id of the bot
        roundSpawned = rc.getRoundNum();
        this.myLoc = rc.getLocation();
        mapWidth = rc.getMapWidth();
        mapHeight = rc.getMapHeight();
        // TODO: Might need to add 1 to width / height (or ceil these divisions) to account for maps that aren't multiples of 3.
        numSectors = (mapWidth / Constants.SECTOR_WIDTH) * (mapHeight / Constants.SECTOR_HEIGHT);
        seenStatuses = new int[numSectors];
        sectorStatusesGloballyUpdated = new boolean[numSectors];
        sectorStatusesBuffer = new int[numSectors / 5 + 1]; // +1 for ceiling
        sectorStatusesBufferGloballyUpdated = new int[numSectors / 5 + 1]; // +1 for ceiling
    }

    // Takes up ~4.5k bytecode rn.
    public void run() throws GameActionException {
        indicatorString = "";
        myLoc = rc.getLocation();
        sharedComms.updateBuffer();
        sharedComms.updateSymmetryInfo();
        int numPossSymmetries = (possibleSymmetries[0] != null ? 1 : 0) +
                       (possibleSymmetries[1] != null ? 1 : 0) +
                       (possibleSymmetries[2] != null ? 1 : 0);
        symmetryDetermined = (numPossSymmetries <= 1);
        sharedComms.updateMySectorInfo();
        Util.addToIndicatorString("SYM: " + getPossibleSymmetriesString());
    }


    public void tryPickupAdjacentCheese() throws GameActionException {
        for(Direction dir : Direction.values()) {
            MapLocation adjLoc = rc.getLocation().add(dir);
            if(rc.canPickUpCheese(adjLoc)) {
                rc.pickUpCheese(adjLoc);
            }
        }
    }

    public String getPossibleSymmetriesString() {
        String sb = "";
        for (SymmetryType sym : possibleSymmetries) {
            if (sym != null) {
                if(sb.length() > 0){ 
                    sb += ", ";
                }
                sb += sym.toString();
            }
        }
        return sb;
    }

}