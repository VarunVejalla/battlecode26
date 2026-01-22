package decision_making_squeak;

import battlecode.common.*;

public class SqueakingComms {

    /* SQUEAKING CONSTANTS */
    static final int MESSAGE_TYPE_NUM_BITS = 3;
    static final int SYMMETRY_MESSAGE_TYPE = 0;
    static final int SECTOR_EXPLORATION_MESSAGE_TYPE = 1;
    static final int ASSIGNMENT_REQUEST_MESSAGE_TYPE = 2;
    static final int ASSIGNMENT_RESPONSE_MESSAGE_TYPE = 3;

    // Combat message types
    static final int COMBAT_CONTACT_MESSAGE_TYPE = 4;
    static final int COMBAT_ACK_MESSAGE_TYPE = 5;

    static int SQUEAK_CODE;

    // -----------------------------
    // Combat payload (SIMPLIFIED)
    // -----------------------------
    // CONTACT payload (code removed):
    // [enemyCountBucket:2][needHelp:3][enemyDir:3][type:3]
    static final int COMBAT_DIR_BITS = 3;     // 0..7
    static final int COMBAT_NEED_BITS = 3;    // 0..7
    static final int COMBAT_ECNT_BITS = 2;    // 0..3 (bucket)

    static final int COMBAT_CONTACT_TYPE_SHIFT = 0;
    static final int COMBAT_CONTACT_ENEMY_DIR_SHIFT =
            COMBAT_CONTACT_TYPE_SHIFT + MESSAGE_TYPE_NUM_BITS; // 3
    static final int COMBAT_CONTACT_NEED_SHIFT =
            COMBAT_CONTACT_ENEMY_DIR_SHIFT + COMBAT_DIR_BITS; // 6
    static final int COMBAT_CONTACT_ECNT_SHIFT =
            COMBAT_CONTACT_NEED_SHIFT + COMBAT_NEED_BITS; // 9

    static final int COMBAT_DIR_MASK = (1 << COMBAT_DIR_BITS) - 1;     // 0x7
    static final int COMBAT_NEED_MASK = (1 << COMBAT_NEED_BITS) - 1;   // 0x7
    static final int COMBAT_ECNT_MASK = (1 << COMBAT_ECNT_BITS) - 1;   // 0x3

    // ACK payload (code removed):
    // [etaBucket:2][targetDir:3][type:3]
    static final int COMBAT_ETA_BITS = 2; // 0..3

    static final int COMBAT_ACK_TYPE_SHIFT = 0;
    static final int COMBAT_ACK_TARGET_DIR_SHIFT =
            COMBAT_ACK_TYPE_SHIFT + MESSAGE_TYPE_NUM_BITS; // 3
    static final int COMBAT_ACK_ETA_SHIFT =
            COMBAT_ACK_TARGET_DIR_SHIFT + COMBAT_DIR_BITS; // 6

    static final int COMBAT_ETA_MASK = (1 << COMBAT_ETA_BITS) - 1; // 0x3

    // -----------------------------
    // Sector exploration constants
    // -----------------------------
    static final int SECTOR_ID_NUM_BITS = 8; // up to 256 sectors (actual is 144)
    static final int SECTOR_LOC_IDX_NUM_BITS = 5; // up to 32 locations per sector (actual is 25)
    static final int EXPLORED_SECTOR_VAL = (1 << SECTOR_LOC_IDX_NUM_BITS) - 1;

    // Assignment constants
    static final int BRAT_ASSIGNMENT_NUM_BITS = 1;
    static final int BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS =
            32 - (MESSAGE_TYPE_NUM_BITS + BRAT_ASSIGNMENT_NUM_BITS + SECTOR_ID_NUM_BITS + Constants.CODE_BITS);
    static final int BRAT_ASSIGNMENT_ROBOT_ID_MOD = 1 << (BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS - 1);

    static RobotController rc;
    static Robot robot;

    public SqueakingComms(RobotController rc, Robot robot) {
        SqueakingComms.rc = rc;
        SqueakingComms.robot = robot;
        if (rc.getTeam() == Team.A) {
            SQUEAK_CODE = Constants.A_CODE;
        } else {
            SQUEAK_CODE = Constants.B_CODE;
        }
    }

    /* SQUEAKING FUNCTIONS */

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

    public int extractMessage(int message, int startBit, int length) {
        return (message >> startBit) & ((1 << length) - 1);
    }

    public int getSqueakType(int message) {
        return extractMessage(message, 0, MESSAGE_TYPE_NUM_BITS);
    }

    // -----------------------------
    // Direction helpers (3-bit encoding)
    // -----------------------------

    /**
     * Encodes an 8-way Direction into 0..7.
     * Returns -1 if direction is null or CENTER.
     *
     * Mapping (clockwise):
     * 0=N,1=NE,2=E,3=SE,4=S,5=SW,6=W,7=NW
     */
    public int dirTo3(Direction d) {
        if (d == null || d == Direction.CENTER) return -1;
        switch (d) {
            case NORTH: return 0;
            case NORTHEAST: return 1;
            case EAST: return 2;
            case SOUTHEAST: return 3;
            case SOUTH: return 4;
            case SOUTHWEST: return 5;
            case WEST: return 6;
            case NORTHWEST: return 7;
            default: return -1;
        }
    }

    public Direction dirFrom3(int v) {
        v &= 7;
        switch (v) {
            case 0: return Direction.NORTH;
            case 1: return Direction.NORTHEAST;
            case 2: return Direction.EAST;
            case 3: return Direction.SOUTHEAST;
            case 4: return Direction.SOUTH;
            case 5: return Direction.SOUTHWEST;
            case 6: return Direction.WEST;
            case 7: return Direction.NORTHWEST;
            default: return Direction.NORTH;
        }
    }

    /**
     * etaBucket from minMoves:
     * 0 => 0-1
     * 1 => 2-3
     * 2 => 4-5
     * 3 => 6+
     */
    public int etaBucketFromMoves(int moves) {
        if (moves <= 1) return 0;
        if (moves <= 3) return 1;
        if (moves <= 5) return 2;
        return 3;
    }

    // -----------------------------
    // Symmetry
    // -----------------------------

    public void sendSymmetryInfo(SymmetryType[] possibleSymmetries) throws GameActionException {
        int[] messageData = {
                SYMMETRY_MESSAGE_TYPE,
                possibleSymmetries[0] != null ? 1 : 0,
                possibleSymmetries[1] != null ? 1 : 0,
                possibleSymmetries[2] != null ? 1 : 0
        };
        int[] messageBitCounts = {MESSAGE_TYPE_NUM_BITS, 1, 1, 1};
        int message = constructMessage(messageData, messageBitCounts);
        Util.addToIndicatorString("Squeaking symmetry info: " + message);
        squeakEncoded(message);
    }

    public void processSymmetryInfo(int message) {
        for (int i = 0; i < 3; i++) {
            if (extractMessage(message, MESSAGE_TYPE_NUM_BITS + i, 1) == 0) {
                robot.possibleSymmetries[i] = null;
            }
        }
    }

    // -----------------------------
    // Sector exploration
    // -----------------------------

    public void sendCheeseMineLoc(int newCheeseMineSector, int newCheeseMineLocIdx) throws GameActionException {
        int[] messageData = {
                SECTOR_EXPLORATION_MESSAGE_TYPE,
                newCheeseMineSector,
                newCheeseMineLocIdx
        };
        int[] messageBitCounts = {
                MESSAGE_TYPE_NUM_BITS,
                SECTOR_ID_NUM_BITS,
                SECTOR_LOC_IDX_NUM_BITS
        };
        int message = constructMessage(messageData, messageBitCounts);
        Util.addToIndicatorString("Squeaking sector info: " + message);
        squeakEncoded(message);
    }

    public void sendSectorExplored(int newSectorExplored) throws GameActionException {
        int[] messageData = {
                SECTOR_EXPLORATION_MESSAGE_TYPE,
                newSectorExplored,
                EXPLORED_SECTOR_VAL
        };
        int[] messageBitCounts = {
                MESSAGE_TYPE_NUM_BITS,
                SECTOR_ID_NUM_BITS,
                SECTOR_LOC_IDX_NUM_BITS
        };
        int message = constructMessage(messageData, messageBitCounts);
        Util.addToIndicatorString("Squeaking sector info: " + message);
        squeakEncoded(message);
    }

    public void processExplorationInfo(int message) {
        int sectorId = extractMessage(message, MESSAGE_TYPE_NUM_BITS, SECTOR_ID_NUM_BITS);
        int locIdx = extractMessage(message, MESSAGE_TYPE_NUM_BITS + SECTOR_ID_NUM_BITS, SECTOR_LOC_IDX_NUM_BITS);

        if (locIdx == EXPLORED_SECTOR_VAL && !Util.sectorIsMarkedExplored(sectorId)) {
            Util.markSectorExplored(sectorId);
            robot.totalNumUnexplored -= 1;
        } else if (locIdx != EXPLORED_SECTOR_VAL) {
            if (!Util.sectorIsMarkedCheeseMine(sectorId)) {
                Util.log("Adding sector ID: " + sectorId);
                robot.cheeseMineSectors.add(sectorId);
                robot.totalNumUnexplored -= 1;
            }
            Util.log("Adding sector ID: " + sectorId + " loc idx: " + locIdx);
            Util.markSectorCheeseMine(sectorId, locIdx);

            if (robot.confirmedSymmetry != null) {
                MapLocation originalLoc = Util.getSectorCheeseMineLoc(sectorId);
                MapLocation symLoc = Util.applySymmetry(originalLoc, robot.confirmedSymmetry);
                int symSectorId = Util.getSectorIdFromLocation(symLoc);
                int symSectorLocIdx = Util.getSectorCellIndexFromLocation(symLoc);

                if (Util.sectorIsMarkedUnexplored(symSectorId)) {
                    Util.markSectorCheeseMine(symSectorId, symSectorLocIdx);
                    Util.log("Adding sym sector ID: " + symSectorId + " loc idx: " + symSectorLocIdx);
                    robot.cheeseMineSectors.add(symSectorId);
                    robot.totalNumUnexplored -= 1;
                }
            }
        }
    }

    // -----------------------------
    // Assignment
    // -----------------------------

    public void sendAssignmentRequest() throws GameActionException {
        int[] messageData = {ASSIGNMENT_REQUEST_MESSAGE_TYPE};
        int[] messageBitCounts = {MESSAGE_TYPE_NUM_BITS};
        int message = constructMessage(messageData, messageBitCounts);
        Util.addToIndicatorString("Squeaking assignment request: " + message);
        squeakEncoded(message);
    }

    public void sendAssignmentResponse(BratAssignmentType assignmentType, int sectorId, int robotId) throws GameActionException {
        int[] messageData = {
                ASSIGNMENT_RESPONSE_MESSAGE_TYPE,
                assignmentType.getCode(),
                sectorId,
                robotId % BRAT_ASSIGNMENT_ROBOT_ID_MOD
        };
        int[] messageBitCounts = {
                MESSAGE_TYPE_NUM_BITS,
                BRAT_ASSIGNMENT_NUM_BITS,
                SECTOR_ID_NUM_BITS,
                BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS
        };
        int message = constructMessage(messageData, messageBitCounts);
        Util.addToIndicatorString("Squeaking assignment response: " + message);
        squeakEncoded(message);
    }

    public int[] processAssignmentResponse(int message) {
        int assignmentTypeCode = extractMessage(message, MESSAGE_TYPE_NUM_BITS, BRAT_ASSIGNMENT_NUM_BITS);
        BratAssignmentType assignmentType = BratAssignmentType.fromCode(assignmentTypeCode);
        int sectorId = extractMessage(message, MESSAGE_TYPE_NUM_BITS + BRAT_ASSIGNMENT_NUM_BITS, SECTOR_ID_NUM_BITS);
        int robotIdMod = extractMessage(
                message,
                MESSAGE_TYPE_NUM_BITS + BRAT_ASSIGNMENT_NUM_BITS + SECTOR_ID_NUM_BITS,
                BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS
        );

        if (rc.getID() % BRAT_ASSIGNMENT_ROBOT_ID_MOD == robotIdMod) {
            return new int[]{assignmentType.getCode(), sectorId};
        }
        return null;
    }

    // -----------------------------
    // Encode/verify
    // -----------------------------

    public boolean squeakEncoded(int message) {
        if (message < (1 << (32 - Constants.CODE_BITS))) {
            message = shiftMessage(message, Constants.CODE_BITS);
            message |= SQUEAK_CODE;
            rc.squeak(message);
            return true;
        }
        Util.logError("Failed to squeak encoded message: " + message);
        return false;
    }

    public boolean verifyMessage(int received) {
        return (received & SQUEAK_CODE) == SQUEAK_CODE;
    }

    public int removeSqueakCode(int received) {
        return received >> Constants.CODE_BITS;
    }

    // -----------------------------
    // Combat (SIMPLIFIED formats)
    // -----------------------------

    /**
     * CONTACT payload fields:
     * enemyDir3 (3 bits), needHelp3 (3 bits), enemyCountBucket2 (2 bits).
     *
     * IMPORTANT: With this simplified format, receivers should NOT attempt to reconstruct
     * an absolute location. They should use msg.getLocation() as the anchor and interpret
     * enemyDir3 as "direction from broadcaster to enemies".
     */
    public void sendCombatContact(int enemyDir3, int needHelp, int enemyCountBucket) throws GameActionException {
        enemyDir3 &= COMBAT_DIR_MASK;
        needHelp &= COMBAT_NEED_MASK;
        enemyCountBucket &= COMBAT_ECNT_MASK;

        int[] messageData = {
                COMBAT_CONTACT_MESSAGE_TYPE,
                enemyDir3,
                needHelp,
                enemyCountBucket
        };
        int[] messageBitCounts = {
                MESSAGE_TYPE_NUM_BITS,
                COMBAT_DIR_BITS,
                COMBAT_NEED_BITS,
                COMBAT_ECNT_BITS
        };
        int message = constructMessage(messageData, messageBitCounts);
        squeakEncoded(message);
    }

    /**
     * Returns {enemyDir3, needHelp0to7, enemyCountBucket}
     */
    public int[] processCombatContact(int payload) {
        int enemyDir3 = extractMessage(payload, COMBAT_CONTACT_ENEMY_DIR_SHIFT, COMBAT_DIR_BITS);
        int need = extractMessage(payload, COMBAT_CONTACT_NEED_SHIFT, COMBAT_NEED_BITS);
        int ecnt = extractMessage(payload, COMBAT_CONTACT_ECNT_SHIFT, COMBAT_ECNT_BITS);
        return new int[]{enemyDir3, need, ecnt};
    }

    /**
     * ACK payload fields:
     * targetDir3 (3 bits), etaBucket2 (2 bits).
     *
     * targetDir3 should be the direction FROM the ACK sender TOWARD the broadcaster (or the fight),
     * so the front line can infer "help is coming from behind" and roughly how far (etaBucket).
     */
    public void sendCombatAck(int targetDir3, int etaBucket) throws GameActionException {
        targetDir3 &= COMBAT_DIR_MASK;
        etaBucket &= COMBAT_ETA_MASK;

        int[] messageData = {
                COMBAT_ACK_MESSAGE_TYPE,
                targetDir3,
                etaBucket
        };
        int[] messageBitCounts = {
                MESSAGE_TYPE_NUM_BITS,
                COMBAT_DIR_BITS,
                COMBAT_ETA_BITS
        };
        int message = constructMessage(messageData, messageBitCounts);
        squeakEncoded(message);
    }

    /**
     * Returns {targetDir3, etaBucket}
     */
    public int[] processCombatAck(int payload) {
        int targetDir3 = extractMessage(payload, COMBAT_ACK_TARGET_DIR_SHIFT, COMBAT_DIR_BITS);
        int etaBucket = extractMessage(payload, COMBAT_ACK_ETA_SHIFT, COMBAT_ETA_BITS);
        return new int[]{targetDir3, etaBucket};
    }
}
