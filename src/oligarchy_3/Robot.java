package oligarchy_3;

import battlecode.common.*;

import java.util.Random;

public class Robot {
    RobotController rc;
    Navigation nav;
    SharedArrayComms sharedComms;
    SqueakingComms squeakingComms;
    MapLocation myLoc; // current loc of robot
    int mapWidth, mapHeight;
    int mapArea;
    static Random rng;
    String indicatorString = "";
    boolean squeakedThisTurn = false;
    Team myTeam;
    Team oppTeam;
    int roundSpawned;
    SymmetryType[] possibleSymmetries = {SymmetryType.HORIZONTAL, SymmetryType.VERTICAL, SymmetryType.ROTATIONAL};
    SymmetryType confirmedSymmetry = null;
    LocalMapInfoArray localMapInfos; 
    // Sector statuses: bit of 1 corresponds to that cell being explored, bit of 0 unexplored. If the sector is -1, then there is a cheese mine there.
    // 0 1 2
    // 3 4 5
    // 6 7 8
    int numSectors;
    int[] sectorStatuses;
    boolean[] sectorStatusesGloballyUpdated;
    int total_squares;
    IntLinkedList cheeseMineSectors;
    int totalNumUnexplored;
    int[] lastRoundDirectionSeen = new int[9];
    boolean stuck = false;
    int numRatKings = 0;
    AllyKratInfo[] kratInfos;

    // 1.5k bytecode.
    public Robot(RobotController rc) throws GameActionException {
        mapWidth = rc.getMapWidth();
        mapHeight = rc.getMapHeight();
        mapArea = mapWidth*mapHeight;
        this.rc = rc;
        Util.rc = rc;
        Util.robot = this;
        SymmetryHandler.robot = this;
        ExplorationManager.robot = this;
        MapManager.robot = this;
        myTeam = rc.getTeam();
        oppTeam = rc.getTeam().opponent();
        localMapInfos = new LocalMapInfoArray(); 
        this.nav = new Navigation(rc, this);
        this.sharedComms = new SharedArrayComms(rc, this);
        this.squeakingComms = new SqueakingComms(rc, this);
        rng = new Random(rc.getID()); // seed the random number generator with the id of the bot
        roundSpawned = rc.getRoundNum();
        myLoc = rc.getLocation();
        kratInfos = new AllyKratInfo[5];

        // Initializing sector stuff: 600 bytecode.
        int numSectorsX = (int)Math.ceil((double)mapWidth / Constants.SECTOR_WIDTH);
        int numSectorsY = (int)Math.ceil((double)mapHeight / Constants.SECTOR_HEIGHT);
        numSectors = numSectorsX * numSectorsY;
        totalNumUnexplored = numSectors;
        sectorStatuses = new int[numSectors + 1]; // +1 to avoid out of bounds
        sectorStatusesGloballyUpdated = new boolean[numSectors + 1]; // +1 to avoid out of bounds
        cheeseMineSectors = new IntLinkedList();
        // Util.addToIndicatorString("Num sectors: " + numSectors);
    }

    public void run() throws GameActionException {
        squeakedThisTurn = false;
        myLoc = rc.getLocation();
        if(rc.getType() == UnitType.RAT_KING) {
            sharedComms.updateBufferKrat(); // 1.6k bytecode
        } else {
            sharedComms.updateBufferBrat(); // 1.2k bytecode
        }

        Util.logBytecode("After updating buffer");

        sharedComms.updateSymmetryInfo();
        int numPossSymmetries = (possibleSymmetries[0] != null ? 1 : 0) +
                       (possibleSymmetries[1] != null ? 1 : 0) +
                       (possibleSymmetries[2] != null ? 1 : 0);
        if (numPossSymmetries <= 1) {
            confirmedSymmetry = possibleSymmetries[0] != null ? possibleSymmetries[0]
                    : (possibleSymmetries[1] != null ? possibleSymmetries[1] : possibleSymmetries[2]);
        }

        Util.logBytecode("After updating symmetry");

        if(rc.getType() == UnitType.RAT_KING) {
            sharedComms.readSectorInfoKrat(); // >1.6k bytecode
        } else {
            sharedComms.readSectorInfo(); // 1.6k bytecode
        }

        Util.logBytecode("After updating sector info");

        numRatKings = 0;
        String kingLocs = "";
        AllyKratInfo kratInfo;
        kratInfos[0] = null; kratInfos[1] = null; kratInfos[2] = null; kratInfos[3] = null; kratInfos[4] = null;

        // Each of these is 200 bytecode??
        kratInfo = sharedComms.getAllyKratLoc(0);
        if(kratInfo != null) {
            kratInfos[numRatKings] = kratInfo;
            numRatKings += 1;
            kingLocs += kratInfo.location + ",";
        }
        kratInfo = sharedComms.getAllyKratLoc(1);
        if(kratInfo != null) {
            kratInfos[numRatKings] = kratInfo;
            numRatKings += 1;
            kingLocs += kratInfo.location + ",";
        }
        kratInfo = sharedComms.getAllyKratLoc(2);
        if(kratInfo != null) {
            kratInfos[numRatKings] = kratInfo;
            numRatKings += 1;
            kingLocs += kratInfo.location + ",";
        }
        kratInfo = sharedComms.getAllyKratLoc(3);
        if(kratInfo != null) {
            kratInfos[numRatKings] = kratInfo;
            numRatKings += 1;
            kingLocs += kratInfo.location + ",";
        }
        kratInfo = sharedComms.getAllyKratLoc(4);
        if(kratInfo != null) {
            kratInfos[numRatKings] = kratInfo;
            numRatKings += 1;
            kingLocs += kratInfo.location + ",";
        }
        
        Util.addToIndicatorString("Kings: " + kingLocs);
        Util.addToIndicatorString("SYM: " + getPossibleSymmetriesString());
        Util.logBytecode("After adding debug strings");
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