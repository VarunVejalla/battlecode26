package basebot5;

import battlecode.common.*;

class AllyKratInfo {
    public MapLocation location;
    int aliveBit;

    public AllyKratInfo(MapLocation location, int aliveBit) {
        this.location = location;
        this.aliveBit = aliveBit;
    }

    public int toInt() {
        int locInt = Comms.loc2int(location);
        return (locInt << 1) | (aliveBit & 1);
    }

    public static AllyKratInfo fromInt(int val) {
        if(val == 0) {
            return null;
        }
        int aliveBit = val & 1;
        int locInt = val >> 1;
        MapLocation location = Comms.int2loc(locInt);
        return new AllyKratInfo(location, aliveBit);
    }
}

public class Comms {

    /* SQUEAKING CONSTANTS */
    static final int SQUEAK_MESSAGE_TYPE_NUM_BYTES = 1;
    static final int SQUEAK_SYMMETRY_MESSAGE_TYPE = 0;

    static final int SQUEAK_SYMMETRY_MESSAGE = 0;
    static int SQUEAK_CODE;

    static RobotController rc;
    static Robot robot;

    public Comms(RobotController rc, Robot robot) {
        this.rc = rc;
        this.robot = robot;
        if (rc.getTeam() == Team.A) {
            SQUEAK_CODE = Constants.A_CODE;
        } else {
            SQUEAK_CODE = Constants.B_CODE;
        }
    }

    /* SQUEAKING FUNCTIONS (10 bits) */

    public int constructMessage(int[] data, int[] bitcounts) {
        int message = 0;
        int shift = 0;
        for (int i = 0; i < data.length; i++) {
            message |= (data[i] << shift);
            shift += bitcounts[i];
        }
        return message;
    }

    public int shiftMessage(int message, int shift) {
        return message << shift;
    }

    public void sendSymmetryInfo(SymmetryType[] possibleSymmetries) throws GameActionException {
        int[] symmetryData = {possibleSymmetries[0] != null ? 1 : 0, possibleSymmetries[1] != null ? 1 : 0, possibleSymmetries[2] != null ? 1 : 0};
        int message = constructMessage(symmetryData, new int[]{1, 1, 1});
        int finalMessage = shiftMessage(message, SQUEAK_MESSAGE_TYPE_NUM_BYTES);
        rc.squeak(finalMessage);
    }

    public int extractMessage(int message, int startBit, int length) {
        return (message >> startBit) & ((1 << length) - 1);
    }

    public void updateSymmetryInfo(int message, SymmetryType[] possibleSymmetries) {
        if(extractMessage(message, 0, SQUEAK_MESSAGE_TYPE_NUM_BYTES) != SQUEAK_SYMMETRY_MESSAGE) {
            return; // Not a symmetry message.
        }
        if(extractMessage(message, SQUEAK_MESSAGE_TYPE_NUM_BYTES, 1) == 0) {
            possibleSymmetries[0] = null;
        }
        if(extractMessage(message, SQUEAK_MESSAGE_TYPE_NUM_BYTES + 1, 1) == 0) {
            possibleSymmetries[1] = null;
        }
        if(extractMessage(message, SQUEAK_MESSAGE_TYPE_NUM_BYTES + 2, 1) == 0) {
            possibleSymmetries[2] = null;
        }
    }


    public void claimCheeseMine(MapLocation cheeseMine) {
        // 12 bits for location, 7 bits for code flag
        int message = 64 * cheeseMine.x + cheeseMine.y;
        squeakEncoded(message);
    }

    public boolean squeakEncoded(int message) {
        if (message < (1 << (32-Constants.CODE_BITS))) {
            message = shiftMessage(message, Constants.CODE_BITS);
            message |= SQUEAK_CODE;
            rc.squeak(message);
            return true;
        }
        return false;
    }

    public boolean verifyMessage(int received) {
        return (received & SQUEAK_CODE) == SQUEAK_CODE;
    }

    /* SHARED ARRAY CONSTANTS */
    static final int ARRAY_LENGTH = 64;
    static final int BITS_PER_ENTRY = 10;

    static final int ALLY_KRAT_INFO_OFFSET = 0;
    static final int ALLY_KRAT_INFO_BITS = 13;
    static final int OPP_KRAT_INFO_OFFSET = ALLY_KRAT_INFO_OFFSET + ALLY_KRAT_INFO_BITS * Constants.MAX_POSSIBLE_KRATS;
    static final int OPP_KRAT_INFO_BITS = 12;
    static final int PANIC_INFO_BIT_START = 640;

    /* SHARED ARRAY FUNCTIONS (640 bits)
        Our Krat locations: bits 0-64
        Enemy Krat locations: bits 65-124
        Sector information: bits 125-412, 2 bits for 144 sectors
        Symmetry bits: 637-639, HORIZONTAL VERTICAL ROTATIONAL. 0 if possible, 1 if not (defaults to 0 for all 3).
        Panic bits: start - (start + 4) [variable]
     */
    private int[] sharedArrayBuffer = new int[ARRAY_LENGTH];

    int getKratInfoOffset(boolean ally, int id) {
        if (ally) {
            return id * ALLY_KRAT_INFO_BITS + ALLY_KRAT_INFO_OFFSET;
        } else {
            return id * OPP_KRAT_INFO_BITS + OPP_KRAT_INFO_OFFSET;
        }
    }
    
    public int numberKrats(){
        return readBits(PANIC_INFO_BIT_START+1, 3);
    }

    public void incrementKrats(){
        writeBits(PANIC_INFO_BIT_START+1, 3, numberKrats()+1);
    }

    public void decrementKrats(){
        writeBits(PANIC_INFO_BIT_START+1, 3, numberKrats()-1);
    }

    public void panic(){
        Util.log("We are panicking.");
        writeBits(PANIC_INFO_BIT_START, 1,1);
    }

    public void unpanic(){
        Util.log("We are not panicking.");
        writeBits(PANIC_INFO_BIT_START, 1,0);
    }

    public int panicked(){
        return readBits(PANIC_INFO_BIT_START, 1);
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

    public void writeSymmetryInfoSharedArray(SymmetryType[] possibleSymmetries) {
        writeBits(637, 1, possibleSymmetries[0] != null ? 0 : 1);
        writeBits(638, 1, possibleSymmetries[1] != null ? 0 : 1);
        writeBits(639, 1, possibleSymmetries[2] != null ? 0 : 1);
    }

    public boolean getSymmetryPossible(int symmetryIdx) throws GameActionException {
        return readBits(637 + symmetryIdx, 1) == 0;
    }

    public void updateSymmetryInfoSharedArray() throws GameActionException {
        if(readBits(637, 1) == 1) {
            robot.possibleSymmetries[0] = null;
        }

        if(readBits(638, 1) == 1) {
            robot.possibleSymmetries[1] = null;
        }

        if(readBits(639, 1) == 1) {
            robot.possibleSymmetries[2] = null;
        }
    }

    public void updateBuffer() throws GameActionException{
        for (int i = 0; i < ARRAY_LENGTH; i++) {
            sharedArrayBuffer[i] = rc.readSharedArray(i);
        }
    }

    public void commitWrite() throws GameActionException {
        for (int i = 0; i < ARRAY_LENGTH; i++) {
            rc.writeSharedArray(i, sharedArrayBuffer[i]);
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
