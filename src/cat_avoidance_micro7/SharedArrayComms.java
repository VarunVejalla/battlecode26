package cat_avoidance_micro7;

import battlecode.common.*;

class AllyKratInfo {
    public MapLocation location;
    int aliveBit;
    int kratIndex;
    int closestCheeseMine;


    public AllyKratInfo(MapLocation location, int aliveBit, int idx, MapLocation closestCheeseMine) {
        this.location = location;
        this.aliveBit = aliveBit;
        this.kratIndex = idx;
        if(closestCheeseMine == null){
            this.closestCheeseMine = 255;
        }
        else this.closestCheeseMine = MapManager.getSectorIdFromLocation(closestCheeseMine);
    }

    public int toInt() {
        int locInt = SharedArrayComms.loc2int(location);
        return (locInt << 9) | (closestCheeseMine << 1) | (aliveBit & 1);
    }

    public static AllyKratInfo fromInt(int idx, int val) {
        if(val == 0) {
            return null;
        }
        int aliveBit = val & 1;
        int locInt = val >> 9;
        int sector = (val >> 1) & (255);        
        MapLocation location = SharedArrayComms.int2loc(locInt);
        if(sector == 255){
            return new AllyKratInfo(location, aliveBit, idx, null);
        }
        else{
            MapLocation closest_cheese_mine = MapManager.getSectorCenter(sector);
            return new AllyKratInfo(location, aliveBit, idx, closest_cheese_mine);
        }
    }
}

public class SharedArrayComms {
    
    RobotController rc;
    Robot robot;

    /* SHARED ARRAY CONSTANTS */
    static final int ARRAY_LENGTH = 64;
    static final int BITS_PER_ENTRY = 10;

    static final int ALLY_KRAT_INFO_OFFSET = 0;
    static final int ALLY_KRAT_INFO_BITS = 21;
    static final int OPP_KRAT_INFO_OFFSET = ALLY_KRAT_INFO_OFFSET + ALLY_KRAT_INFO_BITS * Constants.MAX_POSSIBLE_KRATS;
    static final int OPP_KRAT_INFO_BITS = 12;

    static final int SECTOR_TAB_OFFSET = 168;
    static final int SECTOR_TAB_BITS = 2;
    static final int SECTOR_INFO_BUFFER_START_IDX = 17; // From 17 - 41 (inclusive)
    static final int SECTOR_INFO_NUM_SECTORS_PER_TAB = 48;
    static final int SECTOR_INFO_BITS_PER_SECTOR = 5;
    static final int NUM_SECTORS_PER_INT = 2;
    static final int SECTOR_INFO_UNEXPLORED = 0;
    static final int SECTOR_INFO_EXPLORED = 0b11111;

    static final int SYMMETRY_BUFFER_IDX_0 = 637 / BITS_PER_ENTRY;
    static final int SYMMETRY_BUFFER_MASK_0 = 0b0000000100;
    static final int SYMMETRY_BUFFER_IDX_1 = 638 / BITS_PER_ENTRY;
    static final int SYMMETRY_BUFFER_MASK_1 = 0b0000000010;
    static final int SYMMETRY_BUFFER_IDX_2 = 639 / BITS_PER_ENTRY;
    static final int SYMMETRY_BUFFER_MASK_2 = 0b0000000001;
    static final int PANIC_INFO_BIT_START = 636;

    // ---------------------------------------------------------------------
    // Cat alerts (written by Krats, read by Brats). Best-effort only.
    // We store a per-krat 4-bit value: [valid:1][dir:3].
    // dir is 0..7 mapping to Direction.values()[dir] (N,NE,E,SE,S,SW,W,NW).
    // Offset chosen to avoid overlapping sector info, guidance, and symmetry/panic bits.
    // ---------------------------------------------------------------------
    static final int CAT_ALERT_BIT_OFFSET = 610; // uses bits 610..629 (20 bits for up to 5 krats)
    static final int CAT_ALERT_BITS_PER_KRAT = 4;
    static final int CAT_ALERT_VALID_BIT = 0b1000;
    static final int CAT_ALERT_DIR_MASK = 0b0111;

    // --- Guidance (uses currently-unallocated bits) ---
    // Krats publish "soft" hints; Brats may ignore them.
    // We store sectorIds (0..511) using 9 bits each.
    // Sentinel for "empty": 511 (all 1s in 9 bits).
    static final int GUIDANCE_BIT_OFFSET = 430;
    static final int GUIDANCE_SECTOR_ID_BITS = 9;
    static final int GUIDANCE_EMPTY_SECTOR_ID = (1 << GUIDANCE_SECTOR_ID_BITS) - 1; // 511

    // Layout: [epoch:6 bits] [frontier sectors:6*9 bits] [mine patrol sectors:4*9 bits]
    static final int GUIDANCE_EPOCH_BITS = 6;
    static final int GUIDANCE_NUM_FRONTIER = 2;
    static final int GUIDANCE_NUM_MINE_PATROLS = 4;

    static final int GUIDANCE_EPOCH_OFFSET = GUIDANCE_BIT_OFFSET;
    static final int GUIDANCE_FRONTIER_OFFSET = GUIDANCE_EPOCH_OFFSET + GUIDANCE_EPOCH_BITS;
    static final int GUIDANCE_MINE_PATROL_OFFSET = GUIDANCE_FRONTIER_OFFSET + GUIDANCE_NUM_FRONTIER * GUIDANCE_SECTOR_ID_BITS;
    // HELPERS



    // Krat build contract / emergency rendezvous (best-effort).
    static final int KRAT_CONTRACT_TARGET_LOC_BITS = 12;


    // ---------------------------------------------------------------------
    // Krat build contract + emergency rendezvous.
    // Written by Krats (especially the last surviving one), read by Brats.
    // Bit layout (34 bits total):
    //  [valid:1][emergency:1][hpBucket:4][targetLoc:12][expiryRoundMod:10][seed:6]
    //  hpBucket is (hp-1)/25 clamped to 0..15 (coarse).
    //  expiryRoundMod is round % 1024; treat expired if (nowMod-expiryMod) in 0..512.
    // ---------------------------------------------------------------------
    static final int KRAT_CONTRACT_BIT_OFFSET = 500;
    static final int KRAT_CONTRACT_VALID_BITS = 1;
    static final int KRAT_CONTRACT_EMERGENCY_BITS = 1;
    static final int KRAT_CONTRACT_HP_BITS = 4;
    static final int KRAT_CONTRACT_LOC_BITS = 12;
    static final int KRAT_CONTRACT_EXPIRY_BITS = 10;
    static final int KRAT_CONTRACT_SEED_BITS = 6;
    static final int KRAT_CONTRACT_BITS = KRAT_CONTRACT_VALID_BITS + KRAT_CONTRACT_EMERGENCY_BITS + KRAT_CONTRACT_HP_BITS + KRAT_CONTRACT_LOC_BITS + KRAT_CONTRACT_EXPIRY_BITS + KRAT_CONTRACT_SEED_BITS;


    static final int[] SECTOR_MASKS = {
        ((1 << 5) - 1),
        ((1 << 5) - 1) << 5,
    };

    /* SHARED ARRAY FUNCTIONS (640 bits)
       Our Krat locations: bits 0-64
       Enemy Krat locations: bits 65-124
       Sector tab: bits 128-129 (tab 0, 1, 2, 3. Each tab has 100 sectors, i.e. 200 bits).
       Sector information: bits 130-370, 2 bits per sector for 100 sectors in the tab.
       Symmetry bits: 637-639, HORIZONTAL VERTICAL ROTATIONAL. 0 if possible, 1 if not (defaults to 0 for all 3).
       Panic bit: 636
    */
    private int[] sharedArrayBuffer;
    private int[] sharedArrayBufferPrev;

    public SharedArrayComms(RobotController rc, Robot robot) {
        this.rc = rc;
        this.robot = robot;
        sharedArrayBuffer = new int[ARRAY_LENGTH];
        if(rc.getType() == UnitType.RAT_KING) {
            sharedArrayBufferPrev = new int[ARRAY_LENGTH];
        }
    }

    int getKratInfoOffset(boolean ally, int id) {
        if (ally) {
            return id * ALLY_KRAT_INFO_BITS + ALLY_KRAT_INFO_OFFSET;
        } else {
            return id * OPP_KRAT_INFO_BITS + OPP_KRAT_INFO_OFFSET;
        }
    }

    public void panic(){
        // Util.log("We are panicking.");
        writeBits(PANIC_INFO_BIT_START, 1,1);
    }

    public void unpanic(){
        // Util.log("We are not panicking.");
        writeBits(PANIC_INFO_BIT_START, 1,0);
    }

    public int panicked(){
        return readBits(PANIC_INFO_BIT_START, 1);
    }

    public int numberKrats(){
        int num = 0;
        for(int i=0;i<5;i++){
            if(getAllyKratLoc(i) != null){
                ++num;
            }
        }
        return num;
    }

    public void writeAllyKratLoc(AllyKratInfo info, int id) { //id from 0-4 depending on which rat king
        writeBits(getKratInfoOffset(true, id), ALLY_KRAT_INFO_BITS, info.toInt());
    }

    public void writeDeadAllyKrat(int id) {
        writeBits(getKratInfoOffset(true, id), ALLY_KRAT_INFO_BITS, 0);
    }
    
    public AllyKratInfo getAllyKratLoc(int id) {
        return AllyKratInfo.fromInt(id, readBits(getKratInfoOffset(true, id), ALLY_KRAT_INFO_BITS));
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

    // ---------------------------------------------------------------------
    // Guidance: written by Krats, read by Brats. Best-effort only.
    // ---------------------------------------------------------------------

    /**
     * Write guidance epoch and sector lists. Call commitWrite() after.
     * Any slot with sectorId < 0 will be written as GUIDANCE_EMPTY_SECTOR_ID.
     */
    public void writeGuidance(int epoch, int[] minePatrolSectors) {
        for (int i = 0; i < GUIDANCE_NUM_MINE_PATROLS; i++) {
            int sectorId = (minePatrolSectors != null && i < minePatrolSectors.length) ? minePatrolSectors[i] : -1;
            if (sectorId < 0) sectorId = GUIDANCE_EMPTY_SECTOR_ID;
            writeBits(GUIDANCE_MINE_PATROL_OFFSET + i * GUIDANCE_SECTOR_ID_BITS, GUIDANCE_SECTOR_ID_BITS, sectorId);
        }
    }

    // ---------------------------------------------------------------------
    // Cat alerts: written by Krats, read by Brats.
    // ---------------------------------------------------------------------

    /**
     * Record a cat sighting direction relative to a specific ally krat.
     * Call commitWrite() after writing (krat-side).
     */
    public void writeCatAlert(int kratId, Direction dir, boolean valid) {
        if (kratId < 0 || kratId >= Constants.MAX_POSSIBLE_KRATS) return;
        int v = 0;
        if (valid && dir != null && dir != Direction.CENTER) {
            v = CAT_ALERT_VALID_BIT | (dir.ordinal() & CAT_ALERT_DIR_MASK);
        }
        writeBits(CAT_ALERT_BIT_OFFSET + kratId * CAT_ALERT_BITS_PER_KRAT, CAT_ALERT_BITS_PER_KRAT, v);
    }

    /** Read the raw 4-bit cat alert value for a krat (brat-side). */
    public int readCatAlertRaw(int kratId) {
        if (kratId < 0 || kratId >= Constants.MAX_POSSIBLE_KRATS) return 0;
        return readBits(CAT_ALERT_BIT_OFFSET + kratId * CAT_ALERT_BITS_PER_KRAT, CAT_ALERT_BITS_PER_KRAT);
    }

    /** True if the cat alert is valid for this krat. */
    public boolean catAlertValid(int kratId) {
        return (readCatAlertRaw(kratId) & CAT_ALERT_VALID_BIT) != 0;
    }

    /**
     * Returns the direction of the cat relative to this krat, or null if not valid.
     */
    public Direction readCatAlertDir(int kratId) {
        int raw = readCatAlertRaw(kratId);
        if ((raw & CAT_ALERT_VALID_BIT) == 0) return null;
        int d = raw & CAT_ALERT_DIR_MASK;
        // Direction.values() includes CENTER; ordinal mapping in Battlecode is fixed for 8-cardinal.
        // We only write 0..7 here.
        return Direction.values()[d];
    }

    public int[] readGuidanceMinePatrolSectors() {
        int[] out = new int[GUIDANCE_NUM_MINE_PATROLS];
        for (int i = 0; i < GUIDANCE_NUM_MINE_PATROLS; i++) {
            int v = readBits(GUIDANCE_MINE_PATROL_OFFSET + i * GUIDANCE_SECTOR_ID_BITS, GUIDANCE_SECTOR_ID_BITS);
            // Map sentinel / invalid values to -1 so callers can safely ignore.
            if (v == GUIDANCE_EMPTY_SECTOR_ID || v < 0 || v >= robot.numSectors) v = -1;
            out[i] = v;
        }
        return out;
    }


    // Sector info functions

    // --- Krat build contract / emergency rendezvous ---

    // private int roundMod1024(int round) {
    //     return round & 1023;
    // }

    // private int hpBucket25(int hp) {
    //     int b = (hp - 1) / 25; // 0..15
    //     if (b < 0) b = 0;
    //     if (b > 15) b = 15;
    //     return b;
    // }

    // Packed fields: [valid:1][emergency:1][hpBucket:4][targetLoc:12][expiryMod:10][seed:6]
    public void writeKratBuildContract(boolean emergency, int currentHp, MapLocation targetLoc, int expiryRound, int seed) {
        int valid = 1;
        int em = emergency ? 1 : 0;
        int hpB = hpBucket25(currentHp);
        int loc = (targetLoc == null) ? 0 : loc2int(targetLoc);
        int exp = roundMod1024(expiryRound);
        int sd = seed & ((1 << KRAT_CONTRACT_SEED_BITS) - 1);

        int bits = 0;
        bits |= valid;
        bits |= (em << 1);
        bits |= (hpB << 2);
        bits |= (loc << 6);
        bits |= (exp << 18);
        bits |= (sd << 28);

        writeBits(KRAT_CONTRACT_BIT_OFFSET, KRAT_CONTRACT_BITS, bits);
    }

    // public void clearKratBuildContract() {
    //     writeBits(KRAT_CONTRACT_BIT_OFFSET, KRAT_CONTRACT_BITS, 0);
    // }

    // public int readKratBuildContractRaw() {
    //     return readBits(KRAT_CONTRACT_BIT_OFFSET, KRAT_CONTRACT_BITS);
    // }

    // public boolean kratBuildContractValid() {
    //     return (readKratBuildContractRaw() & 1) != 0;
    // }

    // public boolean kratBuildContractEmergency() {
    //     int raw = readKratBuildContractRaw();
    //     return ((raw >> 1) & 1) != 0;
    // }

    public int kratBuildContractHpBucket() {
        int raw = readKratBuildContractRaw();
        return (raw >> 2) & 15;
    }

    public MapLocation kratBuildContractTargetLoc() {
        int raw = readKratBuildContractRaw();
        int loc = (raw >> 6) & ((1 << KRAT_CONTRACT_TARGET_LOC_BITS) - 1);
        if (loc == 0) return null;
        return int2loc(loc);
    }

    // Returns true iff the contract has not expired (best-effort).
    // public boolean kratBuildContractActive(int nowRound) {
    //     if (!kratBuildContractValid()) return false;
    //     int raw = readKratBuildContractRaw();
    //     int exp = (raw >> 18) & ((1 << KRAT_CONTRACT_EXPIRY_BITS) - 1);
    //     int now = roundMod1024(nowRound);
    //     int dt = (exp - now) & 1023;
    //     return dt > 0 && dt < 512;
    // }


    // --- Krat build contract / emergency rendezvous ---

    private int roundMod1024(int round) {
        return round & 1023;
    }

    private int hpBucket25(int hp) {
        int b = (hp - 1) / 25; // 0..15 fits 4 bits
        if (b < 0) b = 0;
        if (b > 15) b = 15;
        return b;
    }

    /**
     * Write a new contract. expiryRound is absolute; we store expiryRound%1024.
     */
    public void writeKratBuildContract(boolean emergency, MapLocation target, int expiryRound, int seed6) {
        int valid = 1;
        int em = emergency ? 1 : 0;
        int hpB = hpBucket25(rc.getHealth());
        int locInt = (target == null) ? 0 : loc2int(target);
        int exp = roundMod1024(expiryRound);
        int seed = seed6 & 63;

        int v = valid;
        v |= (em << 1);
        v |= (hpB << 2);
        v |= (locInt << 6);
        v |= (exp << (6 + KRAT_CONTRACT_TARGET_LOC_BITS));
        v |= (seed << (6 + KRAT_CONTRACT_TARGET_LOC_BITS + KRAT_CONTRACT_EXPIRY_BITS));

        writeBits(KRAT_CONTRACT_BIT_OFFSET, KRAT_CONTRACT_BITS, v);
    }

    /** Clear contract (best-effort). */
    public void clearKratBuildContract() {
        writeBits(KRAT_CONTRACT_BIT_OFFSET, KRAT_CONTRACT_BITS, 0);
    }

    /** Returns raw packed contract bits. */
    public int readKratBuildContractRaw() {
        return readBits(KRAT_CONTRACT_BIT_OFFSET, KRAT_CONTRACT_BITS);
    }

    public boolean kratBuildContractValid() {
        return (readKratBuildContractRaw() & 1) != 0;
    }

    public boolean kratBuildContractEmergency() {
        int raw = readKratBuildContractRaw();
        return ((raw >> 1) & 1) != 0;
    }

    public int readKratBuildContractHpBucket() {
        int raw = readKratBuildContractRaw();
        return (raw >> 2) & 15;
    }

    public MapLocation readKratBuildContractTarget() {
        int raw = readKratBuildContractRaw();
        int locInt = (raw >> 6) & ((1 << KRAT_CONTRACT_TARGET_LOC_BITS) - 1);
        if (locInt == 0) return null;
        return int2loc(locInt);
    }

    /**
     * True if contract is not expired, using modulo-1024 comparison with a small tolerance.
     */
    public boolean kratBuildContractActive(int currentRound) {
        int raw = readKratBuildContractRaw();
        if ((raw & 1) == 0) return false;
        int exp = (raw >> (6 + KRAT_CONTRACT_TARGET_LOC_BITS)) & ((1 << KRAT_CONTRACT_EXPIRY_BITS) - 1);
        int now = roundMod1024(currentRound);
        int dt = (exp - now) & 1023; // forward distance in mod space
        // consider active if expiry is within the next ~80 rounds
        return dt <= 80;
    }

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

    // Can unroll this for speedup? 1.5k bytecode.
    public void readSectorInfo() {
        int tab = getSectorTab();
        int tabStartSectorId = tab * SECTOR_INFO_NUM_SECTORS_PER_TAB;
        int tabEndSectorId = Math.min(tabStartSectorId + SECTOR_INFO_NUM_SECTORS_PER_TAB, robot.numSectors);

        int numSectors = tabEndSectorId - tabStartSectorId;
        int lastBufferIdx = SECTOR_INFO_BUFFER_START_IDX + (numSectors - 1) / 2;
        int bufferVal;
        int sectorId = tab * SECTOR_INFO_NUM_SECTORS_PER_TAB;
        // int cheeseMineLocIdx, knownCheeseMineLocIdx, sectorIdx;
        for(int bufferIdx = SECTOR_INFO_BUFFER_START_IDX; bufferIdx <= lastBufferIdx; bufferIdx++) {
            bufferVal = sharedArrayBuffer[bufferIdx];

            robot.sectorStatuses[sectorId] |= Unrolled.firstSectorInfoFromBufferVal(bufferVal);
            robot.sectorStatusesGloballyUpdated[sectorId] = Unrolled.firstSectorGloballyUpdated(bufferVal);
            sectorId += 1;

            robot.sectorStatuses[sectorId] |= Unrolled.secondSectorInfoFromBufferVal(bufferVal);
            robot.sectorStatusesGloballyUpdated[sectorId] = Unrolled.secondSectorGloballyUpdated(bufferVal);

            sectorId += 1;
        }
    }

    public void readSectorInfoKrat() {
        int tab = getSectorTab();
        int tabStartSectorId = tab * SECTOR_INFO_NUM_SECTORS_PER_TAB;
        int tabEndSectorId = Math.min(tabStartSectorId + SECTOR_INFO_NUM_SECTORS_PER_TAB, robot.numSectors);

        int numSectors = tabEndSectorId - tabStartSectorId;
        int lastBufferIdx = SECTOR_INFO_BUFFER_START_IDX + (numSectors - 1) / 2;
        int bufferVal;
        int sectorId = tab * SECTOR_INFO_NUM_SECTORS_PER_TAB;

        // int cheeseMineLocIdx, knownCheeseMineLocIdx, sectorIdx;
        for(int bufferIdx = SECTOR_INFO_BUFFER_START_IDX; bufferIdx <= lastBufferIdx; bufferIdx++) {
            bufferVal = sharedArrayBuffer[bufferIdx];

            robot.sectorStatusesGloballyUpdated[sectorId] = Unrolled.firstSectorGloballyUpdated(bufferVal);
            if(robot.sectorStatuses[sectorId] == 0 && robot.sectorStatusesGloballyUpdated[sectorId]) {
                robot.cheeseMineSectors.add(sectorId);
            }
            robot.sectorStatuses[sectorId] |= Unrolled.firstSectorInfoFromBufferVal(bufferVal);
            sectorId += 1;

            robot.sectorStatusesGloballyUpdated[sectorId] = Unrolled.secondSectorGloballyUpdated(bufferVal);
            if(robot.sectorStatuses[sectorId] == 0 && robot.sectorStatusesGloballyUpdated[sectorId]) {
                robot.cheeseMineSectors.add(sectorId);
            }
            robot.sectorStatuses[sectorId] |= Unrolled.secondSectorInfoFromBufferVal(bufferVal);
            sectorId += 1;
        }
    }

    // 550 bytecode. Can unroll this for speedup. // 1k bytecode
    public void writeMySectorInfoTab(int tab) {
        int tabStartSectorId = tab * SECTOR_INFO_NUM_SECTORS_PER_TAB;
        int tabEndSectorId = Math.min(tabStartSectorId + SECTOR_INFO_NUM_SECTORS_PER_TAB, robot.numSectors);

        int numSectors = tabEndSectorId - tabStartSectorId;
        int lastBufferIdx = SECTOR_INFO_BUFFER_START_IDX + (numSectors - 1) / 2;
        // int bufferOffset = tab * SECTOR_INFO_NUM_SECTORS_PER_TAB / NUM_SECTORS_PER_INT - SECTOR_INFO_BUFFER_START_IDX;
        int sectorId = tab * SECTOR_INFO_NUM_SECTORS_PER_TAB;
        for(int bufferIdx = SECTOR_INFO_BUFFER_START_IDX; bufferIdx <= lastBufferIdx; bufferIdx++) {
            sharedArrayBuffer[bufferIdx] = robot.sectorStatuses[sectorId];
            sharedArrayBuffer[bufferIdx] |= Unrolled.shiftByFive(robot.sectorStatuses[sectorId + 1]);
            sectorId += 2;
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

    // 1.6k bytecode. Unroll to save bytecode.
    public void updateBufferBrat() throws GameActionException {
        sharedArrayBuffer[0] = rc.readSharedArray(0);
        sharedArrayBuffer[1] = rc.readSharedArray(1);
        sharedArrayBuffer[2] = rc.readSharedArray(2);
        sharedArrayBuffer[3] = rc.readSharedArray(3);
        sharedArrayBuffer[4] = rc.readSharedArray(4);
        sharedArrayBuffer[5] = rc.readSharedArray(5);
        sharedArrayBuffer[6] = rc.readSharedArray(6);
        sharedArrayBuffer[7] = rc.readSharedArray(7);
        sharedArrayBuffer[8] = rc.readSharedArray(8);
        sharedArrayBuffer[9] = rc.readSharedArray(9);
        sharedArrayBuffer[10] = rc.readSharedArray(10);
        sharedArrayBuffer[11] = rc.readSharedArray(11);
        sharedArrayBuffer[12] = rc.readSharedArray(12);
        sharedArrayBuffer[13] = rc.readSharedArray(13);
        sharedArrayBuffer[14] = rc.readSharedArray(14);
        sharedArrayBuffer[15] = rc.readSharedArray(15);
        sharedArrayBuffer[16] = rc.readSharedArray(16);
        sharedArrayBuffer[17] = rc.readSharedArray(17);
        sharedArrayBuffer[18] = rc.readSharedArray(18);
        sharedArrayBuffer[19] = rc.readSharedArray(19);
        sharedArrayBuffer[20] = rc.readSharedArray(20);
        sharedArrayBuffer[21] = rc.readSharedArray(21);
        sharedArrayBuffer[22] = rc.readSharedArray(22);
        sharedArrayBuffer[23] = rc.readSharedArray(23);
        sharedArrayBuffer[24] = rc.readSharedArray(24);
        sharedArrayBuffer[25] = rc.readSharedArray(25);
        sharedArrayBuffer[26] = rc.readSharedArray(26);
        sharedArrayBuffer[27] = rc.readSharedArray(27);
        sharedArrayBuffer[28] = rc.readSharedArray(28);
        sharedArrayBuffer[29] = rc.readSharedArray(29);
        sharedArrayBuffer[30] = rc.readSharedArray(30);
        sharedArrayBuffer[31] = rc.readSharedArray(31);
        sharedArrayBuffer[32] = rc.readSharedArray(32);
        sharedArrayBuffer[33] = rc.readSharedArray(33);
        sharedArrayBuffer[34] = rc.readSharedArray(34);
        sharedArrayBuffer[35] = rc.readSharedArray(35);
        sharedArrayBuffer[36] = rc.readSharedArray(36);
        sharedArrayBuffer[37] = rc.readSharedArray(37);
        sharedArrayBuffer[38] = rc.readSharedArray(38);
        sharedArrayBuffer[39] = rc.readSharedArray(39);
        sharedArrayBuffer[40] = rc.readSharedArray(40);
        sharedArrayBuffer[41] = rc.readSharedArray(41);
        sharedArrayBuffer[42] = rc.readSharedArray(42);
        sharedArrayBuffer[43] = rc.readSharedArray(43);
        sharedArrayBuffer[44] = rc.readSharedArray(44);
        sharedArrayBuffer[45] = rc.readSharedArray(45);
        sharedArrayBuffer[46] = rc.readSharedArray(46);
        sharedArrayBuffer[47] = rc.readSharedArray(47);
        sharedArrayBuffer[48] = rc.readSharedArray(48);
        sharedArrayBuffer[49] = rc.readSharedArray(49);
        sharedArrayBuffer[50] = rc.readSharedArray(50);
        sharedArrayBuffer[51] = rc.readSharedArray(51);
        sharedArrayBuffer[52] = rc.readSharedArray(52);
        sharedArrayBuffer[53] = rc.readSharedArray(53);
        sharedArrayBuffer[54] = rc.readSharedArray(54);
        sharedArrayBuffer[55] = rc.readSharedArray(55);
        sharedArrayBuffer[56] = rc.readSharedArray(56);
        sharedArrayBuffer[57] = rc.readSharedArray(57);
        sharedArrayBuffer[58] = rc.readSharedArray(58);
        sharedArrayBuffer[59] = rc.readSharedArray(59);
        sharedArrayBuffer[60] = rc.readSharedArray(60);
        sharedArrayBuffer[61] = rc.readSharedArray(61);
        sharedArrayBuffer[62] = rc.readSharedArray(62);
        sharedArrayBuffer[63] = rc.readSharedArray(63);
    }

    // 1.6k bytecode. Unroll to save bytecode.
    public void updateBufferKrat() throws GameActionException {
        sharedArrayBuffer[0] = rc.readSharedArray(0);
        sharedArrayBufferPrev[0] = sharedArrayBuffer[0];
    
        sharedArrayBuffer[1] = rc.readSharedArray(1);
        sharedArrayBufferPrev[1] = sharedArrayBuffer[1];
    
        sharedArrayBuffer[2] = rc.readSharedArray(2);
        sharedArrayBufferPrev[2] = sharedArrayBuffer[2];
    
        sharedArrayBuffer[3] = rc.readSharedArray(3);
        sharedArrayBufferPrev[3] = sharedArrayBuffer[3];
    
        sharedArrayBuffer[4] = rc.readSharedArray(4);
        sharedArrayBufferPrev[4] = sharedArrayBuffer[4];
    
        sharedArrayBuffer[5] = rc.readSharedArray(5);
        sharedArrayBufferPrev[5] = sharedArrayBuffer[5];
    
        sharedArrayBuffer[6] = rc.readSharedArray(6);
        sharedArrayBufferPrev[6] = sharedArrayBuffer[6];
    
        sharedArrayBuffer[7] = rc.readSharedArray(7);
        sharedArrayBufferPrev[7] = sharedArrayBuffer[7];
    
        sharedArrayBuffer[8] = rc.readSharedArray(8);
        sharedArrayBufferPrev[8] = sharedArrayBuffer[8];
    
        sharedArrayBuffer[9] = rc.readSharedArray(9);
        sharedArrayBufferPrev[9] = sharedArrayBuffer[9];
    
        sharedArrayBuffer[10] = rc.readSharedArray(10);
        sharedArrayBufferPrev[10] = sharedArrayBuffer[10];
    
        sharedArrayBuffer[11] = rc.readSharedArray(11);
        sharedArrayBufferPrev[11] = sharedArrayBuffer[11];
    
        sharedArrayBuffer[12] = rc.readSharedArray(12);
        sharedArrayBufferPrev[12] = sharedArrayBuffer[12];
    
        sharedArrayBuffer[13] = rc.readSharedArray(13);
        sharedArrayBufferPrev[13] = sharedArrayBuffer[13];
    
        sharedArrayBuffer[14] = rc.readSharedArray(14);
        sharedArrayBufferPrev[14] = sharedArrayBuffer[14];
    
        sharedArrayBuffer[15] = rc.readSharedArray(15);
        sharedArrayBufferPrev[15] = sharedArrayBuffer[15];
    
        sharedArrayBuffer[16] = rc.readSharedArray(16);
        sharedArrayBufferPrev[16] = sharedArrayBuffer[16];
    
        sharedArrayBuffer[17] = rc.readSharedArray(17);
        sharedArrayBufferPrev[17] = sharedArrayBuffer[17];
    
        sharedArrayBuffer[18] = rc.readSharedArray(18);
        sharedArrayBufferPrev[18] = sharedArrayBuffer[18];
    
        sharedArrayBuffer[19] = rc.readSharedArray(19);
        sharedArrayBufferPrev[19] = sharedArrayBuffer[19];
    
        sharedArrayBuffer[20] = rc.readSharedArray(20);
        sharedArrayBufferPrev[20] = sharedArrayBuffer[20];
    
        sharedArrayBuffer[21] = rc.readSharedArray(21);
        sharedArrayBufferPrev[21] = sharedArrayBuffer[21];
    
        sharedArrayBuffer[22] = rc.readSharedArray(22);
        sharedArrayBufferPrev[22] = sharedArrayBuffer[22];
    
        sharedArrayBuffer[23] = rc.readSharedArray(23);
        sharedArrayBufferPrev[23] = sharedArrayBuffer[23];
    
        sharedArrayBuffer[24] = rc.readSharedArray(24);
        sharedArrayBufferPrev[24] = sharedArrayBuffer[24];
    
        sharedArrayBuffer[25] = rc.readSharedArray(25);
        sharedArrayBufferPrev[25] = sharedArrayBuffer[25];
    
        sharedArrayBuffer[26] = rc.readSharedArray(26);
        sharedArrayBufferPrev[26] = sharedArrayBuffer[26];
    
        sharedArrayBuffer[27] = rc.readSharedArray(27);
        sharedArrayBufferPrev[27] = sharedArrayBuffer[27];
    
        sharedArrayBuffer[28] = rc.readSharedArray(28);
        sharedArrayBufferPrev[28] = sharedArrayBuffer[28];
    
        sharedArrayBuffer[29] = rc.readSharedArray(29);
        sharedArrayBufferPrev[29] = sharedArrayBuffer[29];
    
        sharedArrayBuffer[30] = rc.readSharedArray(30);
        sharedArrayBufferPrev[30] = sharedArrayBuffer[30];
    
        sharedArrayBuffer[31] = rc.readSharedArray(31);
        sharedArrayBufferPrev[31] = sharedArrayBuffer[31];
    
        sharedArrayBuffer[32] = rc.readSharedArray(32);
        sharedArrayBufferPrev[32] = sharedArrayBuffer[32];
    
        sharedArrayBuffer[33] = rc.readSharedArray(33);
        sharedArrayBufferPrev[33] = sharedArrayBuffer[33];
    
        sharedArrayBuffer[34] = rc.readSharedArray(34);
        sharedArrayBufferPrev[34] = sharedArrayBuffer[34];
    
        sharedArrayBuffer[35] = rc.readSharedArray(35);
        sharedArrayBufferPrev[35] = sharedArrayBuffer[35];
    
        sharedArrayBuffer[36] = rc.readSharedArray(36);
        sharedArrayBufferPrev[36] = sharedArrayBuffer[36];
    
        sharedArrayBuffer[37] = rc.readSharedArray(37);
        sharedArrayBufferPrev[37] = sharedArrayBuffer[37];
    
        sharedArrayBuffer[38] = rc.readSharedArray(38);
        sharedArrayBufferPrev[38] = sharedArrayBuffer[38];
    
        sharedArrayBuffer[39] = rc.readSharedArray(39);
        sharedArrayBufferPrev[39] = sharedArrayBuffer[39];
    
        sharedArrayBuffer[40] = rc.readSharedArray(40);
        sharedArrayBufferPrev[40] = sharedArrayBuffer[40];
    
        sharedArrayBuffer[41] = rc.readSharedArray(41);
        sharedArrayBufferPrev[41] = sharedArrayBuffer[41];
    
        sharedArrayBuffer[42] = rc.readSharedArray(42);
        sharedArrayBufferPrev[42] = sharedArrayBuffer[42];
    
        sharedArrayBuffer[43] = rc.readSharedArray(43);
        sharedArrayBufferPrev[43] = sharedArrayBuffer[43];
    
        sharedArrayBuffer[44] = rc.readSharedArray(44);
        sharedArrayBufferPrev[44] = sharedArrayBuffer[44];
    
        sharedArrayBuffer[45] = rc.readSharedArray(45);
        sharedArrayBufferPrev[45] = sharedArrayBuffer[45];
    
        sharedArrayBuffer[46] = rc.readSharedArray(46);
        sharedArrayBufferPrev[46] = sharedArrayBuffer[46];
    
        sharedArrayBuffer[47] = rc.readSharedArray(47);
        sharedArrayBufferPrev[47] = sharedArrayBuffer[47];
    
        sharedArrayBuffer[48] = rc.readSharedArray(48);
        sharedArrayBufferPrev[48] = sharedArrayBuffer[48];
    
        sharedArrayBuffer[49] = rc.readSharedArray(49);
        sharedArrayBufferPrev[49] = sharedArrayBuffer[49];
    
        sharedArrayBuffer[50] = rc.readSharedArray(50);
        sharedArrayBufferPrev[50] = sharedArrayBuffer[50];
    
        sharedArrayBuffer[51] = rc.readSharedArray(51);
        sharedArrayBufferPrev[51] = sharedArrayBuffer[51];
    
        sharedArrayBuffer[52] = rc.readSharedArray(52);
        sharedArrayBufferPrev[52] = sharedArrayBuffer[52];
    
        sharedArrayBuffer[53] = rc.readSharedArray(53);
        sharedArrayBufferPrev[53] = sharedArrayBuffer[53];
    
        sharedArrayBuffer[54] = rc.readSharedArray(54);
        sharedArrayBufferPrev[54] = sharedArrayBuffer[54];
    
        sharedArrayBuffer[55] = rc.readSharedArray(55);
        sharedArrayBufferPrev[55] = sharedArrayBuffer[55];
    
        sharedArrayBuffer[56] = rc.readSharedArray(56);
        sharedArrayBufferPrev[56] = sharedArrayBuffer[56];
    
        sharedArrayBuffer[57] = rc.readSharedArray(57);
        sharedArrayBufferPrev[57] = sharedArrayBuffer[57];
    
        sharedArrayBuffer[58] = rc.readSharedArray(58);
        sharedArrayBufferPrev[58] = sharedArrayBuffer[58];
    
        sharedArrayBuffer[59] = rc.readSharedArray(59);
        sharedArrayBufferPrev[59] = sharedArrayBuffer[59];
    
        sharedArrayBuffer[60] = rc.readSharedArray(60);
        sharedArrayBufferPrev[60] = sharedArrayBuffer[60];
    
        sharedArrayBuffer[61] = rc.readSharedArray(61);
        sharedArrayBufferPrev[61] = sharedArrayBuffer[61];
    
        sharedArrayBuffer[62] = rc.readSharedArray(62);
        sharedArrayBufferPrev[62] = sharedArrayBuffer[62];
    
        sharedArrayBuffer[63] = rc.readSharedArray(63);
        sharedArrayBufferPrev[63] = sharedArrayBuffer[63];
    }

    // Max of 3200 bytecode. Unroll to save bytecode.
    public void commitWrite() throws GameActionException {
        if(sharedArrayBuffer[0] != sharedArrayBufferPrev[0]){
            rc.writeSharedArray(0, sharedArrayBuffer[0]);
        }
    
        if(sharedArrayBuffer[1] != sharedArrayBufferPrev[1]){
            rc.writeSharedArray(1, sharedArrayBuffer[1]);
        }
    
        if(sharedArrayBuffer[2] != sharedArrayBufferPrev[2]){
            rc.writeSharedArray(2, sharedArrayBuffer[2]);
        }
    
        if(sharedArrayBuffer[3] != sharedArrayBufferPrev[3]){
            rc.writeSharedArray(3, sharedArrayBuffer[3]);
        }
    
        if(sharedArrayBuffer[4] != sharedArrayBufferPrev[4]){
            rc.writeSharedArray(4, sharedArrayBuffer[4]);
        }
    
        if(sharedArrayBuffer[5] != sharedArrayBufferPrev[5]){
            rc.writeSharedArray(5, sharedArrayBuffer[5]);
        }
    
        if(sharedArrayBuffer[6] != sharedArrayBufferPrev[6]){
            rc.writeSharedArray(6, sharedArrayBuffer[6]);
        }
    
        if(sharedArrayBuffer[7] != sharedArrayBufferPrev[7]){
            rc.writeSharedArray(7, sharedArrayBuffer[7]);
        }
    
        if(sharedArrayBuffer[8] != sharedArrayBufferPrev[8]){
            rc.writeSharedArray(8, sharedArrayBuffer[8]);
        }
    
        if(sharedArrayBuffer[9] != sharedArrayBufferPrev[9]){
            rc.writeSharedArray(9, sharedArrayBuffer[9]);
        }
    
        if(sharedArrayBuffer[10] != sharedArrayBufferPrev[10]){
            rc.writeSharedArray(10, sharedArrayBuffer[10]);
        }
    
        if(sharedArrayBuffer[11] != sharedArrayBufferPrev[11]){
            rc.writeSharedArray(11, sharedArrayBuffer[11]);
        }
    
        if(sharedArrayBuffer[12] != sharedArrayBufferPrev[12]){
            rc.writeSharedArray(12, sharedArrayBuffer[12]);
        }
    
        if(sharedArrayBuffer[13] != sharedArrayBufferPrev[13]){
            rc.writeSharedArray(13, sharedArrayBuffer[13]);
        }
    
        if(sharedArrayBuffer[14] != sharedArrayBufferPrev[14]){
            rc.writeSharedArray(14, sharedArrayBuffer[14]);
        }
    
        if(sharedArrayBuffer[15] != sharedArrayBufferPrev[15]){
            rc.writeSharedArray(15, sharedArrayBuffer[15]);
        }
    
        if(sharedArrayBuffer[16] != sharedArrayBufferPrev[16]){
            rc.writeSharedArray(16, sharedArrayBuffer[16]);
        }
    
        if(sharedArrayBuffer[17] != sharedArrayBufferPrev[17]){
            rc.writeSharedArray(17, sharedArrayBuffer[17]);
        }
    
        if(sharedArrayBuffer[18] != sharedArrayBufferPrev[18]){
            rc.writeSharedArray(18, sharedArrayBuffer[18]);
        }
    
        if(sharedArrayBuffer[19] != sharedArrayBufferPrev[19]){
            rc.writeSharedArray(19, sharedArrayBuffer[19]);
        }
    
        if(sharedArrayBuffer[20] != sharedArrayBufferPrev[20]){
            rc.writeSharedArray(20, sharedArrayBuffer[20]);
        }
    
        if(sharedArrayBuffer[21] != sharedArrayBufferPrev[21]){
            rc.writeSharedArray(21, sharedArrayBuffer[21]);
        }
    
        if(sharedArrayBuffer[22] != sharedArrayBufferPrev[22]){
            rc.writeSharedArray(22, sharedArrayBuffer[22]);
        }
    
        if(sharedArrayBuffer[23] != sharedArrayBufferPrev[23]){
            rc.writeSharedArray(23, sharedArrayBuffer[23]);
        }
    
        if(sharedArrayBuffer[24] != sharedArrayBufferPrev[24]){
            rc.writeSharedArray(24, sharedArrayBuffer[24]);
        }
    
        if(sharedArrayBuffer[25] != sharedArrayBufferPrev[25]){
            rc.writeSharedArray(25, sharedArrayBuffer[25]);
        }
    
        if(sharedArrayBuffer[26] != sharedArrayBufferPrev[26]){
            rc.writeSharedArray(26, sharedArrayBuffer[26]);
        }
    
        if(sharedArrayBuffer[27] != sharedArrayBufferPrev[27]){
            rc.writeSharedArray(27, sharedArrayBuffer[27]);
        }
    
        if(sharedArrayBuffer[28] != sharedArrayBufferPrev[28]){
            rc.writeSharedArray(28, sharedArrayBuffer[28]);
        }
    
        if(sharedArrayBuffer[29] != sharedArrayBufferPrev[29]){
            rc.writeSharedArray(29, sharedArrayBuffer[29]);
        }
    
        if(sharedArrayBuffer[30] != sharedArrayBufferPrev[30]){
            rc.writeSharedArray(30, sharedArrayBuffer[30]);
        }
    
        if(sharedArrayBuffer[31] != sharedArrayBufferPrev[31]){
            rc.writeSharedArray(31, sharedArrayBuffer[31]);
        }
    
        if(sharedArrayBuffer[32] != sharedArrayBufferPrev[32]){
            rc.writeSharedArray(32, sharedArrayBuffer[32]);
        }
    
        if(sharedArrayBuffer[33] != sharedArrayBufferPrev[33]){
            rc.writeSharedArray(33, sharedArrayBuffer[33]);
        }
    
        if(sharedArrayBuffer[34] != sharedArrayBufferPrev[34]){
            rc.writeSharedArray(34, sharedArrayBuffer[34]);
        }
    
        if(sharedArrayBuffer[35] != sharedArrayBufferPrev[35]){
            rc.writeSharedArray(35, sharedArrayBuffer[35]);
        }
    
        if(sharedArrayBuffer[36] != sharedArrayBufferPrev[36]){
            rc.writeSharedArray(36, sharedArrayBuffer[36]);
        }
    
        if(sharedArrayBuffer[37] != sharedArrayBufferPrev[37]){
            rc.writeSharedArray(37, sharedArrayBuffer[37]);
        }
    
        if(sharedArrayBuffer[38] != sharedArrayBufferPrev[38]){
            rc.writeSharedArray(38, sharedArrayBuffer[38]);
        }
    
        if(sharedArrayBuffer[39] != sharedArrayBufferPrev[39]){
            rc.writeSharedArray(39, sharedArrayBuffer[39]);
        }
    
        if(sharedArrayBuffer[40] != sharedArrayBufferPrev[40]){
            rc.writeSharedArray(40, sharedArrayBuffer[40]);
        }
    
        if(sharedArrayBuffer[41] != sharedArrayBufferPrev[41]){
            rc.writeSharedArray(41, sharedArrayBuffer[41]);
        }
    
        if(sharedArrayBuffer[42] != sharedArrayBufferPrev[42]){
            rc.writeSharedArray(42, sharedArrayBuffer[42]);
        }
    
        if(sharedArrayBuffer[43] != sharedArrayBufferPrev[43]){
            rc.writeSharedArray(43, sharedArrayBuffer[43]);
        }
    
        if(sharedArrayBuffer[44] != sharedArrayBufferPrev[44]){
            rc.writeSharedArray(44, sharedArrayBuffer[44]);
        }
    
        if(sharedArrayBuffer[45] != sharedArrayBufferPrev[45]){
            rc.writeSharedArray(45, sharedArrayBuffer[45]);
        }
    
        if(sharedArrayBuffer[46] != sharedArrayBufferPrev[46]){
            rc.writeSharedArray(46, sharedArrayBuffer[46]);
        }
    
        if(sharedArrayBuffer[47] != sharedArrayBufferPrev[47]){
            rc.writeSharedArray(47, sharedArrayBuffer[47]);
        }
    
        if(sharedArrayBuffer[48] != sharedArrayBufferPrev[48]){
            rc.writeSharedArray(48, sharedArrayBuffer[48]);
        }
    
        if(sharedArrayBuffer[49] != sharedArrayBufferPrev[49]){
            rc.writeSharedArray(49, sharedArrayBuffer[49]);
        }
    
        if(sharedArrayBuffer[50] != sharedArrayBufferPrev[50]){
            rc.writeSharedArray(50, sharedArrayBuffer[50]);
        }
    
        if(sharedArrayBuffer[51] != sharedArrayBufferPrev[51]){
            rc.writeSharedArray(51, sharedArrayBuffer[51]);
        }
    
        if(sharedArrayBuffer[52] != sharedArrayBufferPrev[52]){
            rc.writeSharedArray(52, sharedArrayBuffer[52]);
        }
    
        if(sharedArrayBuffer[53] != sharedArrayBufferPrev[53]){
            rc.writeSharedArray(53, sharedArrayBuffer[53]);
        }
    
        if(sharedArrayBuffer[54] != sharedArrayBufferPrev[54]){
            rc.writeSharedArray(54, sharedArrayBuffer[54]);
        }
    
        if(sharedArrayBuffer[55] != sharedArrayBufferPrev[55]){
            rc.writeSharedArray(55, sharedArrayBuffer[55]);
        }
    
        if(sharedArrayBuffer[56] != sharedArrayBufferPrev[56]){
            rc.writeSharedArray(56, sharedArrayBuffer[56]);
        }
    
        if(sharedArrayBuffer[57] != sharedArrayBufferPrev[57]){
            rc.writeSharedArray(57, sharedArrayBuffer[57]);
        }
    
        if(sharedArrayBuffer[58] != sharedArrayBufferPrev[58]){
            rc.writeSharedArray(58, sharedArrayBuffer[58]);
        }
    
        if(sharedArrayBuffer[59] != sharedArrayBufferPrev[59]){
            rc.writeSharedArray(59, sharedArrayBuffer[59]);
        }
    
        if(sharedArrayBuffer[60] != sharedArrayBufferPrev[60]){
            rc.writeSharedArray(60, sharedArrayBuffer[60]);
        }
    
        if(sharedArrayBuffer[61] != sharedArrayBufferPrev[61]){
            rc.writeSharedArray(61, sharedArrayBuffer[61]);
        }
    
        if(sharedArrayBuffer[62] != sharedArrayBufferPrev[62]){
            rc.writeSharedArray(62, sharedArrayBuffer[62]);
        }
    
        if(sharedArrayBuffer[63] != sharedArrayBufferPrev[63]){
            rc.writeSharedArray(63, sharedArrayBuffer[63]);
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

    public int readBits(int startingBitIdx, int length) { 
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
