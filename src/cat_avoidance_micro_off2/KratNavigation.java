package cat_avoidance_micro_off2;

import battlecode.common.*;

public class KratNavigation {
    final RobotController rc;
    final Krat krat;
    final KratBugnavSolo bugnav;
    final Direction[] defaultDisallowed = new Direction[0];

    public KratNavigation(RobotController rc, Krat krat) {
        this.rc = rc;
        this.krat = krat;
        this.bugnav = new KratBugnavSolo(krat);
    }

    public void resetBugNav() { bugnav.resetPathfinding(); }

    public void goTo(MapLocation target) throws GameActionException {
        goTo(target, defaultDisallowed);
    }

    /**
     * Movement-only navigation. Kings do not turn.
     * We may move after digging if cooldowns allow, so loop while movement cooldown changes.
     */
    public void goTo(MapLocation target, Direction[] disallowedDirections) throws GameActionException {
        int prevMoveCd = -1;
        int prevActionCd = -1;

        while (rc.getMovementCooldownTurns() != prevMoveCd ||
               rc.getActionCooldownTurns() != prevActionCd) {
            prevMoveCd = rc.getMovementCooldownTurns();
            prevActionCd = rc.getActionCooldownTurns();

            bugnav.goTo(target, disallowedDirections);

            // If nothing is ready, stop.
            if (!rc.isMovementReady() && !rc.isActionReady()) break;
        }
    }
}
