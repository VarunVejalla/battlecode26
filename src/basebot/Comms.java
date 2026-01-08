package basebot;

import battlecode.common.*;

public class Comms {

    /* COMMS Constants */
    static final int SQUEAK_MESSAGE_TYPE_NUM_BYTES = 1;
    static final int SQUEAK_SYMMETRY_MESSAGE_TYPE = 0;

    static final int SQUEAK_SYMMETRY_MESSAGE = 0;


    static RobotController rc;
    static Robot robot;

    public Comms(RobotController rc, Robot robot) {
        this.rc = rc;
        this.robot = robot;
    }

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



}
