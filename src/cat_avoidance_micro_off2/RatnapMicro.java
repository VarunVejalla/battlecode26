package cat_avoidance_micro_off2;
import battlecode.common.*;

/**
 * Ratnap (carry) micro extracted from CombatController.
 *
 * This file includes MotionPlan + getEnemyAttackPlan so you can delete those from CombatController
 * and call them through `combat.ratnap`.
 *
 * Minimal integration:
 *  - In CombatController: `public final RatnapMicro ratnap;`
 *  - In CombatController ctor: `this.ratnap = new RatnapMicro(brat, this);`
 *  - Replace `getEnemyAttackPlan(...)` calls with `ratnap.getEnemyAttackPlan(...)`
 *  - Replace ratnap block with `ratnap.tryRatnapFlow()`
 *  - When ratnap succeeds, this file sets `combat.ratnapStart` and syncs ThrowMicro.
 */
public class RatnapMicro {

    private final Brat brat;
    private final RobotController rc;
    private final CombatController combat;

    /** Kept for compatibility with old code (not required by getEnemyAttackPlan flow). */
    public static class RatnapPlan {
        final Direction moveDir;   // Direction.CENTER means “no move”
        final Direction faceDir;   // direction we must face at the end (from final pos to target)
        RatnapPlan(Direction moveDir, Direction faceDir) {
            this.moveDir = moveDir;
            this.faceDir = faceDir;
        }
    }

    /** Copied from CombatController; used by getEnemyAttackPlan. */
    public static class MotionPlan {
        final Direction initialTurnDir; // Direction we must face before the turn.
        final Direction moveDir;        // Null means no move.
        final Direction finalFaceDir;   // Direction we must face at the end (from final pos to target)

        MotionPlan(Direction initialTurnDir, Direction moveDir, Direction faceDir) {
            this.initialTurnDir = initialTurnDir;
            this.moveDir = moveDir;
            this.finalFaceDir = faceDir;
        }

        boolean requiresMovementCooldown() {
            return moveDir != null;
        }

        boolean requiresTurningCooldown(Direction currDir) {
            return (currDir != initialTurnDir) || (finalFaceDir != initialTurnDir);
        }

        void executePlan(RobotController rc) throws GameActionException {
            if (rc.getDirection() != initialTurnDir) {
                if (rc.canTurn(initialTurnDir)) {
                    rc.turn(initialTurnDir);
                }
            }

            if (this.moveDir != null) {
                if (rc.getDirection() == moveDir) {
                    if (rc.canMoveForward()) {
                        rc.moveForward();
                    }
                } else {
                    if (rc.canMove(moveDir)) {
                        rc.move(moveDir);
                    }
                }
            }

            if (rc.getDirection() != finalFaceDir) {
                if (rc.canTurn(finalFaceDir)) {
                    rc.turn(finalFaceDir);
                }
            }
        }

        @Override
        public String toString() {
            return "MotionPlan[turn to " + initialTurnDir + ", move " + moveDir + ", face " + finalFaceDir + "]";
        }
    }

    public RatnapMicro(Brat brat, CombatController combat) {
        this.brat = brat;
        this.rc = brat.rc;
        this.combat = combat;
    }

    /**
     * Copied from CombatController.
     * Checks if a given enemy baby rat is ratnappable from (currLoc, facingDir).
     */

    private static int minCheeseToKill(int hp) {
        // bite damage = 10 + ceil(sqrt(X))
        int need = hp - 10;
        if (need <= 0) return 0;
        int k = need - 1;          // ceil(sqrt(X)) >= need  <=>  X >= (need-1)^2 + 1
        return k * k + 1;
    }

    private boolean canGuaranteedKillWithPlan(MotionPlan plan, RobotInfo target) throws GameActionException {
        if (plan == null) return false;

        // If plan needs movement/turn and we can’t do it, it’s not guaranteed.
        if (plan.requiresMovementCooldown() && !rc.isMovementReady()) return false;
        if (plan.requiresTurningCooldown(rc.getDirection()) && !rc.isTurningReady()) return false;
        MapLocation finalLoc = brat.myLoc;
        if (plan.moveDir != null) finalLoc = finalLoc.add(plan.moveDir);
        if (finalLoc.distanceSquaredTo(target.getLocation()) > 2) return false;

        int cost = minCheeseToKill(target.getHealth());
        // You said “minimum local cheese”: require raw cheese covers it.
        int max_global_cheese = Math.min(10, Math.min((int) (Constants.MAX_CHEESE_FOR_ATTACK_MULTIPLIER * rc.getGlobalCheese()), rc.getCurrentRatCost()));
        if(rc.getRawCheese() + max_global_cheese >= cost){
            // Util.log("cost: " + cost);
            // Util.log("max_global_cheese" + max_global_cheese);
        }
        return rc.getRawCheese() + max_global_cheese >= cost;
    }

    public boolean isRatnappable(MapLocation currLoc, Direction facingDir, RobotInfo enemy) {
        // If you can't act, you can't ratnap.
        if (!rc.isActionReady()) {
            return false;
        }

        // If you aren't close enough (in our vision cone constraints).
        if (!currLoc.isWithinDistanceSquared(enemy.getLocation(), 2, facingDir, UnitType.BABY_RAT.visionConeAngle)) {
            return false;
        }

        // If enemy has lower health, you're good.
        if (enemy.getHealth() < rc.getHealth()) {
            return true;
        }

        // If enemy is facing away from you, you're good.
        if (!enemy.getLocation().isWithinDistanceSquared(currLoc, 2, enemy.getDirection(), UnitType.BABY_RAT.visionConeAngle)) {
            return true;
        }

        return false;
    }

    /**
     * Copied from CombatController.
     * 6 options: Do nothing, Move forward, move forward and then turn, turn then move forward,
     * just strafe, strafe then turn (prioritize in that order).
     *
     * NOTE: When trynaRatnap=true, this only returns plans that end in a legal ratnap geometry
     * via isRatnappable(...) and basic constraints.
     */
    public MotionPlan getEnemyAttackPlan(RobotInfo enemy, boolean trynaRatnap) throws GameActionException {
        if (!rc.isActionReady()) {
            return null;
        }

        // Can only ratnap baby rats.
        if (trynaRatnap && (enemy.getType() != UnitType.BABY_RAT || rc.getCarrying() != null)) {
            return null;
        }

        // Case 1: We can attack them by doing nothing.
        Direction forwardDir = rc.getDirection();
        if (rc.canAttack(enemy.getLocation()) &&
                (!trynaRatnap || isRatnappable(rc.getLocation(), forwardDir, enemy))) {
            return new MotionPlan(forwardDir, null, forwardDir);
        }

        if (!rc.isMovementReady()) {
            return null;
        }

        // Case 2: We can attack them by moving forward.
        MapLocation forwardLoc = rc.getLocation().add(forwardDir);
        if (rc.canMoveForward()
                && forwardLoc.isWithinDistanceSquared(enemy.getLocation(), 2, forwardDir, UnitType.BABY_RAT.visionConeAngle)
                && (!trynaRatnap || isRatnappable(forwardLoc, forwardDir, enemy))) {
            return new MotionPlan(forwardDir, forwardDir, forwardDir);
        }

        // Case 3: We can attack them by moving forward and then turning.
        if (rc.isTurningReady()
                && rc.canMoveForward()
                && forwardLoc.isWithinDistanceSquared(enemy.getLocation(), 2)
                && (!trynaRatnap || isRatnappable(forwardLoc, forwardLoc.directionTo(enemy.getLocation()), enemy))) {
            return new MotionPlan(forwardDir, forwardDir, forwardLoc.directionTo(enemy.getLocation()));
        }

        MotionPlan bestMotionPlan = null;
        MapLocation[] adjLocs = Util.getLocationsAdjacentToBoth(rc.getLocation(), enemy.getLocation());
        for (MapLocation adjLoc : adjLocs) {
            if (adjLoc == null) {
                break;
            }

            Direction adjDir = rc.getLocation().directionTo(adjLoc);
            if (!rc.canMove(adjDir)) {
                continue;
            }

            // Case 4: We can attack them by turning and then moving forward. Best of these cases so just break.
            if (rc.isTurningReady()
                    && adjLoc.isWithinDistanceSquared(enemy.getLocation(), 2, adjDir, UnitType.BABY_RAT.visionConeAngle)
                    && (!trynaRatnap || isRatnappable(adjLoc, adjDir, enemy))) {
                bestMotionPlan = new MotionPlan(adjDir, adjDir, adjDir);
                break;
            }

            // Case 5: Just strafe.
            if (adjLoc.isWithinDistanceSquared(enemy.getLocation(), 2, forwardDir, UnitType.BABY_RAT.visionConeAngle)
                    && (!trynaRatnap || isRatnappable(adjLoc, forwardDir, enemy))) {
                bestMotionPlan = new MotionPlan(forwardDir, adjDir, forwardDir);
            } else if (bestMotionPlan != null && rc.isTurningReady()
                    && (!trynaRatnap || isRatnappable(adjLoc, adjLoc.directionTo(enemy.getLocation()), enemy))) {
                // Case 6: Strafe then turn.
                bestMotionPlan = new MotionPlan(forwardDir, adjDir, adjLoc.directionTo(enemy.getLocation()));
            }
        }

        return bestMotionPlan;
    }

    /**
     * Copied from CombatController (kept for compatibility).
     * 6 options: 1) Do nothing and pick them up, 2) Move forward and pick them up,
     * 3) Move forward and turn then pick them up, 4) Turn then move forward and pick them up,
     * 5) Strafe then pick them up, 6) Strafe then turn then pick them up (prioritize in that order).
     */
    public RatnapPlan checkPossibleRatNapWithOneStepReposition(RobotInfo other) throws GameActionException {
        MapLocation tLoc = other.getLocation();
        Direction curFacing = rc.getDirection();
        if (curFacing == null || curFacing == Direction.CENTER) curFacing = Direction.NORTH;

        RatnapPlan best = null;
        int bestScore = Integer.MIN_VALUE;

        for (Direction moveDir : Direction.allDirections()) {
            boolean needsMove = false;
            if (moveDir != Direction.CENTER) {
                if (!rc.isMovementReady()) continue;
                if (!rc.canMove(moveDir)) continue;
                needsMove = true;
            }
            MapLocation newLoc = brat.myLoc.add(moveDir);

            if (newLoc.distanceSquaredTo(tLoc) > 2) continue;

            boolean higherHealth = (rc.getHealth() > other.getHealth());
            boolean blindSpot = Util.targetFacingAwayFromPos(other, newLoc);

            if (!(higherHealth || blindSpot)) continue;

            Direction neededFacing = newLoc.directionTo(tLoc);
            if (neededFacing == null || neededFacing == Direction.CENTER) continue;

            boolean needsTurn = (curFacing != neededFacing
                    && curFacing != neededFacing.rotateLeft()
                    && curFacing != neededFacing.rotateRight());

            if (needsTurn) {
                if (!rc.canTurn(neededFacing)) continue;
            }

            if (moveDir == Direction.CENTER && !rc.canCarryRat(tLoc)) continue;

            int score = 0;
            if (!needsMove) score += 10;
            if (!needsTurn) score += 1;

            if (score > bestScore) {
                bestScore = score;
                best = new RatnapPlan(moveDir, neededFacing);
            }
        }

        return best;
    }

    /**
     * Main ratnap flow extracted from CombatController.attackLogic().
     * Picks a BABY_RAT to ratnap (prioritizing health, and optionally "carrying" rats),
     * executes a MotionPlan to make carry possible, and carries.
     *
     * Returns true if we executed a plan or carried (i.e. we consumed intent for this turn).
     */
    public boolean tryRatnapFlow() throws GameActionException {
        if (!rc.isActionReady()) return false;
        if (BratVisionManager.enemies <= 0) return false;

        int worstBratHealth = 0;
        MapLocation bestBratToRatnap = null;
        boolean checkCarrying = false;
        MotionPlan bestRatnapPlan = null;

        for (RobotInfo info : BratVisionManager.nearbyEnemies) {
            if (info == null) break;
            if (info.getType() != UnitType.BABY_RAT) continue;

            MotionPlan attackPlan = getEnemyAttackPlan(info, false);
            if (canGuaranteedKillWithPlan(attackPlan, info) && BratVisionManager.enemies > 1) {
                attackPlan.executePlan(rc);
                brat.myLoc = rc.getLocation();
                int cost = minCheeseToKill(info.getHealth());
                if (rc.canAttack(info.getLocation())) {
                    rc.attack(info.getLocation(), cost);  
                    return true;
                }
            }
            if (info.getHealth() > worstBratHealth || (info.getCarryingRobot() != null && !checkCarrying)) {
                MotionPlan ratnapPlan = getEnemyAttackPlan(info, true);
                if (ratnapPlan != null) {
                    worstBratHealth = info.getHealth();
                    bestBratToRatnap = info.getLocation();
                    bestRatnapPlan = ratnapPlan;
                    if (info.getCarryingRobot() != null) checkCarrying = true;
                }
            }
        }

        if (bestBratToRatnap == null || bestRatnapPlan == null) return false;
        // Util.log("trying to ratnap" + bestRatnapPlan);
        bestRatnapPlan.executePlan(rc);
        brat.myLoc = rc.getLocation();

        if (rc.canCarryRat(bestBratToRatnap)) {
            rc.carryRat(bestBratToRatnap);

            // Keep old behavior: update CombatController ratnapStart
            combat.ratnapStart = rc.getRoundNum();

            // Keep ThrowMicro synced (prevents your earlier regression)
            if (combat.throwing != null) {
                combat.throwing.ratnapStart = combat.ratnapStart;
            }
        }

        return true;
    }
}
