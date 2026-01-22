package decision_making_squeak;

import battlecode.common.*;

public class CombatController {

    RobotController rc;
    int prevHealth = -1;

    // evasion state when hit by an unseen baby rat
    int evadeTicks = 0;
    int evadeScanStep = 0; // how many steps left in the evade routine
    boolean evadeClockwise = true; // pick a direction so we don't jitter

    // --- throwing scan state ---
    int throwScanStartRound = -1;
    int throwScanStep = 0;
    Direction plannedThrowDir = null;
    int ratnapStart = -1;

    Brat brat;

    // Degree-1 squeak coordination.
    final CombatSqueaking combatSqueaking;

    public CombatController(Brat brat) {
        this.rc = brat.rc;
        this.brat = brat;
        this.combatSqueaking = new CombatSqueaking(brat, this);
    }

    // ---------------------------------------------------------------------
    // Core micro primitives
    // ---------------------------------------------------------------------

    /**
     * Strafe away from an adjacent enemy BABY_RAT (distanceSquared <= 2).
     * Very micro-level: simply avoid adjacency damage.
     */
    private boolean strafeBackIfThreatAdjacent() throws GameActionException {
        if (!rc.isMovementReady()) return false;

        RobotInfo closest = null;
        int bestD = Integer.MAX_VALUE;

        for (RobotInfo e : rc.senseNearbyRobots()) {
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;
            if (e.getTeam() != brat.oppTeam) continue;
            int d = brat.myLoc.distanceSquaredTo(e.getLocation());
            if (d <= 2 && d < bestD) {
                bestD = d;
                closest = e;
            }
        }

        if (closest == null) return false;

        Direction away = brat.myLoc.directionTo(closest.getLocation()).opposite();
        Direction[] opts = Util.closeDirections(away);

        for (Direction d : opts) {
            if (rc.canMove(d)) {
                rc.move(d);
                brat.myLoc = rc.getLocation();
                Util.addToIndicatorString("STRAFE_BACK_ADJ");
                return true;
            }
        }

        // fallback: any move that increases distance
        int cur = brat.myLoc.distanceSquaredTo(closest.getLocation());
        Direction bestMove = null;
        int bestNew = cur;

        for (Direction d : Direction.allDirections()) {
            if (!rc.canMove(d)) continue;
            MapLocation n = brat.myLoc.add(d);
            int nd = n.distanceSquaredTo(closest.getLocation());
            if (nd > bestNew) {
                bestNew = nd;
                bestMove = d;
            }
        }

        if (bestMove != null) {
            rc.move(bestMove);
            brat.myLoc = rc.getLocation();
            Util.addToIndicatorString("STRAFE_BACK_ADJ_FALLBACK");
            return true;
        }

        return false;
    }

    /**
     * Higher-level retreat behavior:
     * Move toward nearby friendlies (or nearest Krat if none),
     * while trying to keep our facing toward the enemy centroid.
     *
     * This avoids "turn around and run", preserves visibility/comms,
     * and avoids chasing enemies forward.
     */
    private boolean fallBackTowardFriendliesFacingEnemy(MapLocation enemyCom) throws GameActionException {
        if (enemyCom == null) return false;
        if (!rc.isMovementReady()) return false;

        // Pick a fallback point: local friendlies COM; if none, nearest friendly Krat.
        MapLocation friendlyTarget = computeFriendlyComVisible();
        if (friendlyTarget == null) {
            friendlyTarget = brat.findNearestKrat(brat.myLoc);
        }
        if (friendlyTarget == null) return false;

        // Desired facing: toward enemyCom.
        Direction desiredFacing = brat.myLoc.directionTo(enemyCom);
        if (desiredFacing == null || desiredFacing == Direction.CENTER) desiredFacing = rc.getDirection();

        // Turn FIRST (if possible) to keep enemy in cone while moving.
        if (rc.isTurningReady() && rc.canTurn(desiredFacing) && rc.getDirection() != desiredFacing) {
            rc.turn(desiredFacing);
        }

        // Choose a move that improves distance to friendlyTarget,
        // and does not aggressively reduce distance to enemyCom.
        int curFriendly = Util.minMovesToReach(brat.myLoc, friendlyTarget);
        int curEnemy = Util.minMovesToReach(brat.myLoc, enemyCom);

        Direction best = null;
        int bestScore = Integer.MAX_VALUE;

        for (Direction d : Direction.allDirections()) {
            if (d == Direction.CENTER) continue;
            if (!rc.canMove(d)) continue;

            MapLocation n = brat.myLoc.add(d);

            int nf = Util.minMovesToReach(n, friendlyTarget);
            int ne = Util.minMovesToReach(n, enemyCom);

            // Avoid diving forward unless absolutely forced.
            // If we are already close to enemy, do not move closer.
            if (curEnemy <= 4 && ne < curEnemy) continue;

            // Score: strongly prefer moving closer to friendlies; mildly prefer not getting closer to enemy.
            // Lower is better.
            int score = 10 * nf + 2 * Math.max(0, curEnemy - ne);

            // Prefer moves that actually improve friendly distance.
            if (nf >= curFriendly && best != null) {
                // do not replace a better "improves" move with non-improving one
            }

            if (score < bestScore) {
                bestScore = score;
                best = d;
            }
        }

        if (best == null) return false;

        rc.move(best);
        brat.myLoc = rc.getLocation();
        Util.addToIndicatorString("FALLBACK->FRIENDLIES");

        // After moving, if turning is still available, re-face enemyCom (helpful if we couldn't turn earlier).
        Direction afterFacing = brat.myLoc.directionTo(enemyCom);
        if (afterFacing != null && afterFacing != Direction.CENTER) {
            if (rc.isTurningReady() && rc.canTurn(afterFacing) && rc.getDirection() != afterFacing) {
                rc.turn(afterFacing);
            }
        }

        return true;
    }

    private MapLocation computeFriendlyComVisible() {
        int fx = brat.myLoc.x;
        int fy = brat.myLoc.y;
        int cnt = 1;

        for (int i = 0; i < brat.friendlies; i++) {
            RobotInfo ri = brat.nearbyFriendlies[i];
            if (ri == null) break;
            if (ri.getTeam() != brat.myTeam) continue;
            if (ri.getType() == UnitType.BABY_RAT || ri.getType() == UnitType.RAT_KING) {
                MapLocation l = ri.getLocation();
                fx += l.x;
                fy += l.y;
                cnt++;
            }
        }

        if (cnt <= 1) return null; // no other friendlies
        return new MapLocation(fx / cnt, fy / cnt);
    }

    private boolean otherRatCanSenseMe(RobotInfo other) {
        Direction od = other.getDirection();
        if (od == null || od == Direction.CENTER) return true; // conservative

        Direction toMe = other.getLocation().directionTo(brat.myLoc);
        return (toMe == od) || (toMe == od.rotateLeft()) || (toMe == od.rotateRight());
    }

    private boolean targetFacingAway(RobotInfo other) {
        return !otherRatCanSenseMe(other);
    }

    private boolean checkPossibleRatNap(RobotInfo other) throws GameActionException {
        if (other == null) return false;
        if (other.getType() != UnitType.BABY_RAT) return false;

        MapLocation loc = other.getLocation();
        if (brat.myLoc.distanceSquaredTo(loc) > 2) return false;
        if (!rc.canCarryRat(loc)) return false;

        boolean sameTeam = (other.getTeam() == brat.myTeam);
        boolean lessHealth = other.getHealth() < rc.getHealth();
        boolean facingAway = targetFacingAway(other);

        return sameTeam || lessHealth || facingAway;
    }

    // ---------------------------------------------------------------------
    // Fight evaluation: 0..7 "need help" scale + boolean losing for legacy uses
    // ---------------------------------------------------------------------

    private static int hitsToDie(int hp) {
        if (hp <= 0) return 0;
        return (hp + 9) / 10;
    }

    /**
     * Returns 0..7 where 0 means "clearly winning" and 7 means "clearly losing".
     */
    public int needHelp0to7() {
        int fUnits = 1; // self
        int eUnits = 0;

        int fHits = hitsToDie(rc.getHealth());
        int eHits = 0;

        for (int i = 0; i < brat.friendlies; i++) {
            RobotInfo ri = brat.nearbyFriendlies[i];
            if (ri == null) break;
            if (ri.type == UnitType.BABY_RAT) {
                fUnits++;
                fHits += hitsToDie(ri.getHealth());
            }
        }

        for (int i = 0; i < brat.enemies; i++) {
            RobotInfo ri = brat.nearbyEnemies[i];
            if (ri == null) break;
            if (ri.type == UnitType.BABY_RAT) {
                eUnits++;
                eHits += hitsToDie(ri.getHealth());
            }
        }

        if (eUnits == 0) return 0;

        long fEff = (long) fHits * (long) fUnits;
        long eEff = (long) eHits * (long) eUnits;

        long denom = fEff + eEff;
        if (denom <= 0) return 4;

        double norm = ((double) (eEff - fEff)) / ((double) denom); // [-1,+1]
        int need = (int) Math.round((norm + 1.0) * 3.5);
        if (need < 0) need = 0;
        if (need > 7) need = 7;
        return need;
    }

    public boolean inLosingFight() {
        return needHelp0to7() >= 4;
    }

    // ---------------------------------------------------------------------
    // Attack / trap logic
    // ---------------------------------------------------------------------

    public boolean trappingAllowedForAttacking() throws GameActionException {
        if (rc.getAllCheese() < 30) return false;
        if (rc.senseNearbyRobots(8, brat.oppTeam).length == 0) return false;

        if (brat.friendlyKratNearby) {
            return true;
        } else if (brat.enemyKratNearby) {
            if (rc.getRawCheese() >= 30 || !brat.kratNeedsCheese()) return true;
        } else if ((rc.getRawCheese() >= 30 || !brat.kratNeedsCheese()) && inLosingFight()) {
            return true;
        }

        return false;
    }

    public boolean attackLogic() throws GameActionException {

        // 1) Update squeak state; possibly broadcast CONTACT; choose assist target.
        combatSqueaking.tick();

        // 2) If we are not in direct contact, consider assisting a CONTACT.
        //    IMPORTANT: CombatSqueaking already hard-blocks DEPOSITING/RETURNING_WITH_INFO assists,
        //    but we also gate here defensively.
        if (maybeAssistFromSqueaks()) return true;

        // 3) If we are in direct contact, decide whether to hold/retreat-toward-friendlies/push.
        if (maybeMicroFromLocalState()) return true;

        // 4) If we are not action-ready, at least avoid adjacency damage.
        if (!rc.isActionReady()) {
            return strafeBackIfThreatAdjacent();
        }

        // 5) Normal combat action logic (attack/ratnap/trap) continues below.
        // (Throwing code omitted here if you removed it in your current branch; keep yours if still used.)

        MapLocation bestBratToAttack = null;
        int bestBratHealth = Integer.MAX_VALUE;
        int worstBratHealth = 0;
        MapLocation bestBratToRatnap = null;

        int enemyX = 0;
        int enemyY = 0;

        for (RobotInfo info : brat.nearbyEnemies) {
            if (info == null) break;

            enemyX += info.getLocation().x;
            enemyY += info.getLocation().y;

            if (info.getType() == UnitType.RAT_KING) {
                Util.addToIndicatorString("Attack King: " + info.getLocation());
                Util.tryMove(rc.getLocation().directionTo(info.getLocation()));
                MapLocation attackLoc = rc.getLocation().add(rc.getLocation().directionTo(info.getLocation()));
                if (rc.canAttack(attackLoc)) rc.attack(attackLoc);
                return true;

            } else if (info.getType() == UnitType.BABY_RAT) {
                if (info.getHealth() < bestBratHealth && Util.minMovesToReach(rc.getLocation(), info.getLocation()) <= 2) {
                    bestBratHealth = info.getHealth();
                    bestBratToAttack = info.getLocation();
                }
                if (checkPossibleRatNap(info)) {
                    if (info.getHealth() > worstBratHealth) {
                        worstBratHealth = info.getHealth();
                        bestBratToRatnap = info.getLocation();
                    }
                }
            }
        }

        if (bestBratToRatnap != null) {
            if (rc.canCarryRat(bestBratToRatnap)) {
                rc.carryRat(bestBratToRatnap);
                ratnapStart = rc.getRoundNum();
            }
        }

        if (brat.enemies > 0 && rc.isActionReady() && trappingAllowedForAttacking()) {
            enemyX /= brat.enemies;
            enemyY /= brat.enemies;
            Direction[] trapBuilding = Util.closeDirections(brat.myLoc.directionTo(new MapLocation(enemyX, enemyY)));
            for (Direction dir : trapBuilding) {
                MapLocation trapLoc = brat.myLoc.add(dir);
                if (rc.canPlaceRatTrap(trapLoc)) {
                    rc.placeRatTrap(trapLoc);
                    break;
                }
            }
        }

        if (rc.isActionReady() && bestBratToAttack != null) {
            Util.addToIndicatorString("Attack: " + bestBratToAttack);
            if (rc.canAttack(bestBratToAttack)) {
                rc.attack(bestBratToAttack);
                return false;
            } else {
                Util.tryMove(rc.getLocation().directionTo(bestBratToAttack));
                if (rc.canAttack(bestBratToAttack)) rc.attack(bestBratToAttack);
                return true;
            }
        }

        if (rc.isActionReady() && brat.cats > 0) {
            MapLocation bestCatToAttack = null;
            int bestCatHealth = Integer.MAX_VALUE;
            for (RobotInfo info : brat.nearbyCats) {
                if (info == null) break;
                if (info.getHealth() < bestCatHealth) {
                    bestCatHealth = info.getHealth();
                    bestCatToAttack = info.getLocation();
                }
            }
            if (bestCatToAttack != null && rc.canAttack(bestCatToAttack)) {
                rc.attack(bestCatToAttack);
            }
        }

        return false;
    }

    // ---------------------------------------------------------------------
    // Squeak-driven decision helpers
    // ---------------------------------------------------------------------

    /**
     * Assist logic:
     * - Never assist if DEPOSITING or RETURNING_WITH_INFO.
     * - Only moves 1 step toward chosen assist target if CombatSqueaking selected one.
     */
    private boolean maybeAssistFromSqueaks() throws GameActionException {
        if (!rc.isMovementReady()) return false;

        // HARD GATE: do not get sucked into fights while heading to Krat.
        if (brat.mode == Mode.DEPOSITING || brat.mode == Mode.RETURNING_WITH_INFO) return false;

        if (combatSqueaking == null) return false;
        if (combatSqueaking.hasLocalContact()) return false;

        MapLocation target = combatSqueaking.chooseAssistTarget();
        if (target == null) return false;

        // ACK so the front knows we're coming (countable locally).
        combatSqueaking.sendAckToward(target);

        // Move one step toward the approximated fight location.
        brat.nav.goTo(target, NavigationMode.BUGNAV);
        Util.addToIndicatorString("ASSIST->" + target);
        return true;
    }

    /**
     * Local contact micro:
     * - If losing and not enough help: fall back toward friendlies while facing enemy COM.
     * - If losing but enough ACK+friendlies: hold.
     * - If winning/even: do not retreat (let normal attack/move-to-attack pressure).
     *
     * Deposit/returning behavior:
     * - If we are DEPOSITING or RETURNING_WITH_INFO and in local contact, prefer fallback
     *   (do not "hold" waiting for help).
     */
    private boolean maybeMicroFromLocalState() throws GameActionException {
        if (combatSqueaking == null) return false;
        if (!combatSqueaking.hasLocalContact()) return false;

        MapLocation enemyCom = combatSqueaking.getLocalEnemyCom();
        if (enemyCom == null) return false;

        int need = needHelp0to7();
        int support = combatSqueaking.getTotalAcksHeard() + brat.friendlies;

        boolean headingToKrat = (brat.mode == Mode.DEPOSITING || brat.mode == Mode.RETURNING_WITH_INFO);

        // Losing: decide hold vs fallback-to-friendlies.
        if (need >= 4) {
            // If heading to Krat, do not hold; just fallback toward friendlies while facing.
            if (headingToKrat) {
                boolean moved = fallBackTowardFriendliesFacingEnemy(enemyCom);
                if (moved) return true;
                return false;
            }

            // Otherwise: hold if meaningful help is on the way.
            int holdThreshold = 2 + (need / 2); // need 4->4, need 7->5
            if (support >= holdThreshold) {
                Util.addToIndicatorString("HOLD need=" + need + " sup=" + support);
                return false;
            }

            // Not enough help: fall back toward friendlies while keeping facing enemy.
            boolean moved = fallBackTowardFriendliesFacingEnemy(enemyCom);
            if (moved) {
                Util.addToIndicatorString("FALLBACK need=" + need + " sup=" + support);
                return true;
            }
            return false;
        }

        // Winning/even: do not retreat.
        Util.addToIndicatorString("PRESS need=" + need + " sup=" + support);
        return false;
    }

    // ---------------------------------------------------------------------
    // Unseen-damage evade logic (as in your prior file)
    // ---------------------------------------------------------------------

    private boolean canSeeAnyEnemyBabyRatNow() throws GameActionException {
        RobotInfo[] rs = rc.senseNearbyRobots();
        for (RobotInfo r : rs) {
            if (r.getType() == UnitType.BABY_RAT && r.getTeam() != rc.getTeam()) {
                return true;
            }
        }
        return false;
    }

    private boolean doEvadeScanThenOrbit() throws GameActionException {
        if (!rc.isMovementReady()) return false;

        Direction cur = rc.getDirection();
        if (cur == null || cur == Direction.CENTER) cur = Direction.NORTH;

        Direction targetFacing;
        if (evadeClockwise) {
            if (evadeScanStep == 0) targetFacing = cur.rotateRight().rotateRight(); // +90
            else if (evadeScanStep == 1) targetFacing = cur.opposite();             // 180
            else targetFacing = cur.rotateLeft().rotateLeft();                      // -90
        } else {
            if (evadeScanStep == 0) targetFacing = cur.rotateLeft().rotateLeft();   // -90
            else if (evadeScanStep == 1) targetFacing = cur.opposite();             // 180
            else targetFacing = cur.rotateRight().rotateRight();                    // +90
        }

        if (rc.canTurn(targetFacing)) {
            rc.turn(targetFacing);
            evadeScanStep = (evadeScanStep + 1) % 3;
        }

        if (canSeeAnyEnemyBabyRatNow()) return true;

        Direction side = evadeClockwise ? targetFacing.rotateRight() : targetFacing.rotateLeft();
        if (rc.canMove(side)) {
            rc.move(side);
            brat.myLoc = rc.getLocation();
            return true;
        }

        Direction back = targetFacing.opposite();
        if (rc.canMove(back)) {
            rc.move(back);
            brat.myLoc = rc.getLocation();
            return true;
        }

        for (Direction d : Direction.allDirections()) {
            if (rc.canMove(d)) {
                rc.move(d);
                brat.myLoc = rc.getLocation();
                return true;
            }
        }

        return true;
    }

    public boolean handleUnseenBabyRatDamage() throws GameActionException {
        int curHealth = rc.getHealth();

        if (prevHealth == -1) {
            prevHealth = curHealth;
            return false;
        }

        int dmg = prevHealth - curHealth;
        prevHealth = curHealth;

        if (evadeTicks > 0) {
            if (canSeeAnyEnemyBabyRatNow()) {
                evadeTicks = 0;
                evadeScanStep = 0;
                return false;
            }
            boolean acted = doEvadeScanThenOrbit();
            evadeTicks--;
            return acted;
        }

        if (dmg <= 0) return false;

        if (dmg >= 50) {
            brat.mode = Mode.RUN_AWAY_FROM_CAT;
            brat.last_seen_cat = 0;
            return false;
        }

        if (!canSeeAnyEnemyBabyRatNow()) {
            evadeTicks = 3;
            evadeScanStep = 0;
            evadeClockwise = (((rc.getRoundNum() ^ rc.getID()) & 1) == 0);

            boolean acted = doEvadeScanThenOrbit();
            evadeTicks--;
            return acted;
        }

        return false;
    }

    public boolean tryThrowCarriedRat() throws GameActionException {
        if (rc.getCarrying() == null) return false;

        boolean actionReady = rc.isActionReady();
        boolean moveReady = rc.isMovementReady();

        int heldRounds = (ratnapStart >= 0) ? (rc.getRoundNum() - ratnapStart) : 0;
        Util.addToIndicatorString("throwing rat");

        if (actionReady) {
            Direction[] candidates = Direction.values();
            for (Direction candDirection : candidates) {

                if (rc.getDirection() == candDirection || rc.canTurn(candDirection)) {
                    if (wouldThrowHitUseful(candDirection)) {
                        if (rc.getDirection() != candDirection) rc.turn(candDirection);
                        rc.throwRat();
                        ratnapStart = -1;
                        return true;
                    }
                }
            }
        }

        if (heldRounds >= 9 && actionReady && rc.canThrowRat()) {
            Direction panicDir = choosePanicThrowDirOppositeKing();
            if (panicDir != null) {
                if (rc.getDirection() == panicDir) {
                    rc.throwRat();
                    ratnapStart = -1;
                    return true;
                } else if (moveReady && rc.canTurn(panicDir)) {
                    rc.turn(panicDir);
                    plannedThrowDir = panicDir;
                    return true;
                }
            }
        }

        return false;
    }

    private boolean wouldThrowHitUseful(Direction dir) throws GameActionException {
        MapLocation start = rc.getLocation();
        MapLocation first = start.add(dir);

        if (!brat.isEmptyPassable(first)) return false;

        MapLocation cur = start;
        for (int step = 1; step <= 8; step++) {
            cur = cur.add(dir);

            if (rc.canSenseLocation(cur)) {
                RobotInfo ri = rc.senseRobotAtLocation(cur);
                if (ri != null) {
                    if (ri.getTeam() == Team.NEUTRAL && ri.getType() == UnitType.CAT) return true;
                    if (ri.getTeam() == brat.oppTeam && ri.getType() == UnitType.BABY_RAT) return true;
                    if (ri.getTeam() == brat.oppTeam && ri.getType() == UnitType.RAT_KING) return true;
                    return false;
                }

                MapInfo mi = rc.senseMapInfo(cur);
                if (!mi.isPassable()) {
                    return true;
                }
            }
            if (rc.onTheMap(cur)
                    && brat.localMapInfos[Util.getMapLocationAsInt(cur)] != null
                    && brat.localMapInfos[Util.getMapLocationAsInt(cur)].mapInfo != null
                    && !brat.localMapInfos[Util.getMapLocationAsInt(cur)].mapInfo.isPassable()) {
                return true;
            }
        }
        return false;
    }

    private Direction choosePanicThrowDirOppositeKing() throws GameActionException {
        MapLocation king = brat.findNearestKrat(rc.getLocation());
        Direction away = king.directionTo(rc.getLocation());
        if (away == null || away == Direction.CENTER) away = rc.getDirection();

        Direction[] prefs = Util.closeDirections(away);
        for (Direction d : prefs) {
            if (d == Direction.CENTER) continue;
            MapLocation first = rc.getLocation().add(d);
            if (rc.canSenseLocation(first) && brat.isEmptyPassable(first)) return d;
        }

        for (Direction d : Direction.allDirections()) {
            if (d == Direction.CENTER) continue;
            MapLocation first = rc.getLocation().add(d);
            if (rc.canSenseLocation(first) && brat.isEmptyPassable(first)) return d;
        }
        return null;
    }
}
