package cat_avoidance_micro_off2;

import battlecode.common.*;

public class HealthController {
    private final Brat brat;
    private final RobotController rc;

    public HealthController(Brat brat) {
        this.brat = brat;
        this.rc = brat.rc;
    }

    /**
     * Conservative "last stand":
     * - Only triggers if incoming base damage from enemies that are (adjacent AND facing us within their cone)
     *   is enough to kill us.
     * - Attacks a RAT_KING if adjacent; otherwise best adjacent BABY_RAT.
     * - Spends RAW cheese only.
     */

    private boolean alliesLikelyToRecoverCheeseSoon() throws GameActionException {
        // Very conservative: if ANY friendly BABY_RAT can reach our tile in <= 2 moves, assume recovery is possible.
        // (You can tighten/loosen the <=2 threshold later.)
        for (RobotInfo f : BratVisionManager.nearbyFriendlies) {
            if (f == null) break;
            if (f.getType() != UnitType.BABY_RAT) continue;

            int mv = Util.minMovesToReach(f.getLocation(), brat.myLoc);
            if (mv <= 2) return true;
        }
        return false;
    }

    public boolean tryLastStandBite() throws GameActionException {
        if (!rc.isActionReady()) return false;

        RobotInfo target = pickAdjacentTargetPreferKing();
        if (target == null) return false;

        // If allies can likely recover our cheese after we die, don't dump raw cheese on last-stand.
        if (alliesLikelyToRecoverCheeseSoon()) return false;


        if (!veryLikelyToDieNext()) return false;

        int raw = rc.getRawCheese(); // RAW only
        if (!rc.canAttack(target.getLocation())) return false;

        if (raw > 0) {
            // assumes your API supports spending cheese on attack directly
            // Util.log("attacking with all cheese");
            rc.attack(target.getLocation(), raw);
        } else {
            rc.attack(target.getLocation());
        }
        return true;
    }

    /** Prefer biting adjacent enemy RAT_KING; else lowest-hp adjacent BABY_RAT. */
    private RobotInfo pickAdjacentTargetPreferKing() throws GameActionException {
        RobotInfo bestKing = null;
        int bestKingHp = Integer.MAX_VALUE;

        RobotInfo bestBaby = null;
        int bestBabyHp = Integer.MAX_VALUE;

        for (RobotInfo e : BratVisionManager.nearbyEnemies) {
            if (e == null) break;
            UnitType t = e.getType();
            if (t != UnitType.BABY_RAT && t != UnitType.RAT_KING) continue;

            if (brat.myLoc.distanceSquaredTo(e.getLocation()) > 2) continue;
            if (!rc.canAttack(e.getLocation())) continue;

            int hp = e.getHealth();
            if (t == UnitType.RAT_KING) {
                if (hp < bestKingHp) { bestKingHp = hp; bestKing = e; }
            } else {
                if (hp < bestBabyHp) { bestBabyHp = hp; bestBaby = e; }
            }
        }

        return (bestKing != null) ? bestKing : bestBaby;
    }

    private boolean veryLikelyToDieNext() throws GameActionException {
        int hp = rc.getHealth();
        int incoming = 0;

        // We will only count enemies who (a) can bite us, and (b) have no better/other adjacent targets.
        for (RobotInfo e : BratVisionManager.nearbyEnemies) {
            if (e == null) break;
            UnitType t = e.getType();
            if (t != UnitType.BABY_RAT && t != UnitType.RAT_KING) continue;

            MapLocation el = e.getLocation();
            if (brat.myLoc.distanceSquaredTo(el) > 2) continue;

            Direction ed = e.getDirection();
            if (ed == null || ed == Direction.CENTER) continue;

            // must be able to "see/bite" us in its cone
            if (!el.isWithinDistanceSquared(brat.myLoc, 2, ed, t.visionConeAngle)) continue;

            // EXTRA conservative: only count if we are their UNIQUE adjacent bite target.
            // (i.e., there is no other friendly of ours adjacent to them that they could bite instead)
            if (!weAreUniqueAdjacentTargetForEnemy(e)) continue;

            incoming += 10;
            if (incoming >= hp) return true;
        }

        return incoming >= hp;
    }

    private boolean weAreUniqueAdjacentTargetForEnemy(RobotInfo enemy) throws GameActionException {
        MapLocation el = enemy.getLocation();

        // Sense robots around the enemy (small radius). If you can’t sense, be conservative (return false).
        // Radius 2 is enough to cover adjacency.
        RobotInfo[] around = rc.senseNearbyRobots(el, 2, brat.myTeam);
        int adjacentFriends = 0;

        for (RobotInfo f : around) {
            if (f == null) break;

            // Is this friendly adjacent to enemy and bite-eligible from enemy's facing?
            MapLocation fl = f.getLocation();
            if (el.distanceSquaredTo(fl) > 2) continue;

            Direction ed = enemy.getDirection();
            UnitType t = enemy.getType();

            if (ed == null || ed == Direction.CENTER) continue;
            if (!el.isWithinDistanceSquared(fl, 2, ed, t.visionConeAngle)) continue;

            adjacentFriends++;

            // If there exists any other adjacent friendly besides us, not unique.
            if (!fl.equals(brat.myLoc)) return false;
        }

        // Unique means: the only bite-eligible adjacent friendly is us (count==1 and it's us)
        return adjacentFriends == 1;
    }

}
