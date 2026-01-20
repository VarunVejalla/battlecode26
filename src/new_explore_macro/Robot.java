package new_explore_macro;

import battlecode.common.*;

import java.util.Random;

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
    SymmetryType confirmedSymmetry = null;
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
    IntLinkedList cheeseMineSectors;
    int totalNumUnexplored;

    // 4.7k bytecode.
    public Robot(RobotController rc) throws GameActionException {
        mapWidth = rc.getMapWidth();
        mapHeight = rc.getMapHeight();
        this.rc = rc;
        Util.rc = rc;
        Util.robot = this;
        Util.addToIndicatorString("RCS: " + Clock.getBytecodesLeft());
        myTeam = rc.getTeam();
        oppTeam = rc.getTeam().opponent();
        localMapInfos = new LocalMapInfo[rc.getMapWidth() * rc.getMapHeight()]; // 3600 bytecode
        this.nav = new Navigation(rc, this);
        this.sharedComms = new SharedArrayComms(rc, this); // 300 bytecode
        this.squeakingComms = new SqueakingComms(rc, this);
        rng = new Random(rc.getID()); // seed the random number generator with the id of the bot
        roundSpawned = rc.getRoundNum();
        this.myLoc = rc.getLocation();

        Util.addToIndicatorString("RCS 2: " + Clock.getBytecodesLeft());

        // Initializing sector stuff: 600 bytecode.
        int numSectorsX = (int)Math.ceil((double)mapWidth / Constants.SECTOR_WIDTH);
        int numSectorsY = (int)Math.ceil((double)mapHeight / Constants.SECTOR_HEIGHT);
        numSectors = numSectorsX * numSectorsY;
        totalNumUnexplored = numSectors;
        seenStatuses = new int[numSectors];
        sectorStatusesBuffer = new int[numSectors / 2 + 1]; // +1 for ceiling
        sectorStatusesBufferGloballyUpdated = new int[numSectors / 2 + 1]; // +1 for ceiling
        cheeseMineSectors = new IntLinkedList();
        Util.addToIndicatorString("Num sectors: " + numSectors);
        Util.addToIndicatorString("RCS 3: " + Clock.getBytecodesLeft());

        // Count squares outside the map as "seen".
        int offMapXMask = Constants.SECTOR_OFF_MAP_X_MASKS[mapWidth % Constants.SECTOR_WIDTH];
        int offMapYMask = Constants.SECTOR_OFF_MAP_Y_MASKS[mapHeight % Constants.SECTOR_HEIGHT];

        for(int sectorId = numSectorsX - 1; sectorId < numSectors; sectorId += numSectorsX) {
            seenStatuses[sectorId] |= offMapXMask;
        }
        
        for(int sectorId = numSectors - numSectorsX; sectorId < numSectors; sectorId++) {
            seenStatuses[sectorId] |= offMapYMask;
        }
    }

    public void run() throws GameActionException {
        Util.addToIndicatorString("Robot run start: " + Clock.getBytecodesLeft());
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
        Util.addToIndicatorString("WHA");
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