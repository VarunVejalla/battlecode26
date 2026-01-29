package cat_avoidance_micro_off2;

import battlecode.common.*;

/**
 * Lightweight navigation for Rat Kings (3x3 footprint).
 * Goals:
 *  - Use rc.canMove(dir) as the authoritative "hard passable" check for 3x3.
 *  - If blocked ONLY by friendlies, prefer waiting (do not detour into danger).
 *  - If blocked by dirt, be willing to remove dirt on the 5x5 ring in that direction.
 *  - No turning logic (kings have 360 vision and do not turn).
 */
public class KratBugnavSolo {
    final Robot robot;
    final RobotController rc;

    // Valid ring offsets (Chebyshev distance 2). Keep aligned with Krat's ring logic.
    static final int[] RING_DX = {-2,-1, 0, 1, 2, -2,-1, 0, 1, 2, -2,-2,-2, 2, 2, 2};
    static final int[] RING_DY = { 2, 2, 2, 2, 2, -2,-2,-2,-2,-2, -1, 0, 1,-1, 0, 1};

    public KratBugnavSolo(Robot robot) {
        this.robot = robot;
        this.rc = robot.rc;
    }

    public void resetPathfinding() {}

    /** Attempt to step toward target. May dig one dirt tile if it unlocks the desired step. */
    public void goTo(MapLocation target, Direction[] disallowed) throws GameActionException {
        if (target == null) return;
        if (!rc.isMovementReady() && !rc.isActionReady()) return;

        MapLocation myLoc = rc.getLocation();
        if (myLoc.equals(target)) return;

        Direction greedy = myLoc.directionTo(target);
        if (greedy == Direction.CENTER) return;

        // First try greedy
        if (tryStepOrDig(greedy, target, disallowed)) return;

        // If greedy is friendly-blocked only, wait (do not detour)
        if (isFriendlyBlockedOnly(greedy)) return;

        // Otherwise try nearby directions, but do NOT increase distance much.
        int currD2 = myLoc.distanceSquaredTo(target);
        Direction best = null;
        int bestD2 = Integer.MAX_VALUE;

        Direction left = greedy;
        Direction right = greedy;
        for (int k = 0; k < 3; k++) { // check up to 6 alternates
            left = left.rotateLeft();
            right = right.rotateRight();

            if (candidateOk(left, disallowed)) {
                int nd2 = myLoc.add(left).distanceSquaredTo(target);
                if (nd2 <= currD2 + 2 && nd2 < bestD2 && rc.canMove(left)) { bestD2 = nd2; best = left; }
            }
            if (candidateOk(right, disallowed)) {
                int nd2 = myLoc.add(right).distanceSquaredTo(target);
                if (nd2 <= currD2 + 2 && nd2 < bestD2 && rc.canMove(right)) { bestD2 = nd2; best = right; }
            }
        }

        if (best != null) {
            rc.move(best);
            return;
        }

        // Last resort: if we're action-ready and the greedy ring tile is dirt, dig it anyway.
        if (rc.isActionReady()) {
            tryDigRing(greedy);
        }
    }

    private boolean candidateOk(Direction d, Direction[] disallowed) {
        if (d == Direction.CENTER) return false;
        if (disallowed != null) {
            for (int i = 0; i < disallowed.length; i++) if (disallowed[i] == d) return false;
        }
        return true;
    }

    private boolean tryStepOrDig(Direction dir, MapLocation target, Direction[] disallowed) throws GameActionException {
        if (!candidateOk(dir, disallowed)) return false;

        if (rc.isMovementReady() && rc.canMove(dir)) {
            rc.move(dir);
            return true;
        }

        // If blocked, consider digging.
        if (rc.isActionReady()) {
            // If the only blocker is friendlies, don't dig.
            if (isFriendlyBlockedOnly(dir)) return false;
            if (tryDigRing(dir)) return true;
        }
        return false;
    }

    /** Heuristic: determine whether attempting to move dir is blocked only by friendly units. */
    private boolean isFriendlyBlockedOnly(Direction dir) throws GameActionException {
        if (dir == Direction.CENTER) return false;
        MapLocation myLoc = rc.getLocation();
        MapLocation destCenter = myLoc.add(dir);

        // If we can't sense destination footprint, be conservative (treat as not-friendly-only).
        // Check 3x3 footprint centered at destCenter.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                MapLocation t = new MapLocation(destCenter.x + dx, destCenter.y + dy);
                if (!rc.onTheMap(t)) return false;
                if (!rc.canSenseLocation(t)) return false;

                // Dirt blocks.
                MapInfo mi = rc.senseMapInfo(t);
                if (mi != null && mi.isDirt()) return false;

                RobotInfo ri = rc.senseRobotAtLocation(t);
                if (ri == null) continue;
                if (ri.team != robot.myTeam) return false; // enemy/cat blocks
                // friendly is ok
            }
        }
        // If rc.canMove is false but all blockers are friendlies, it's friendly-only.
        return true;
    }

    /** Try to dig a dirt tile on the 5x5 ring in the given direction (nearest ring tile). */
    private boolean tryDigRing(Direction dir) throws GameActionException {
        MapLocation myLoc = rc.getLocation();
        // Prefer the ring tile that is "most in" dir.
        // Use a small constant list instead of scanning all 16 if possible.
        MapLocation best = null;
        int bestDot = -999;

        int vx = dir.dx;
        int vy = dir.dy;
        for (int i = 0; i < 16; i++) {
            MapLocation t = new MapLocation(myLoc.x + RING_DX[i], myLoc.y + RING_DY[i]);
            int dot = RING_DX[i] * vx + RING_DY[i] * vy;
            if (dot > bestDot) {
                bestDot = dot;
                best = t;
            }
        }
        if (best == null) return false;
        if (!rc.onTheMap(best) || !rc.canSenseLocation(best)) return false;
        MapInfo mi = rc.senseMapInfo(best);
        if (mi != null && mi.isDirt() && rc.canRemoveDirt(best)) {
            rc.removeDirt(best);
            return true;
        }
        return false;
    }
}
