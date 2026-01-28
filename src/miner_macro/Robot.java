package miner_macro;

import battlecode.common.*;

import java.util.Random;

enum CheeseMineInfo {
    NEEDS_HELP(0),
    IS_SAFE(1);

    private final int code;

    CheeseMineInfo(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static CheeseMineInfo fromCode(int code) {
        for (CheeseMineInfo type : CheeseMineInfo.values()) {
            if (type.getCode() == code) {
                return type;
            }
        }
        Util.logError("Invalid CheeseMineInfo code: " + code);
        return CheeseMineInfo.IS_SAFE; // Default to being safe.
    }
}

public class Robot {
    RobotController rc;
    Navigation nav;
    SharedArrayComms sharedComms;
    SqueakingComms squeakingComms;
    MapLocation myLoc; // current loc of robot
    int mapWidth, mapHeight;
    static Random rng;
    String indicatorString = "";
    Team myTeam;
    Team oppTeam;
    int roundSpawned;
    SymmetryType[] possibleSymmetries = {SymmetryType.HORIZONTAL, SymmetryType.VERTICAL, SymmetryType.ROTATIONAL};
    SymmetryType confirmedSymmetry = null;
    LocalMapInfo[] localMapInfos; 
    // Sector statuses: bit of 1 corresponds to that cell being explored, bit of 0 unexplored. If the sector is -1, then there is a cheese mine there.
    // 0 1 2
    // 3 4 5
    // 6 7 8
    int numSectors;
    int[] seenStatuses;
    int[] sectorStatuses;
    boolean[] sectorStatusesGloballyUpdated;
    int total_squares;
    IntLinkedList cheeseMineSectors;
    int totalNumUnexplored;
    CheeseMineInfo[] cheeseMineInfos; // -1 indicates that the cheese mine needs help / is not in our control.
    int[] lastRoundUpdatedCheeseMineInfos;
    boolean[] cheeseMineInfosNotGloballyUpdated;
    IntLinkedList cheeseMinesWithNewInfo;
    boolean stuck = false;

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
        myLoc = rc.getLocation();

        // Initializing sector stuff: 600 bytecode.
        int numSectorsX = (int)Math.ceil((double)mapWidth / Constants.SECTOR_WIDTH);
        int numSectorsY = (int)Math.ceil((double)mapHeight / Constants.SECTOR_HEIGHT);
        numSectors = numSectorsX * numSectorsY;
        totalNumUnexplored = numSectors;
        seenStatuses = new int[numSectors];
        sectorStatuses = new int[numSectors + 1]; // +1 to avoid out of bounds
        sectorStatusesGloballyUpdated = new boolean[numSectors + 1]; // +1 to avoid out of bounds
        cheeseMineSectors = new IntLinkedList();
        Util.addToIndicatorString("Num sectors: " + numSectors);

        // Count squares outside the map as "seen".
        int offMapXMask = Constants.SECTOR_OFF_MAP_X_MASKS[mapWidth % Constants.SECTOR_WIDTH];
        int offMapYMask = Constants.SECTOR_OFF_MAP_Y_MASKS[mapHeight % Constants.SECTOR_HEIGHT];

        for(int sectorId = numSectorsX - 1; sectorId < numSectors; sectorId += numSectorsX) {
            seenStatuses[sectorId] |= offMapXMask;
        }
        
        for(int sectorId = numSectors - numSectorsX; sectorId < numSectors; sectorId++) {
            seenStatuses[sectorId] |= offMapYMask;
        }

        cheeseMineInfos = new CheeseMineInfo[numSectors];
        lastRoundUpdatedCheeseMineInfos = new int[numSectors];
        cheeseMineInfosNotGloballyUpdated = new boolean[numSectors];
        cheeseMinesWithNewInfo = new IntLinkedList();
    }

    public void run() throws GameActionException {
        myLoc = rc.getLocation();
        sharedComms.updateBuffer(); // 2k bytecode
        sharedComms.updateSymmetryInfo();
        int numPossSymmetries = (possibleSymmetries[0] != null ? 1 : 0) +
                       (possibleSymmetries[1] != null ? 1 : 0) +
                       (possibleSymmetries[2] != null ? 1 : 0);
        if (numPossSymmetries <= 1) {
            confirmedSymmetry = possibleSymmetries[0] != null ? possibleSymmetries[0]
                    : (possibleSymmetries[1] != null ? possibleSymmetries[1] : possibleSymmetries[2]);
        }
        sharedComms.readSectorInfo(); // 800 bytecode
        sharedComms.readCheeseMineInfo();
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


    public int getNewCheeseMineInfo(boolean delete) {
        int sectorId;
        while(cheeseMinesWithNewInfo.size() != 0) {
            sectorId = cheeseMinesWithNewInfo.peek();
            if(!cheeseMineInfosNotGloballyUpdated[sectorId]) {
                Util.addToIndicatorString("Pop3 " + sectorId + " " + cheeseMineInfosNotGloballyUpdated[sectorId]);
                cheeseMinesWithNewInfo.pop_front();
            } else {
                if(delete) {
                    Util.addToIndicatorString("Pop4");
                    cheeseMinesWithNewInfo.pop_front();
                }
                return sectorId;
            }
        }
        return -1;
    }
    
    

}