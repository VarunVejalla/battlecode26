package combo3_defense_king_rat_cheesemine;

import battlecode.common.*;

public class SqueakingComms {

    /* SQUEAKING CONSTANTS */
    static final int MESSAGE_TYPE_NUM_BITS = 1;
    static final int SYMMETRY_MESSAGE_TYPE = 0;
    static final int SECTOR_EXPLORATION_MESSAGE_TYPE = 1;
    static int SQUEAK_CODE;

    // Sector exploration constants
    static final int SECTOR_ID_NUM_BITS = 9; // up to 512 sectors
    static final int SECTOR_STATUS_NUM_BITS = 1;
    static final int SECTOR_EXPLORED = 0;
    static final int SECTOR_CHEESE_MINE = 1;
    static final int NUM_SECTOR_INFOS_PER_MESSAGE = 2;
    static final int EMPTY_SECTOR_ID = (1 << SECTOR_ID_NUM_BITS) - 1; // all bits 1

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

    // TODO: Perform squeak checksum validation here.
    public void processSqueak(int message) {
        if(!verifyMessage(message)) {
            return;
        }
        message = removeSqueakCode(message);
        Util.addToIndicatorString("Processing squeak " + message);
        if(extractMessage(message, 0, MESSAGE_TYPE_NUM_BITS) == SYMMETRY_MESSAGE_TYPE) {
            processSymmetryInfo(message);
        } else if(extractMessage(message, 0, MESSAGE_TYPE_NUM_BITS) == SECTOR_EXPLORATION_MESSAGE_TYPE) {
            processExplorationInfo(message);
        }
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

    // Message type, sector id, sector status, sector id, sector status, sector id, sector status (31 bits)
    public void sendSectorExplorationInfo(int newSectorInfoIdx1, int newSectorInfoIdx2) throws GameActionException {
        int[] messageData = {
            SECTOR_EXPLORATION_MESSAGE_TYPE,
            newSectorInfoIdx1 != -1 ? newSectorInfoIdx1 : EMPTY_SECTOR_ID,
            Util.sectorIsMarkedCheeseMine(newSectorInfoIdx1) ? SECTOR_CHEESE_MINE : SECTOR_EXPLORED,            
            newSectorInfoIdx2 != -1 ? newSectorInfoIdx2 : EMPTY_SECTOR_ID,
            Util.sectorIsMarkedCheeseMine(newSectorInfoIdx2) ? SECTOR_CHEESE_MINE : SECTOR_EXPLORED,
        };
        int[] messageBitCounts = {MESSAGE_TYPE_NUM_BITS,
                                  SECTOR_ID_NUM_BITS, SECTOR_STATUS_NUM_BITS,
                                  SECTOR_ID_NUM_BITS, SECTOR_STATUS_NUM_BITS,
                                  SECTOR_ID_NUM_BITS, SECTOR_STATUS_NUM_BITS};
        int message = constructMessage(messageData, messageBitCounts);
        Util.addToIndicatorString("Squeaking sector info: " + message);
        squeakEncoded(message);
    }

    public void processExplorationInfo(int message) {
        for(int i = 0; i < 3; i++) {
            int startbit = MESSAGE_TYPE_NUM_BITS + i * (SECTOR_ID_NUM_BITS + SECTOR_STATUS_NUM_BITS);
            if(extractMessage(message, startbit, SECTOR_ID_NUM_BITS) != EMPTY_SECTOR_ID) {
                int sectorId = extractMessage(message, startbit, SECTOR_ID_NUM_BITS);
                int sectorStatusBit = extractMessage(message, startbit + SECTOR_ID_NUM_BITS, SECTOR_STATUS_NUM_BITS);
                if(sectorStatusBit == SECTOR_EXPLORED) {
                    Util.markSectorExplored(sectorId);
                } else if(sectorStatusBit == SECTOR_CHEESE_MINE) {
                    Util.markSectorCheeseMine(sectorId);
                    try {
                        robot.onCheeseMineSectorDiscovered(sectorId);
                    } catch (Exception ignored) {}
                }
            }
        }
    }

    public boolean squeakEncoded(int message) {
        if (message < (1 << (32-Constants.CODE_BITS))) {
            message = shiftMessage(message, Constants.CODE_BITS);
            message |= SQUEAK_CODE;
            Util.addToIndicatorString("Squeaking encoded message: " + message);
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

    
}
