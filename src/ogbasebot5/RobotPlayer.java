package ogbasebot5;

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
        int spawnedRound = rc.getRoundNum();

        Robot robot = switch (rc.getType()) {
            case BABY_RAT -> new Brat(rc);
            case RAT_KING -> new Krat(rc);
            default -> new Brat(rc);
        };

        while (true) {
            int currentTurn = rc.getRoundNum();

            try {
                robot.run();
                if (rc.getRoundNum() != currentTurn && rc.getRoundNum() > spawnedRound + 1) {
                    System.out.println("BYTECODE EXCEEDED");
//                    rc.resign();
                }

                // End early for debugging.
//                if (currentTurn > 30) {
//                    System.out.println("Resigning early for debugging!");
//                    rc.resign();
//                }
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                Clock.yield();
            }
        }
    }
}