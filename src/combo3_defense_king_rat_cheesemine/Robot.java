package combo3_defense_king_rat_cheesemine;

import battlecode.common.*;

import java.util.Random;

enum SymmetryType {
    HORIZONTAL,
    VERTICAL,
    ROTATIONAL
}

class LocalMapInfo {
    MapInfo mapInfo;
    int symInfo;
    int state; // Used in bugnav

    public LocalMapInfo(MapInfo mapInfo, int symInfo, int state) {
        this.mapInfo = mapInfo;
        this.symInfo = symInfo;
        this.state = state;
    }
}

public class Robot {
    RobotController rc;
    Navigation nav;
    SharedArrayComms sharedComms;
    SqueakingComms squeakingComms;
    MapLocation myLoc; // current loc of robot
    MapInfo myLocInfo;
    int mapWidth, mapHeight;
    static Random rng;
    String indicatorString = "";
    Team myTeam;
    Team oppTeam;
    int roundSpawned;
    SymmetryType[] possibleSymmetries = {SymmetryType.HORIZONTAL, SymmetryType.VERTICAL, SymmetryType.ROTATIONAL};
    boolean symmetryDetermined = false;
    LocalMapInfo[] localMapInfos; 
    // Sector statuses: bit of 1 corresponds to that cell being explored, bit of 0 unexplored. If the sector is -1, then there is a cheese mine there.
    // 0 1 2
    // 3 4 5
    // 6 7 8
    int numSectors;
    int[] seenStatuses;
    int[] sectorStatusesBuffer;
    int[] sectorStatusesBufferGloballyUpdated;
    int total_squares;

    // 4.7k bytecode.
    public Robot(RobotController rc) throws GameActionException {
        mapWidth = rc.getMapWidth();
        mapHeight = rc.getMapHeight();
        this.rc = rc;
        Util.rc = rc;
        Util.robot = this;
        myTeam = rc.getTeam();
        oppTeam = rc.getTeam().opponent();
        localMapInfos = new LocalMapInfo[rc.getMapWidth() * rc.getMapHeight()]; // 3600 bytecode
        this.nav = new Navigation(rc, this);
        this.sharedComms = new SharedArrayComms(rc, this); // 300 bytecode
        this.squeakingComms = new SqueakingComms(rc, this);
        rng = new Random(rc.getID()); // seed the random number generator with the id of the bot
        roundSpawned = rc.getRoundNum();
        this.myLoc = rc.getLocation();

        // Initializing sector stuff: 600 bytecode.
        numSectors = (mapWidth / Constants.SECTOR_WIDTH) * (mapHeight / Constants.SECTOR_HEIGHT);
        seenStatuses = new int[numSectors];
        sectorStatusesBuffer = new int[numSectors / 5 + 1]; // +1 for ceiling
        sectorStatusesBufferGloballyUpdated = new int[numSectors / 5 + 1]; // +1 for ceiling
    }

    public void run() throws GameActionException {
        indicatorString = "";
        myLoc = rc.getLocation();
        sharedComms.updateBuffer(); // 2k bytecode
        sharedComms.updateSymmetryInfo();
        int numPossSymmetries = (possibleSymmetries[0] != null ? 1 : 0) +
                       (possibleSymmetries[1] != null ? 1 : 0) +
                       (possibleSymmetries[2] != null ? 1 : 0);
        symmetryDetermined = (numPossSymmetries <= 1);
        sharedComms.readSectorInfo(); // 800 bytecode
        Util.addToIndicatorString("READ SECTOR INFO");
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

    public void onCheeseMineSectorDiscovered(int sectorId) throws GameActionException {
        // default: do nothing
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