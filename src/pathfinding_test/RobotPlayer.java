package pathfinding_test;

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
        Robot robot = new Robot(rc);
        int spawnRound = rc.getRoundNum();

        while (true) {
            int currentTurn = rc.getRoundNum();
            if (currentTurn > 100) {
                rc.resign();
            }

            try {
                robot.run();
                if (rc.getRoundNum() != currentTurn) {
                    System.out.println("BYTECODE EXCEEDED!!");
                    rc.resign();
                }

                // End early for debugging.
            } catch (Exception e) {
                e.printStackTrace();
                System.out.println("Exception in robot code: " + e.getMessage());
            } finally {
                Clock.yield();
            }
        }
    }
}