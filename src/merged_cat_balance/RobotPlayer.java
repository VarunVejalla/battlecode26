package merged_cat_balance;

import battlecode.common.Clock;
import battlecode.common.RobotController;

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

        int spawnRound = rc.getRoundNum();

        while (true) {
            int currentTurn = rc.getRoundNum();
            // if (currentTurn > 100) {
            //     // rc.resign();
            // }

            try {
                robot.run();
                // if (rc.getRoundNum() != currentTurn && currentTurn != spawnRound) {
                if (rc.getRoundNum() != currentTurn && currentTurn - spawnRound > 10) {
                    // System.out.println("BYTECODE EXCEEDED");
                    // // Util.logError("BYTECODE EXCEEDED!!");
        //             if(rc.getID() == 13460) {
        //     // rc.resign();
        // }
                    //// rc.resign();
                }

                // End early for debugging.
            //    if (currentTurn > 20) {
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