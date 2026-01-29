package cat_avoidance_micro_off2;
import battlecode.common.*;

public class TrapMicro {
    private final Brat brat;
    private final RobotController rc;
    private final CombatController combat;

    // --- moved fields from CombatController ---
    final MapLocation[] recentTrapLocs = new MapLocation[Constants.COMBAT_TRAP_MEMORY];
    final int[] recentTrapRounds = new int[Constants.COMBAT_TRAP_MEMORY];
    int recentTrapIdx = 0;

    final MapLocation[] scannedRatTraps = new MapLocation[23];
    int numScannedRatTraps = 0;

    public TrapMicro(Brat brat, CombatController combat) {
        this.brat = brat;
        this.rc = brat.rc;
        this.combat = combat;
    }

    // called from Brat.updateLocalMap() once per turn
    public void beginTrapScan() { numScannedRatTraps = 0; }
    public void noteScannedRatTrap(MapLocation loc) { scannedRatTraps[numScannedRatTraps++] = loc; }
    public void endTrapScan() { if (numScannedRatTraps < scannedRatTraps.length) scannedRatTraps[numScannedRatTraps] = null; }

    private double evaluateTrapNetValue(MapLocation trapLoc) {
        final int trapCost = Constants.RAT_TRAP_COST;
        final double ratCost = rc.getCurrentRatCost(); // treat as cheese-equivalent value
        final int myHp = rc.getHealth();
        final int myRaw = rc.getRawCheese();

        // Estimate probability we die soon (used for cheese denial value).
        boolean likelyDieSoon = (myHp <= Constants.TRAP_DENY_HP)
                && (BratVisionManager.enemies >= Constants.TRAP_DENY_MIN_ENEMIES)
                && (BratVisionManager.friendlies == 0);

        double enemyDamageValue = 0.0;
        double enemyCheeseSwing = 0.0;

        // Expected value from damaging enemies.
        for (RobotInfo e: BratVisionManager.nearbyEnemies) {
            if(e == null) break;
            int mv = Util.minMovesToReach(e.getLocation(), trapLoc);
            if (mv > Constants.TRAP_EXPECT_MAX_MOVES) continue;

            double p = (mv <= 1) ? 1.0 : (mv == 2 ? 0.55 : 0.25);
            int dmg = Math.min(50, e.getHealth());
            enemyDamageValue += p * (ratCost * (dmg / 100.0));

            // If the trap could kill, treat some fraction of enemy carried cheese as swing value.
            if (e.getHealth() <= 50) {
                double pkill = p * Constants.TRAP_KILL_PROB_FACTOR;
                if (pkill > 1.0) pkill = 1.0;
                enemyCheeseSwing += pkill * e.cheeseAmount * Constants.TRAP_ENEMY_CHEESE_SWING_FACTOR;
            }
        }

        // Bonus for multi-enemy trigger potential.
        int near = 0;
        for (RobotInfo e: BratVisionManager.nearbyEnemies) {
            if(e == null) break;
            int mv = Util.minMovesToReach(e.getLocation(), trapLoc);
            if (mv <= 2) near++;
        }
        double multiBonus = (near >= 2) ? Constants.TRAP_MULTI_ENEMY_BONUS : 0.0;

        // Deny cheese value when likely dying: spending cheese reduces what the enemy can capture.
        double deny = likelyDieSoon ? (myRaw * Constants.TRAP_CHEESE_DENY_FACTOR) : 0.0;

        // Prefer trapping near mines (defensive / objective fights), but do not override massive disadvantages.
        double mineBonus = isNearRelevantCheeseMine() ? Constants.TRAP_NEAR_MINE_BONUS : 0.0;

        // Direct cost of the trap.
        double cost = trapCost * Constants.TRAP_COST_WEIGHT;

        return enemyDamageValue + enemyCheeseSwing + multiBonus + deny + mineBonus - cost;
    }

    private boolean shouldRetreatAfterTrap() {
        int hp = rc.getHealth();
        if (hp <= Constants.TRAP_RETREAT_HP) return true;
        // If we're outnumbered adjacent-ish, prefer disengaging after spending cheese.
        int nearEnemy = 0;
        for (int i = 0; i < BratVisionManager.nearbyEnemies.length; i++) {
            RobotInfo ri = BratVisionManager.nearbyEnemies[i];
            if (ri == null) break;
            if (Util.minMovesToReach(brat.myLoc, ri.getLocation()) <= 2) nearEnemy++;
        }
        return nearEnemy >= 2 && BratVisionManager.friendlies == 0;
    }

    private Direction retreatDirFromEnemies() {
        // Move away from the centroid of nearby enemies, but keep it simple.
        int ex = 0, ey = 0, cnt = 0;
        for (RobotInfo ri: BratVisionManager.nearbyEnemies) {
            if(ri == null) break;
            MapLocation l = ri.getLocation();
            ex += l.x; ey += l.y; cnt++;
        }
        if (cnt == 0) return null;
        MapLocation cen = new MapLocation(ex / cnt, ey / cnt);
        Direction away = cen.directionTo(brat.myLoc);
        Direction[] dirs = Util.closeDirections(away);
        for (Direction d : dirs) {
            if (rc.canMove(d)) return d;
        }
        return null;
    }

    // called by CombatController when it wants trap micro this turn
    public boolean tryValueTrapAndMaybeRetreat() throws GameActionException {
        if (!rc.isActionReady()) return false;
        if (BratVisionManager.enemies <= 0) return false;

        final int trapCost = Constants.RAT_TRAP_COST;
        if (rc.getAllCheese() < trapCost) return false;
        if (rc.getActionCooldownTurns() >= 10) return false;

        // Candidate tiles: adjacent (including diagonals) that are legal trap placements.
        MapLocation bestLoc = null;
        double bestScore = Constants.TRAP_VALUE_MIN_SCORE - 1.0;

        for (Direction d : Constants.directions) {
            if (d == Direction.CENTER) continue;
            MapLocation loc = brat.myLoc.add(d);
            if (!rc.canPlaceRatTrap(loc)) continue;
            if (isTrapClustered(loc)) continue;

            double score = evaluateTrapNetValue(loc);
            if (score > bestScore) {
                bestScore = score;
                bestLoc = loc;
            }
        }

        if (bestLoc == null) return false;
        if (bestScore < Constants.TRAP_VALUE_MIN_SCORE) return false;

        // Prefer picking up adjacent cheese before spending global/held cheese.
        brat.tryPickupAdjacentCheese();

        if (!rc.canPlaceRatTrap(bestLoc)) return false;
        rc.placeRatTrap(bestLoc);
        noteTrapPlaced(bestLoc);

        // Optional micro: if we are very low HP or outnumbered, step away after trapping.
        if (rc.isMovementReady()) {
            if (shouldRetreatAfterTrap()){
                Direction away = retreatDirFromEnemies();
                if (away != null && away != Direction.CENTER) {
                    Util.tryMove(away);
                }
            }
        }

        return true;

    }

    private int getClosestEnemyMoves() {
        int best = Constants.INF;
        for (RobotInfo ri: BratVisionManager.nearbyEnemies) {
            if (ri == null) break;
            if (ri.getType() != UnitType.BABY_RAT && ri.getType() != UnitType.RAT_KING) continue;
            int mv = Util.minMovesToReach(brat.myLoc, ri.getLocation());
            if (mv < best) best = mv;
        }
        return best == Constants.INF ? 99 : best;
    }

    private boolean isNearRelevantCheeseMine() {
        return brat.targetCheeseMine != null && Util.minMovesToReach(brat.myLoc, brat.targetCheeseMine) <= 3;
    }

    private Direction pickAdvanceStepForTrap() {
        // Heuristic: advance toward the closest enemy, but if adjacent cheese exists in a forward-ish direction, bias that.
        RobotInfo closest = null;
        int best = Constants.INF;
        for (RobotInfo ri: BratVisionManager.nearbyEnemies) {
            if (ri == null) break;
            int mv = Util.minMovesToReach(brat.myLoc, ri.getLocation());
            if (mv < best) { best = mv; closest = ri; }
        }
        if (closest == null) return null;

        Direction toward = brat.myLoc.directionTo(closest.getLocation());
        Direction[] dirs = Util.closeDirections(toward);

        // If we can pick up cheese with a step and it doesn't move away from the enemy, do it.
        MapLocation bestCheeseStep = null;
        Direction bestCheeseDir = null;
        int bestCheeseMv = Constants.INF;

        if (brat.bestCheese != null) {
            for (Direction d : dirs) {
                if (!rc.canMove(d)) continue;
                MapLocation nl = brat.myLoc.add(d);
                if (nl.distanceSquaredTo(brat.bestCheese) <= 2) {
                    int mv = Util.minMovesToReach(nl, closest.getLocation());
                    if (mv < bestCheeseMv) {
                        bestCheeseMv = mv;
                        bestCheeseStep = nl;
                        bestCheeseDir = d;
                    }
                }
            }
        }
        if (bestCheeseDir != null && bestCheeseMv <= best) return bestCheeseDir;

        // Otherwise just take the first feasible close-direction step toward the enemy.
        for (Direction d : dirs) {
            if (rc.canMove(d)) return d;
        }
        return null;
    }

    public boolean tryMoveThenValueTrap() throws GameActionException {
        if (!rc.isActionReady() || !rc.isMovementReady()) return false;
        if (BratVisionManager.enemies <= 0) return false;

        int closestMoves = getClosestEnemyMoves();
        if (closestMoves <= 2) return false; // we already have direct micro / trap options
        if (closestMoves > Constants.TRAP_MOVE_THEN_TRAP_MAX_ENEMY_MOVES) return false;

        // Do not over-spend when we are carrying lots of cheese; prefer surviving + depositing.
        if (rc.getRawCheese() >= Constants.TRAP_CHEESE_RESTICENCE_RAW && !isNearRelevantCheeseMine()) {
            return false;
        }

        Direction step = pickAdvanceStepForTrap();
        if (step == null || step == Direction.CENTER) return false;

        // Move first
        if (rc.canMove(step)) {
            rc.move(step);
            brat.myLoc = rc.getLocation(); // keep local cached location consistent
            // After moving, pick up adjacent cheese if any.
            brat.tryPickupAdjacentCheese();
            // Re-evaluate trap placement.
            return tryValueTrapAndMaybeRetreat();
        }
        return false;
    }

    // The "crowded" check should also move here

    
    public boolean isTrapClustered(MapLocation loc) throws GameActionException {
        int now = rc.getRoundNum();
        for (int i = 0; i < recentTrapLocs.length; i++) {
            MapLocation t = recentTrapLocs[i];
            if (t != null && now - recentTrapRounds[i] <= Constants.COMBAT_TRAP_MEMORY_TTL && t.distanceSquaredTo(loc) <= Constants.COMBAT_TRAP_MIN_CLUSTER_DIST_SQ) return true;
        }
        for(MapLocation trapLoc : scannedRatTraps) {
            if(trapLoc == null) {
                break;
            }
            if(trapLoc.distanceSquaredTo(loc) <= Constants.COMBAT_TRAP_MIN_CLUSTER_DIST_SQ) {
                return true;
            }
        }
        return false;
    }

    public void noteTrapPlaced(MapLocation loc) {
        if (loc == null) return;
        recentTrapLocs[recentTrapIdx] = loc;
        recentTrapRounds[recentTrapIdx] = rc.getRoundNum();
        recentTrapIdx++;
        if (recentTrapIdx >= recentTrapLocs.length) recentTrapIdx = 0;
    }

}

