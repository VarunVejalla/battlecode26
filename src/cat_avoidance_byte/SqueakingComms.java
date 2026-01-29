package cat_avoidance_byte;

import battlecode.common.*;

public class SqueakingComms {

    /* SQUEAKING CONSTANTS */
    static final int MESSAGE_TYPE_NUM_BITS = 4;
    static final int SYMMETRY_MESSAGE_TYPE = 0;
    static final int SECTOR_EXPLORATION_MESSAGE_TYPE = 1;
    static final int ASSIGNMENT_REQUEST_MESSAGE_TYPE = 2;
    static final int ASSIGNMENT_RESPONSE_MESSAGE_TYPE = 3;
    static final int COMBAT_CONTACT_MESSAGE_TYPE = 4;
    static final int COMBAT_STATUS_MESSAGE_TYPE = 5;
    static final int RETURNING_WITH_SYMMETRY_INFO_MESSAGE_TYPE = 6;
    static final int RETURNING_WITH_CHEESE_MINE_INFO_MESSAGE_TYPE = 7;
    static final int MINE_STATUS_MESSAGE_TYPE = 8;

    // Returning with info constants.
    static final int RETURNING_WITH_INFO_CLOSEST_DIST_TO_KRAT_NUM_BITS = 6; // Max 60 <= 64
    static final int RETURNING_WITH_INFO_SYMMETRY_NUM_BITS = 3;

    // Sector exploration constants.
    static final int SECTOR_ID_NUM_BITS = 8; // up to 256 sectors (actual is 144)
    static final int SECTOR_LOC_IDX_NUM_BITS = 5; // up to 32 locations per sector (actual is 25)
    static final int EXPLORED_SECTOR_VAL = (1 << SECTOR_LOC_IDX_NUM_BITS) - 1; // All bits 1s for loc idx indicates explored sector with no cheese mine.
    // Assignment constants.
    static final int BRAT_ASSIGNMENT_NUM_BITS = 2; // Change this if we add more assignments.
    static final int BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS = 30 - (MESSAGE_TYPE_NUM_BITS + BRAT_ASSIGNMENT_NUM_BITS + SECTOR_ID_NUM_BITS); // Remaining bits after, added 1 for buffer lmao. Shld be ~19.
    static final int BRAT_ASSIGNMENT_ROBOT_ID_MOD = 1 << (BRAT_ASSIGNMENT_ROBOT_ID_NUM_BITS - 1);

    static RobotController rc;
    static Robot robot;

    // Mine status constants
    static final int ROUND_NUM_NUM_BITS = 11; // Up to round 2048

    public SqueakingComms(RobotController rc, Robot robot) {
        this.rc = rc;
        this.robot = robot;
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
        switch(length) {
            case 1:
                return (message >> startBit) & 0b1;
            case 2:
                return (message >> startBit) & 0b11;
            case 3:
                return (message >> startBit) & 0b111;
            case 4:
                return (message >> startBit) & 0b1111;
            case 5:
                return (message >> startBit) & 0b11111;
            case 6:
                return (message >> startBit) & 0b111111;
            case 7:
                return (message >> startBit) & 0b1111111;
            case 8:
                return (message >> startBit) & 0b11111111;
            case 9:
                return (message >> startBit) & 0b111111111;
            case 10:
                return (message >> startBit) & 0b1111111111;
            case 11:
                return (message >> startBit) & 0b11111111111;
            case 12:
                return (message >> startBit) & 0b111111111111;
            case 13:
                return (message >> startBit) & 0b1111111111111;
            case 14:
                return (message >> startBit) & 0b11111111111111;
            case 15:
                return (message >> startBit) & 0b111111111111111;
            case 16:
                return (message >> startBit) & 0b1111111111111111;
            case 17:
                return (message >> startBit) & 0b11111111111111111;
            case 18:
                return (message >> startBit) & 0b111111111111111111;
            case 19:
                return (message >> startBit) & 0b1111111111111111111;
            case 20:
                return (message >> startBit) & 0b11111111111111111111;
            case 21:
                return (message >> startBit) & 0b111111111111111111111;
            case 22:
                return (message >> startBit) & 0b1111111111111111111111;
            case 23:
                return (message >> startBit) & 0b11111111111111111111111;
            case 24:
                return (message >> startBit) & 0b111111111111111111111111;
            case 25:
                return (message >> startBit) & 0b1111111111111111111111111;
            case 26:
                return (message >> startBit) & 0b11111111111111111111111111;
            case 27:
                return (message >> startBit) & 0b111111111111111111111111111;
            case 28:
                return (message >> startBit) & 0b1111111111111111111111111111;
            case 29:
                return (message >> startBit) & 0b11111111111111111111111111111;
            case 30:
                return (message >> startBit) & 0b111111111111111111111111111111;
            case 31:
                return (message >> startBit) & 0b1111111111111111111111111111111;
            default:
                Util.logError("Squeaking decode error");
                return -1;
        }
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
        // Util.addToIndicatorString("Squeaking symmetry info: " + message);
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
        // Util.addToIndicatorString("Squeaking sector info: " + message);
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
        // Util.addToIndicatorString("Squeaking sector info: " + message);
        squeakEncoded(message);
    }

    public void processExplorationInfo(int message) {
        int sectorId = extractMessage(message, MESSAGE_TYPE_NUM_BITS, SECTOR_ID_NUM_BITS);
        int locIdx = extractMessage(message, MESSAGE_TYPE_NUM_BITS + SECTOR_ID_NUM_BITS, SECTOR_LOC_IDX_NUM_BITS);

        if(locIdx == EXPLORED_SECTOR_VAL && !MapManager.sectorIsMarkedExplored(sectorId)) {
            // Update that sector as explored.
            MapManager.markSectorExplored(sectorId);
            robot.totalNumUnexplored -= 1;
        } else if(locIdx != EXPLORED_SECTOR_VAL) {
            // Update that sector as having a cheese mine.
            if(!MapManager.sectorIsMarkedCheeseMine(sectorId)) {
                robot.cheeseMineSectors.add(sectorId);
                robot.totalNumUnexplored -= 1;
            }
            MapManager.markSectorCheeseMine(sectorId, locIdx);

            // If symmetry is confirmed, also update the corresponding sector via symmetry.
            if(robot.confirmedSymmetry != null) {
                MapLocation originalLoc = MapManager.getSectorCheeseMineLoc(sectorId);
                MapLocation symLoc = MapManager.applySymmetry(originalLoc, robot.confirmedSymmetry);
                int symSectorId = MapManager.getSectorIdFromLocation(symLoc);
                int symSectorLocIdx = MapManager.getSectorCellIndexFromLocation(symLoc);

                if(MapManager.sectorIsMarkedUnexplored(symSectorId)) {
                    MapManager.markSectorCheeseMine(symSectorId, symSectorLocIdx);
                    robot.cheeseMineSectors.add(symSectorId);
                    robot.totalNumUnexplored -= 1;
                }
            }
        }
    }

    public void sendReturningWithSymmetryInfo(int symmetryIdx, int minDistToKrat) throws GameActionException {
        minDistToKrat = Math.min(minDistToKrat, 60);
        // Util.addToIndicatorString("Sending MDTK: " + minDistToKrat);
        int[] messageData = {
            SqueakingComms.RETURNING_WITH_SYMMETRY_INFO_MESSAGE_TYPE,
            symmetryIdx,
            minDistToKrat
        };
        int[] messageBitCounts = {SqueakingComms.MESSAGE_TYPE_NUM_BITS, 2, SqueakingComms.RETURNING_WITH_INFO_CLOSEST_DIST_TO_KRAT_NUM_BITS};
        int message = constructMessage(messageData, messageBitCounts);
        // Util.addToIndicatorString("Squeaking sym TNB: " + symmetryIdx + ", " + minDistToKrat);
        squeakEncoded(message);
    }


    public void sendReturningWithCheeseMineInfo(int newCheeseMineSector, int newCheeseMineLocIdx, int minDistToKrat) throws GameActionException {
        minDistToKrat = Math.min(minDistToKrat, 60);
        // Util.addToIndicatorString("Sending MDTK: " + minDistToKrat);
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
        // Util.addToIndicatorString("Squeaking sec TNB: " + newCheeseMineSector + ", " + newCheeseMineLocIdx + ", " + minDistToKrat);
        squeakEncoded(message);
    }

    // Message type, horizontal symmetry, vertical symmetry, rotational symmetry (4 bits)
    public void sendAssignmentRequest() throws GameActionException {
        int[] messageData = {
            ASSIGNMENT_REQUEST_MESSAGE_TYPE
        };
        int[] messageBitCounts = {MESSAGE_TYPE_NUM_BITS};
        int message = constructMessage(messageData, messageBitCounts);
        // Util.addToIndicatorString("Squeaking assignment request: " + message);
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
        System.out.println("Sending assignment response: " + assignmentType + ", " + sectorId + " to robot " + robotId);
        // Util.addToIndicatorString("Squeaking assignment response: " + message);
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

    // Squeak mine status when depositing
    public void sendMineStatus(int sectorId, int roundMined, boolean safe, boolean buildable) throws GameActionException {
        int safeBit = safe ? 1 : 0;
        int buildableBit = buildable ? 1 : 0;
        int[] messageData = {
            MINE_STATUS_MESSAGE_TYPE,
            sectorId,
            roundMined,
            safeBit,
            buildableBit
        };
        int[] messageBitCounts = {
            MESSAGE_TYPE_NUM_BITS,
            SECTOR_ID_NUM_BITS,
            ROUND_NUM_NUM_BITS,
            1,
            1,
        };

        int message = constructMessage(messageData, messageBitCounts);
        squeakEncoded(message);
    }

    public int[] processCheeseMineStatus(int message) {
        int sectorId = extractMessage(message, MESSAGE_TYPE_NUM_BITS, SECTOR_ID_NUM_BITS);
        int roundMined = extractMessage(message, MESSAGE_TYPE_NUM_BITS + SECTOR_ID_NUM_BITS, ROUND_NUM_NUM_BITS);
        int safeBit = extractMessage(message, MESSAGE_TYPE_NUM_BITS + SECTOR_ID_NUM_BITS + ROUND_NUM_NUM_BITS, 1);
        int buildableBit = extractMessage(message, MESSAGE_TYPE_NUM_BITS + SECTOR_ID_NUM_BITS + ROUND_NUM_NUM_BITS + 1, 1);
        boolean safe = safeBit == 1;
        boolean buildable = buildableBit == 1;

        return new int[] {sectorId, roundMined, safe ? 1 : 0, buildable ? 1 : 0};
    }


    public boolean squeakEncoded(int message) {
        rc.squeak(message);
        robot.squeakedThisTurn = true;
        return true;
    }
}
