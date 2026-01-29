package cat_avoidance_micro_off2;

import battlecode.common.*;

public class RobotPlayer {
    /**
     * run() is the method that is called when a robot is instantiated in the
     * Battlecode world.
     * It is like the main function for your robot. If this method returns, the
     * robot dies!
     *
     * @param rc The RobotController object. You use it to perform actions from this
     *           robot, and to get
     *           information on its current status. Essentially your portal to
     *           interacting with the world.
     **/
    @SuppressWarnings("unused")
    public static void run(RobotController rc) throws Exception {
        Robot robot = switch (rc.getType()) {
            case BABY_RAT -> new Brat(rc);
            case RAT_KING -> new Krat(rc);
            default -> new Brat(rc);
        };

        UnitType prevType = rc.getType();

        int spawnRound = rc.getRoundNum();

        while (true) {
            int currentTurn = rc.getRoundNum();
            if (currentTurn > 150) {
                // rc.resign();
            }

            try {
                robot.run();
                if (rc.getRoundNum() != currentTurn) {
                // if (rc.getRoundNum() != currentTurn && currentTurn != spawnRound) {
                    // // System.out.println("BYTECODE EXCEEDED");
                    // Util.logError("BYTECODE EXCEEDED!!");
                    // rc.resign();
                }

                if(prevType == UnitType.BABY_RAT && rc.getType() == UnitType.RAT_KING) {
                    prevType = UnitType.RAT_KING;
                    robot = new Krat(rc);
                }

            // End early for debugging.
            //    if (currentTurn > 5) {
            //        // Util.logError("Resigning early for debugging!");
            //    }
            } catch (Exception e) {
                e.printStackTrace();
                // Util.logError("Exception in robot code: " + e.getMessage());
            } finally {
                Clock.yield();
            }

            robot.indicatorString = "";
        }
    }
}