package dirt_trapping_squeak_gpt14;

import battlecode.common.*;

public class SqueakingComms {

    /* SQUEAKING CONSTANTS */
    static final int MESSAGE_TYPE_NUM_BITS = 3;
    static final int SYMMETRY_MESSAGE_TYPE = 0;
    static final int SECTOR_EXPLORATION_MESSAGE_TYPE = 1;
    static final int ASSIGNMENT_REQUEST_MESSAGE_TYPE = 2;
    static final int ASSIGNMENT_RESPONSE_MESSAGE_TYPE = 3;

    // Combat squeaking (local, short-range).
    static final int COMBAT_CONTACT_MESSAGE_TYPE = 4;
    static final int COMBAT_ACK_MESSAGE_TYPE = 5;
    static final int COMBAT_PING_MESSAGE_TYPE = 6;
    static int SQUEAK_CODE;

    // Sector exploration constants.
    static final int SECTOR_ID_NUM_BITS = 8; // up to 256 sectors (actual is 144)
    static final int SECTOR_LOC_IDX_NUM_BITS = 5; // up to 32 locations per sector (actual is 25)
    static final int EXPLORED_SECTOR_VAL = (1 << SECTOR_LOC_IDX_NUM_BITS) - 1; // All bits 1s for loc idx indicates explored sector with no cheese mine.
    // Assignment constants.
    static final int BRAT_ASSIGNMENT_NUM_BITS = 1; // Change this if we add more assignments.
    static final int BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS = 32 - (MESSAGE_TYPE_NUM_BITS + BRAT_ASSIGNMENT_NUM_BITS + SECTOR_ID_NUM_BITS + Constants.CODE_BITS); // Remaining bits after, added 1 for buffer lmao. Shld be ~12.
    static final int BRAT_ASSIGNMENT_ROBOT_ID_MOD = 1 << (BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS - 1);

    static RobotController rc;
    static Robot robot;

    public SqueakingComms(RobotController rc, Robot robot) {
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

    public int extractMessage(int message, int startBit, int length) {
        return (message >> startBit) & ((1 << length) - 1);
    }

    public int getSqueakType(int message) {
        return extractMessage(message, 0, MESSAGE_TYPE_NUM_BITS);
    }

    // Message type, horizontal symmetry, vertical symmetry, rotational symmetry (4 bits)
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
        for(int i = 0; i < 3; i++){
            if(extractMessage(message, MESSAGE_TYPE_NUM_BITS + i, 1) == 0) {
                robot.possibleSymmetries[i] = null;
            }
        }
    }

    // Message type, map loc, sector status, map loc, sector status (2 + 12 + 1 bits).
    // TODO: Rn this assumes the info is a cheese mine lol.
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
        int[] messageBitCounts = {MESSAGE_TYPE_NUM_BITS,
                                  SECTOR_ID_NUM_BITS,
                                  SECTOR_LOC_IDX_NUM_BITS};
        int message = constructMessage(messageData, messageBitCounts);
        Util.addToIndicatorString("Squeaking sector info: " + message);
        squeakEncoded(message);
    }

    public void processExplorationInfo(int message) {
        int sectorId = extractMessage(message, MESSAGE_TYPE_NUM_BITS, SECTOR_ID_NUM_BITS);
        int locIdx = extractMessage(message, MESSAGE_TYPE_NUM_BITS + SECTOR_ID_NUM_BITS, SECTOR_LOC_IDX_NUM_BITS);

        if(locIdx == EXPLORED_SECTOR_VAL && !Util.sectorIsMarkedExplored(sectorId)) {
            // Update that sector as explored.
            Util.markSectorExplored(sectorId);
            robot.totalNumUnexplored -= 1;
        } else if(locIdx != EXPLORED_SECTOR_VAL) {
            // Update that sector as having a cheese mine.
            if(!Util.sectorIsMarkedCheeseMine(sectorId)) {
                Util.log("Adding sector ID: " + sectorId);
                robot.cheeseMineSectors.add(sectorId);
                robot.totalNumUnexplored -= 1;
            }
            Util.log("Adding sector ID: " + sectorId + " loc idx: " + locIdx);
            Util.markSectorCheeseMine(sectorId, locIdx);

            // If symmetry is confirmed, also update the corresponding sector via symmetry.
            if(robot.confirmedSymmetry != null) {
                MapLocation originalLoc = Util.getSectorCheeseMineLoc(sectorId);
                MapLocation symLoc = Util.applySymmetry(originalLoc, robot.confirmedSymmetry);
                int symSectorId = Util.getSectorIdFromLocation(symLoc);
                int symSectorLocIdx = Util.getSectorCellIndexFromLocation(symLoc);

                if(Util.sectorIsMarkedUnexplored(symSectorId)) {
                    Util.markSectorCheeseMine(symSectorId, symSectorLocIdx);
                    Util.log("Adding sym sector ID: " + symSectorId + " loc idx: " + symSectorLocIdx);
                    robot.cheeseMineSectors.add(symSectorId);
                    robot.totalNumUnexplored -= 1;
                }
            }
        }
    }

    // Message type, horizontal symmetry, vertical symmetry, rotational symmetry (4 bits)
    public void sendAssignmentRequest() throws GameActionException {
        int[] messageData = {
            ASSIGNMENT_REQUEST_MESSAGE_TYPE
        };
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
        int[] messageBitCounts = {MESSAGE_TYPE_NUM_BITS, BRAT_ASSIGNMENT_NUM_BITS, SECTOR_ID_NUM_BITS, BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS};
        int message = constructMessage(messageData, messageBitCounts);
        Util.addToIndicatorString("Squeaking assignment response: " + message);
        squeakEncoded(message);
    }

    public int[] processAssignmentResponse(int message) {
        int assignmentTypeCode = extractMessage(message, MESSAGE_TYPE_NUM_BITS, BRAT_ASSIGNMENT_NUM_BITS);
        BratAssignmentType assignmentType = BratAssignmentType.fromCode(assignmentTypeCode);
        int sectorId = extractMessage(message, MESSAGE_TYPE_NUM_BITS + BRAT_ASSIGNMENT_NUM_BITS, SECTOR_ID_NUM_BITS);
        int robotIdMod = extractMessage(message, MESSAGE_TYPE_NUM_BITS + BRAT_ASSIGNMENT_NUM_BITS + SECTOR_ID_NUM_BITS, BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS);

        if(rc.getID() % BRAT_ASSIGNMENT_ROBOT_ID_MOD == robotIdMod) {
            return new int[] {assignmentType.getCode(), sectorId};
        }

        return null;
    }

    public boolean squeakEncoded(int message) {
        if (message < (1 << (32-Constants.CODE_BITS))) {
            message = shiftMessage(message, Constants.CODE_BITS);
            message |= SQUEAK_CODE;
            rc.squeak(message);
            if (robot != null) robot.squeakedThisTurn = true;
            return true;
        }
        Util.logError("Failed to squeak encoded message: " + message);
        return false;
    }

    // ------------------------------------------------------------
    // Combat message helpers
    // ------------------------------------------------------------

    /**
     * CONTACT: high-information local combat report.
     * NOTE: message code (team) consumes Constants.CODE_BITS at the bottom; message type consumes 3 bits.
     * Keep payload <= (32 - Constants.CODE_BITS - MESSAGE_TYPE_NUM_BITS) = 22 bits.
     *
     * Payload fields (22 bits total):
     *  - focusHash (3): (enemyId & 7) for focus-fire
     *  - enemyDir (3): direction from sender to focused enemy / enemy centroid
     *  - enemyDistB (2): 0 adj to sender, 1 (2-3), 2 (4-5), 3 (6+)
     *  - need (3): 0..7
     *  - enemyCntB (2): 0:1, 1:2, 2:3-4, 3:5+
     *  - friendlyCntB (2): same buckets
     *  - objective (2): 0 none, 1 mine, 2 krat, 3 both
     *  - minerActive (1): 1 if sender is actively mining
     *  - cheeseB (2): 0:0, 1:1-5, 2:6-12, 3:13+
     *  - responderCap (2): 0 none, 1:1, 2:2, 3:3+
     */
    /**
 * CONTACT: frontline signal with compact, high-value combat info.
 *
 * Bit budget:
 *   - 3 bits message type (reserved)
 *   - 7 bits squeak code (reserved, applied externally)
 *   - 22 bits payload here
 *
 * Payload (22 bits):
 *  - focusHash (3): focus enemy ID hash = (enemyId & 7)
 *  - enemyDir (3): dir8 from sender to focus (or enemy centroid)
 *  - enemyDistB (2): 0 adj, 1:2-3, 2:4-5, 3:6+
 *  - need (3): 0..7 (higher = needs help / losing)
 *  - enemyCntB (2): 0:1, 1:2, 2:3-4, 3:5+
 *  - friendlyCntB (2): 0:0-1, 1:2, 2:3-4, 3:5+
 *  - mineState (2): 0 none/unknown, 1 ours, 2 contested, 3 enemy controls
 *  - minerActive (1): sender is actively mining / harvesting
 *  - senderCheeseHigh (1): sender is carrying "economy-relevant" cheese (coarse)
 *  - responderCap (2): 0 none, 1:1, 2:2, 3:3+
 *  - focusEnemyCarrying (1): focus enemy carries cheese (coarse boolean)
 */
public void sendCombatContact(
        int focusHash,
        int enemyDirCode,
        int enemyDistBucket,
        int need,
        int enemyCountBucket,
        int friendlyCountBucket,
        int mineState,
        int minerActive,
        int senderCheeseHigh,
        int responderCap,
        int focusEnemyCarrying
) throws GameActionException {
    int[] data = {
            COMBAT_CONTACT_MESSAGE_TYPE,
            focusHash & 7,
            enemyDirCode & 7,
            enemyDistBucket & 3,
            need & 7,
            enemyCountBucket & 3,
            friendlyCountBucket & 3,
            mineState & 3,
            minerActive & 1,
            senderCheeseHigh & 1,
            responderCap & 3,
            focusEnemyCarrying & 1
    };
    int[] bits = {MESSAGE_TYPE_NUM_BITS, 3, 3, 2, 3, 2, 2, 2, 1, 1, 2, 1};
    squeakEncoded(constructMessage(data, bits));
}


    /**
     * ACK/COMMIT: responder presence + intent.
     * Payload (<=22 bits):
     *  - moveDir (3)
     *  - eta (2)
     *  - hpBucket (4): 1..10
     *  - cheeseB (2)
     *  - commit (1)
     *  - focusHash (3)
     *  - chokeB (2): 0 open, 1 mild, 2 tight, 3 blocked-ish
     * Remaining bits are reserved (0).
     */
    public void sendCombatAck(int moveDirCode, int etaBucket, int hpBucket, int cheeseBucket, int commit, int focusHash, int chokeBucket) throws GameActionException {
        int[] data = {COMBAT_ACK_MESSAGE_TYPE,
                moveDirCode & 7,
                etaBucket & 3,
                hpBucket & 15,
                cheeseBucket & 3,
                commit & 1,
                focusHash & 7,
                chokeBucket & 3,
                0};
        int[] bits = {MESSAGE_TYPE_NUM_BITS, 3, 2, 4, 2, 1, 3, 2, 5};
        squeakEncoded(constructMessage(data, bits));
    }

    /**
     * PING: cheap periodic presence.
     * Payload:
     *  - hpBucket (4)
     *  - cheeseB (2)
     *  - flags (2): bit0 engaged, bit1 miningActive
     */
    public void sendCombatPing(int hpBucket, int cheeseBucket, int flags) throws GameActionException {
        int[] data = {COMBAT_PING_MESSAGE_TYPE, hpBucket & 15, cheeseBucket & 3, flags & 3};
        int[] bits = {MESSAGE_TYPE_NUM_BITS, 4, 2, 2};
        squeakEncoded(constructMessage(data, bits));
    }

    public boolean verifyMessage(int received) {
        return (received & SQUEAK_CODE) == SQUEAK_CODE;
    }

    public int removeSqueakCode(int received) {
        return received >> Constants.CODE_BITS;
    }
}
