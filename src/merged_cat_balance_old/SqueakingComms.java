package merged_cat_balance_old;

import battlecode.common.*;

public class SqueakingComms {

    /* SQUEAKING CONSTANTS */
    static final int MESSAGE_TYPE_NUM_BITS = 3;
    static final int SYMMETRY_MESSAGE_TYPE = 0;
    static final int SECTOR_EXPLORATION_MESSAGE_TYPE = 1;
    static final int ASSIGNMENT_REQUEST_MESSAGE_TYPE = 2;
    static final int ASSIGNMENT_RESPONSE_MESSAGE_TYPE = 3;
    static final int COMBAT_CONTACT_MESSAGE_TYPE = 4;
    static final int COMBAT_STATUS_MESSAGE_TYPE = 5;
    static final int RETURNING_WITH_SYMMETRY_INFO_MESSAGE_TYPE = 6;
    static final int RETURNING_WITH_CHEESE_MINE_INFO_MESSAGE_TYPE = 7;

    // Returning with info constants.
    static final int RETURNING_WITH_INFO_CLOSEST_DIST_TO_KRAT_NUM_BITS = 6; // Max 60 <= 64
    static final int RETURNING_WITH_INFO_SYMMETRY_NUM_BITS = 3;

    // Sector exploration constants.
    static final int SECTOR_ID_NUM_BITS = 8; // up to 256 sectors (actual is 144)
    static final int SECTOR_LOC_IDX_NUM_BITS = 5; // up to 32 locations per sector (actual is 25)
    static final int EXPLORED_SECTOR_VAL = (1 << SECTOR_LOC_IDX_NUM_BITS) - 1; // All bits 1s for loc idx indicates explored sector with no cheese mine.
    // Assignment constants.
    static final int BRAT_ASSIGNMENT_NUM_BITS = 1; // Change this if we add more assignments.
    static final int BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS = 32 - (MESSAGE_TYPE_NUM_BITS + BRAT_ASSIGNMENT_NUM_BITS + SECTOR_ID_NUM_BITS + Constants.CODE_BITS); // Remaining bits after, added 1 for buffer lmao. Shld be ~12.
    static final int BRAT_ASSIGNMENT_ROBOT_ID_MOD = 1 << (BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS - 1);

    static int SQUEAK_CODE;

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

    public void sendReturningWithSymmetryInfo(int symmetryIdx, int minDistToKrat) throws GameActionException {
        minDistToKrat = Math.min(minDistToKrat, 60);
        Util.addToIndicatorString("Sending MDTK: " + minDistToKrat);
        int[] messageData = {
            SqueakingComms.RETURNING_WITH_SYMMETRY_INFO_MESSAGE_TYPE,
            symmetryIdx,
            minDistToKrat
        };
        int[] messageBitCounts = {SqueakingComms.MESSAGE_TYPE_NUM_BITS, 2, SqueakingComms.RETURNING_WITH_INFO_CLOSEST_DIST_TO_KRAT_NUM_BITS};
        int message = constructMessage(messageData, messageBitCounts);
        Util.addToIndicatorString("Squeaking sym TNB: " + symmetryIdx + ", " + minDistToKrat);
        Util.log("Squeaking sym TNB: " + symmetryIdx + ", " + minDistToKrat);
        squeakEncoded(message);
    }


    public void sendReturningWithCheeseMineInfo(int newCheeseMineSector, int newCheeseMineLocIdx, int minDistToKrat) throws GameActionException {
        minDistToKrat = Math.min(minDistToKrat, 60);
        Util.addToIndicatorString("Sending MDTK: " + minDistToKrat);
        int[] messageData = {
            SqueakingComms.RETURNING_WITH_CHEESE_MINE_INFO_MESSAGE_TYPE,
            newCheeseMineSector,
            newCheeseMineLocIdx,
            minDistToKrat
        };
        int[] messageBitCounts = {
            SqueakingComms.MESSAGE_TYPE_NUM_BITS,
            SqueakingComms.SECTOR_ID_NUM_BITS,
            SqueakingComms.SECTOR_LOC_IDX_NUM_BITS,
            SqueakingComms.RETURNING_WITH_INFO_CLOSEST_DIST_TO_KRAT_NUM_BITS
        };
        int message = constructMessage(messageData, messageBitCounts);
        Util.addToIndicatorString("Squeaking sec TNB: " + newCheeseMineSector + ", " + newCheeseMineLocIdx + ", " + minDistToKrat);
        Util.log("Squeaking sec TNB: " + newCheeseMineSector + ", " + newCheeseMineLocIdx + ", " + minDistToKrat);
        squeakEncoded(message);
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
        Util.log("Sending squeak: " + message);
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

    public boolean verifyMessage(int received) {
        return (received & SQUEAK_CODE) == SQUEAK_CODE;
    }

    public int removeSqueakCode(int received) {
        return received >> Constants.CODE_BITS;
    }
}
