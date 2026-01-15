package commsbot;

import battlecode.common.*;

class AllyKratInfo {
    public MapLocation location;
    int aliveBit;

    public AllyKratInfo(MapLocation location, int aliveBit) {
        this.location = location;
        this.aliveBit = aliveBit;
    }

    public int toInt() {
        int locInt = SharedArrayComms.loc2int(location);
        return (locInt << 1) | (aliveBit & 1);
    }

    public static AllyKratInfo fromInt(int val) {
        if(val == 0) {
            return null;
        }
        int aliveBit = val & 1;
        int locInt = val >> 1;
        MapLocation location = SharedArrayComms.int2loc(locInt);
        return new AllyKratInfo(location, aliveBit);
    }
}

public class SharedArrayComms {

    static RobotController rc;
    static Robot robot;

    public SharedArrayComms(RobotController rc, Robot robot) {
        this.rc = rc;
        this.robot = robot;
    }

    /* SHARED ARRAY CONSTANTS */
    static final int ARRAY_LENGTH = 64;
    static final int BITS_PER_ENTRY = 10;

    static final int ALLY_KRAT_INFO_OFFSET = 0;
    static final int ALLY_KRAT_INFO_BITS = 13;
    static final int OPP_KRAT_INFO_OFFSET = ALLY_KRAT_INFO_OFFSET + ALLY_KRAT_INFO_BITS * Constants.MAX_POSSIBLE_KRATS;
    static final int OPP_KRAT_INFO_BITS = 12;

    static final int SECTOR_TAB_OFFSET = 128;
    static final int SECTOR_TAB_BITS = 2;
    static final int SECTOR_INFO_OFFSET = 130;
    static final int SECTOR_INFO_BUFFER_START_IDX = 13;
    static final int SECTOR_INFO_NUM_SECTORS_PER_TAB = 100;
    static final int SECTOR_NUM_BUFFER_INTS = SECTOR_INFO_NUM_SECTORS_PER_TAB / 5;
    static final int SECTOR_INFO_BITS_PER_SECTOR = 2;
    static final int SECTOR_INFO_UNEXPLORED = 0;
    static final int SECTOR_INFO_EXPLORED = 1;
    static final int SECTOR_INFO_CHEESE_MINE = 2;

    static final int SYMMETRY_BUFFER_IDX_0 = 637 / BITS_PER_ENTRY;
    static final int SYMMETRY_BUFFER_MASK_0 = 0b0000000100;
    static final int SYMMETRY_BUFFER_IDX_1 = 638 / BITS_PER_ENTRY;
    static final int SYMMETRY_BUFFER_MASK_1 = 0b0000000010;
    static final int SYMMETRY_BUFFER_IDX_2 = 639 / BITS_PER_ENTRY;
    static final int SYMMETRY_BUFFER_MASK_2 = 0b0000000001;
    // HELPERS

    static final int[] MASKS = {
        ((1 << 0) - 1),
        ((1 << 1) - 1),
        ((1 << 2) - 1),
        ((1 << 3) - 1),
        ((1 << 4) - 1),
        ((1 << 5) - 1),
        ((1 << 6) - 1),
        ((1 << 7) - 1),
        ((1 << 8) - 1),
        ((1 << 9) - 1),
        ((1 << 10) - 1)
    };

    static final int[] SECTOR_MASKS = {
        ((1 << 2) - 1),
        ((1 << 2) - 1) << 2,
        ((1 << 2) - 1) << 4,
        ((1 << 2) - 1) << 6,
        ((1 << 2) - 1) << 8,
    };

    static final int[] SECTOR_INFO_EXPLORED_MASKS = {
        (SECTOR_INFO_EXPLORED),
        (SECTOR_INFO_EXPLORED) << 2,
        (SECTOR_INFO_EXPLORED) << 4,
        (SECTOR_INFO_EXPLORED) << 6,
        (SECTOR_INFO_EXPLORED) << 8,
    };

    static final int SECTOR_INFO_EXPLORED_MASKS_0 = SECTOR_INFO_EXPLORED_MASKS[0];
    static final int SECTOR_INFO_EXPLORED_MASKS_1 = SECTOR_INFO_EXPLORED_MASKS[1];
    static final int SECTOR_INFO_EXPLORED_MASKS_2 = SECTOR_INFO_EXPLORED_MASKS[2];
    static final int SECTOR_INFO_EXPLORED_MASKS_3 = SECTOR_INFO_EXPLORED_MASKS[3];
    static final int SECTOR_INFO_EXPLORED_MASKS_4 = SECTOR_INFO_EXPLORED_MASKS[4];

    static final int[] SECTOR_INFO_CHEESE_MINE_MASKS = {
        (SECTOR_INFO_CHEESE_MINE),
        (SECTOR_INFO_CHEESE_MINE) << 2,
        (SECTOR_INFO_CHEESE_MINE) << 4,
        (SECTOR_INFO_CHEESE_MINE) << 6,
        (SECTOR_INFO_CHEESE_MINE) << 8,
    };

    static final int SECTOR_INFO_CHEESE_MINE_MASKS_0 = SECTOR_INFO_CHEESE_MINE_MASKS[0];
    static final int SECTOR_INFO_CHEESE_MINE_MASKS_1 = SECTOR_INFO_CHEESE_MINE_MASKS[1];
    static final int SECTOR_INFO_CHEESE_MINE_MASKS_2 = SECTOR_INFO_CHEESE_MINE_MASKS[2];
    static final int SECTOR_INFO_CHEESE_MINE_MASKS_3 = SECTOR_INFO_CHEESE_MINE_MASKS[3];
    static final int SECTOR_INFO_CHEESE_MINE_MASKS_4 = SECTOR_INFO_CHEESE_MINE_MASKS[4];

    /* SHARED ARRAY FUNCTIONS (640 bits)
        Our Krat locations: bits 0-64
        Enemy Krat locations: bits 65-124
        Sector tab: bits 128-129 (tab 0, 1, 2, 3. Each tab has 100 sectors, i.e. 200 bits).
        Sector information: bits 130-330, 2 bits per sector for 100 sectors in the tab.
        Symmetry bits: 637-639, HORIZONTAL VERTICAL ROTATIONAL. 0 if possible, 1 if not (defaults to 0 for all 3).
     */
    private int[] sharedArrayBuffer = new int[ARRAY_LENGTH];
    private int[] sharedArrayBufferPrev = new int[ARRAY_LENGTH];

    int getKratInfoOffset(boolean ally, int id) {
        if (ally) {
            return id * ALLY_KRAT_INFO_BITS + ALLY_KRAT_INFO_OFFSET;
        } else {
            return id * OPP_KRAT_INFO_BITS + OPP_KRAT_INFO_OFFSET;
        }
    }

    public void writeAllyKratLoc(AllyKratInfo info, int id) { //id from 0-4 depending on which rat king
        writeBits(getKratInfoOffset(true, id), ALLY_KRAT_INFO_BITS, info.toInt());
    }

    public void writeDeadAllyKrat(int id) {
        writeBits(getKratInfoOffset(true, id), ALLY_KRAT_INFO_BITS, 0);
    }
    
    public AllyKratInfo getAllyKratLoc(int id) {
        return AllyKratInfo.fromInt(readBits(getKratInfoOffset(true, id), ALLY_KRAT_INFO_BITS));
    }

    public void writeOppKratLoc(MapLocation loc, int id) {
        writeBits(getKratInfoOffset(false, id), OPP_KRAT_INFO_BITS, loc2int(loc));
    }

    public MapLocation getOppKratLoc(int id) {
        return int2loc(readBits(getKratInfoOffset(false, id), OPP_KRAT_INFO_BITS));
    }

    public void writeSymmetryInfo(SymmetryType[] possibleSymmetries) {
        if(possibleSymmetries[0] != null) {
            sharedArrayBuffer[SYMMETRY_BUFFER_IDX_0] &= ~SYMMETRY_BUFFER_MASK_0;
        } else {
            sharedArrayBuffer[SYMMETRY_BUFFER_IDX_0] |= SYMMETRY_BUFFER_MASK_0;
        }
        if(possibleSymmetries[1] != null) {
            sharedArrayBuffer[SYMMETRY_BUFFER_IDX_1] &= ~SYMMETRY_BUFFER_MASK_1;
        } else {
            sharedArrayBuffer[SYMMETRY_BUFFER_IDX_1] |= SYMMETRY_BUFFER_MASK_1;
        }
        if(possibleSymmetries[2] != null) {
            sharedArrayBuffer[SYMMETRY_BUFFER_IDX_2] &= ~SYMMETRY_BUFFER_MASK_2;
        } else {
            sharedArrayBuffer[SYMMETRY_BUFFER_IDX_2] |= SYMMETRY_BUFFER_MASK_2;
        }
    }

    // Sector info functions
    public int getSectorTab() {
        return readBits(SECTOR_TAB_OFFSET, SECTOR_TAB_BITS);
    }

    public int numSectorTabs() {
        return (robot.numSectors + SECTOR_INFO_NUM_SECTORS_PER_TAB - 1) / SECTOR_INFO_NUM_SECTORS_PER_TAB;
    }

    public int writeSectorTab(int tab) {
        writeBits(SECTOR_TAB_OFFSET, SECTOR_TAB_BITS, tab);
        return tab;
    }

    // 600 bytecode. Can unroll this for speedup?
    public void publishMySectorInfo() {
        int tab = getSectorTab();
        int tabStartSectorId = tab * SECTOR_INFO_NUM_SECTORS_PER_TAB;
        int tabEndSectorId = Math.min(tabStartSectorId + SECTOR_INFO_NUM_SECTORS_PER_TAB, robot.numSectors);
        int bufferIdx = SECTOR_INFO_BUFFER_START_IDX;
        int bufferOffset = tab * SECTOR_NUM_BUFFER_INTS - SECTOR_INFO_BUFFER_START_IDX;
        for(int startSectorId = tabStartSectorId; startSectorId < tabEndSectorId; startSectorId += 5) {
            // Had to split up these methods since they were too large T_T.
            // Unrolled.unrollSectorStatusUpdate1(robot, startSectorId, sharedArrayBuffer[bufferIdx]);
            // Unrolled.unrollSectorStatusUpdate2(robot, startSectorId, sharedArrayBuffer[bufferIdx]);
            robot.sectorStatusesBuffer[bufferOffset + bufferIdx] |= sharedArrayBuffer[bufferIdx];
            robot.sectorStatusesBufferGloballyUpdated[bufferOffset + bufferIdx] |= (sharedArrayBuffer[bufferIdx]);
            bufferIdx++;
        }
    }

    // 4.3k bytecode T_T. Can unroll this for speedup.
    public void writeMySectorInfoTab(int tab) {
        int tabStartSectorId = tab * SECTOR_INFO_NUM_SECTORS_PER_TAB;
        int tabEndSectorId = Math.min(tabStartSectorId + SECTOR_INFO_NUM_SECTORS_PER_TAB, robot.numSectors);
        int bufferIdx = SECTOR_INFO_BUFFER_START_IDX;
        int bufferOffset = tab * SECTOR_NUM_BUFFER_INTS - SECTOR_INFO_BUFFER_START_IDX;
        for(int startSectorId = tabStartSectorId; startSectorId < tabEndSectorId; startSectorId += 5) {
            sharedArrayBuffer[bufferIdx] = robot.sectorStatusesBuffer[bufferOffset + bufferIdx];
            bufferIdx++;
        }
    }

    // Symmetry functions

    public boolean getSymmetryPossible(int symmetryIdx) throws GameActionException {
        int bufferIdx, mask;
        switch(symmetryIdx) {
            case 0:
                bufferIdx = SYMMETRY_BUFFER_IDX_0;
                mask = SYMMETRY_BUFFER_MASK_0;
                break;
            case 1:
                bufferIdx = SYMMETRY_BUFFER_IDX_1;
                mask = SYMMETRY_BUFFER_MASK_1;
                break;
            case 2:
                bufferIdx = SYMMETRY_BUFFER_IDX_2;
                mask = SYMMETRY_BUFFER_MASK_2;
                break;
            default:
                throw new IllegalArgumentException("Invalid symmetry index: " + symmetryIdx);
        }
        return (sharedArrayBuffer[bufferIdx] & mask) == 0; 
    }

    public void updateSymmetryInfo() throws GameActionException {
        if(!getSymmetryPossible(0)) {
            robot.possibleSymmetries[0] = null;
        }

        if(!getSymmetryPossible(1)) {
            robot.possibleSymmetries[1] = null;
        }

        if(!getSymmetryPossible(2)) {
            robot.possibleSymmetries[2] = null;
        }
    }

    // 2k bytecode. Unroll to save bytecode.
    public void updateBuffer() throws GameActionException{
        for (int i = 0; i < ARRAY_LENGTH; i++) {
            sharedArrayBuffer[i] = rc.readSharedArray(i);
            sharedArrayBufferPrev[i] = sharedArrayBuffer[i];
        }
    }

    // Max of 3200 bytecode. Unroll to save bytecode.
    public void commitWrite() throws GameActionException {
        for (int i = 0; i < ARRAY_LENGTH; i++) {
            if(sharedArrayBuffer[i] != sharedArrayBufferPrev[i]){
                rc.writeSharedArray(i, sharedArrayBuffer[i]);
            }
        }
    }

    //helpers for shared array
    //stolen from gone fishing so probably works
    static MapLocation int2loc(int val) {
        if (val == 0) { //lowk intelligence
            return null;
        }
        return new MapLocation(val / 64 - 1, val % 64 - 1);
    }

    static int loc2int(MapLocation loc) {
        if (loc == null)
            return 0;
        return ((loc.x + 1) * 64) + (loc.y + 1);
    }

    private int readBits(int startingBitIdx, int length) { 
        int endingBitIdx = startingBitIdx + length - 1;
        int rv = 0;
        while (startingBitIdx <= endingBitIdx) {
            int currentArrayIdx = startingBitIdx / BITS_PER_ENTRY;
            int endOfCurrentEntry = (currentArrayIdx + 1) * BITS_PER_ENTRY - 1;
            int rightIdx = Math.min(endOfCurrentEntry, endingBitIdx);
            int shift = BITS_PER_ENTRY - 1 - rightIdx % BITS_PER_ENTRY;
            rv = (rv << (rightIdx - startingBitIdx + 1)) + ((sharedArrayBuffer[currentArrayIdx] % (1 << (BITS_PER_ENTRY - startingBitIdx % BITS_PER_ENTRY))) >> shift);
            startingBitIdx = rightIdx + 1;
        }
        return rv;
    }

    // NOTE: Val must be less than 2^length, and length can be at most 32 bits (since its an int).
    // private void writeBits(int startingBitIdx, int length, int val) { 
    //     int bufferIdx = startingBitIdx / BITS_PER_ENTRY;
    //     int bitOffset = startingBitIdx % BITS_PER_ENTRY;

    //     while (length > 0){
    //         int entryLength = Math.min(BITS_PER_ENTRY - bitOffset, length);
    //         int shift = BITS_PER_ENTRY - bitOffset - entryLength;
    //         int mask = MASKS[entryLength] << shift;

    //         sharedArrayBuffer[bufferIdx] = (sharedArrayBuffer[bufferIdx] & ~mask) | 
    //                                     ((val << shift) & mask);

    //         val >>= entryLength;
    //         length -= entryLength;
    //         bufferIdx++;
    //         bitOffset = 0;
    //     }
    // }

    // NOTE: Val must be less than 2^length, and length can be at most 32 bits (since its an int).
    private void writeBits(int startingBitIdx, int length, int val) { 
        assert val < (1 << length);
        int curLength = length; //go from rightmost to left
        while (curLength > 0){
            int rightIdx = startingBitIdx + curLength - 1; //inclusive
            int curEntryBits = Math.min(rightIdx%BITS_PER_ENTRY+1, curLength);
            int leftIdx = rightIdx - curEntryBits + 1;
            int shift = BITS_PER_ENTRY-1 - rightIdx % BITS_PER_ENTRY;
            int oldVal = (sharedArrayBuffer[leftIdx/BITS_PER_ENTRY] % (1 << (BITS_PER_ENTRY - leftIdx%BITS_PER_ENTRY))) >> shift;
            int newVal = val % (1 << curEntryBits);
            val >>= curEntryBits;
            sharedArrayBuffer[rightIdx / BITS_PER_ENTRY] ^= (newVal^oldVal) << shift;
            curLength -= curEntryBits;
        }
    }



}
