package oligarchy_3;

import battlecode.common.*;

public class CombatController {
    RobotController rc;
    int prevHealth = -1;
    // evasion state when hit by an unseen baby rat
    int evadeTicks = 0;
    int evadeScanStep = 0;              // how many steps left in the evade routine
    boolean evadeClockwise = true;      // pick a direction so we don't jitter

    // --- throwing scan state ---
    int throwScanStartRound = -1;       // when we started scanning
    int throwScanStep = 0;             // 0..3 for 90-deg scan (or 0..7 for 45-deg scan)
    Direction plannedThrowDir = null;  // if we turned last round, this is the dir we planned to evaluate
    int ratnapStart = -1;

    Brat brat;
    ThrowMicro throwing;
    TrapMicro traps;
    RatnapMicro ratnap;
    HealthController health;

    public CombatController(Brat brat) {
        this.rc = brat.rc;
        this.brat = brat;
        this.throwing = new ThrowMicro(brat, this);
        this.traps = new TrapMicro(brat, this);
        this.ratnap = new RatnapMicro(brat, this);
        this.health = new HealthController(brat);

    }

    public boolean moveAndNote(Direction d) throws GameActionException {
        if (d == null) return false;
        if (rc.canMove(d)) {
            rc.move(d);
            CombatSqueaking cs = brat.combatSqueaking;
            if (cs != null) cs.noteMoved(d);
            return true;
        }
        return false;
    }

    private boolean strafeBackIfThreatAdjacent() throws GameActionException {
        if (!rc.isMovementReady()) return false;

        RobotInfo closest = null;
        int bestD = Integer.MAX_VALUE;
        int cnt = 0;
        // Only care about enemy BABY_RAT adjacent (distanceSquared <= 2 in BC grids)
        for (RobotInfo e : rc.senseNearbyRobots()) {
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;
            if (e.getTeam() != brat.oppTeam) continue;
            int d = brat.myLoc.distanceSquaredTo(e.getLocation());
            int f = Util.minMovesToReach(brat.myLoc, e.getLocation());
            if (f <= 2 && d < bestD) {
                bestD = d;
                closest = e;
                cnt += 1;
            }
        }
        if(cnt == 1 && bestD > 2) return false;
        if (closest == null) return false;

        // "Opposite of enemy direction" (move away from enemy)
        Direction away = brat.myLoc.directionTo(closest.getLocation()).opposite();

        // Try closest directions around "away" first (strafe-ish but still away)
        Direction[] opts = Util.closeDirections(away);
        for (Direction d : opts) {
            if (rc.canMove(d)) {
                rc.move(d);
                brat.myLoc = rc.getLocation();
                return true;
            }
        }

        // Fallback: any move that increases distance from the closest threat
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
            moveAndNote(bestMove);
            brat.myLoc = rc.getLocation();
            return true;
        }

        return false;
    }

    // TODO: Use up cheese if about to die. If attacking king, use up all of local cheese based on how many rounds we expect to survive.
    // Returns true if attacking a rat king.

    public int[] numHitsToDie(boolean isOurTeam) {
        RobotInfo[] visibleTeam;
        int[] hits = new int[10];
        if (isOurTeam) {
            hits[(rc.getHealth() - 1) / 10] += 1;
            visibleTeam = BratVisionManager.nearbyFriendlies;
        } else {
            visibleTeam = BratVisionManager.nearbyEnemies;
        }

        for (RobotInfo ri : visibleTeam) {
            if (ri == null) break;
            if (ri.type == UnitType.BABY_RAT) {
                hits[(ri.getHealth() - 1) / 10] += 1;
            }
        }
        return hits;
    }

    public boolean inLosingFight() {
        if (BratVisionManager.enemies <= 0) {
            return false;
        }

        int[] cF = numHitsToDie(true);
        int[] cE = numHitsToDie(false);
        int kF = 0;
        while (cF[kF] == 0) kF += 1;
        int kE = 0;
        while (cE[kE] == 0) kE += 1;

        int remHitsF = (kF + 1) * cF[kF];
        int remHitsE = (kE + 1) * cE[kE];

        int friens = BratVisionManager.friendlies + 1;
        int ens = BratVisionManager.enemies;

        while (true) {
            if (friens <= 0) {
                return true;
            } else if (BratVisionManager.enemies <= 0) {
                return false;
            }
            int rateF = friens;
            int rateE = ens;

            if (remHitsE * rateE < remHitsF * rateF) {
                remHitsE = 0;
                remHitsF -= rateE * remHitsE / rateF;
            } else {
                remHitsE -= rateF * remHitsF / rateE;
                remHitsF = 0;
            }

            if (remHitsF == 0) {
                friens -= cF[kF];
                if (friens <= 0) return true;
                kF += 1;
                while (kF < 10 && cF[kF] == 0) kF += 1;
                if (kF == 10) return true;
                remHitsF = (kF + 1) * cF[kF];
            }

            if (remHitsE == 0) {
                BratVisionManager.enemies -= cE[kE];
                if (BratVisionManager.enemies <= 0) return false;
                kE += 1;
                while (kE < 10 && cE[kE] == 0) kE += 1;
                if (kE == 10) return false;
                remHitsE = (kE + 1) * cE[kE];
            }
        }
    }

    public boolean trappingAllowedForAttacking() throws GameActionException {
        if (rc.getAllCheese() < 30) {
            return false;
        }
        if (rc.senseNearbyRobots(8, brat.oppTeam).length == 0) {
            return false;
        }
        if (BratVisionManager.friendlyKratNearby) {
            return true;
        } else if (BratVisionManager.enemyKratNearby) {
            if (rc.getRawCheese() >= 30 || !Util.kratNeedsCheese()) {
                return true;
            }
        } else if ((rc.getRawCheese() >= 30 || !Util.kratNeedsCheese()) && inLosingFight()) {
            return true;
        }

        return false;
    }

    public boolean attackLogic() throws GameActionException {
        // --- Squeak-based local adjacent attack hint ---
        CombatSqueaking cs = brat.combatSqueaking;
        if (cs != null
                && rc.isActionReady()
                && cs.shouldUseLocalFocusOverride()
                && cs.focusDistBucket() == 0
                && cs.focusAnchor() != null
                && Util.minMovesToReach(brat.myLoc, cs.focusAnchor()) <= Constants.COMBAT_CONTACT_USE_MAX_ANCHOR_MOVES) {

            boolean hasVisibleAdjAttack = false;
            for (RobotInfo e : BratVisionManager.nearbyEnemies) {
                if (e == null) break;
                if (e.getType() != UnitType.BABY_RAT) continue;
                if (brat.myLoc.distanceSquaredTo(e.getLocation()) <= 2) {
                    hasVisibleAdjAttack = true;
                    break;
                }
            }

            if (!hasVisibleAdjAttack) {
                Direction hinted = Util.intToDirection(cs.focusDirCode());
                MapLocation attackLoc = brat.myLoc.add(hinted);

                if (rc.getDirection() != hinted && rc.canTurn(hinted)) {
                    rc.turn(hinted);
                }
                if (rc.canAttack(attackLoc)) {
                    rc.attack(attackLoc);
                }
            }
        }
        Util.log("after combat squeaking");
        // --- General facing: keep vision on enemies when possible ---
        if (BratVisionManager.enemies > 0) {
            tryTurnTowardEnemies(cs);
        }
        Util.log("after trying to turn towards enemies");

        if (!rc.isActionReady()) {
            Util.log("strafe back");
            return strafeBackIfThreatAdjacent();
        }
        Util.log("after trying to strafe");
        // Last stand: if we’re about to die, dump all cheese into a bite now.
        health.tryLastStandBite();

        Util.log("after taking its last stand");

        // --- Throw micro ---
        if (rc.canThrowRat()) {
            Util.log("throwing rat");
            if (throwing.tryThrowAtEnemyBabyRatWithOneStepReposition()) {
                return true;
            }
        }
        Util.log("after trying to throw");
        for (RobotInfo info : BratVisionManager.nearbyEnemies) {
            if (info == null) break;
            if (info.getType() == UnitType.RAT_KING) {
                Util.tryMove(rc.getLocation().directionTo(info.getLocation()));
                MapLocation attackLoc = rc.getLocation().add(rc.getLocation().directionTo(info.getLocation()));
                if (rc.canAttack(attackLoc)) {
                    rc.attack(attackLoc);
                    Util.log("attacked" + attackLoc);
                    return true;
                }
                
            }
        }
        Util.log("after trying to attack king rat");
        // --- Ratnap micro (MotionPlan + getEnemyAttackPlan now live in RatnapMicro) ---
        ratnap.tryRatnapFlow();
        Util.log("after trying to ratnap");
        // --- Trap micro ---
        if (BratVisionManager.enemies > 0) {
            if (rc.isActionReady()) {
                if (traps.tryValueTrapAndMaybeRetreat()) {
                    return true;
                }
            }
            if (rc.isActionReady() && rc.isMovementReady()) {
                if (traps.tryMoveThenValueTrap()) {
                    return true;
                }
            }
        }

        int enemyX = 0; int enemyY = 0;
        for (RobotInfo info : BratVisionManager.nearbyEnemies) {
            if(info == null) break;
            enemyX += info.getLocation().x;
            enemyY += info.getLocation().y;
        }
        if (BratVisionManager.enemies > 0 && rc.isActionReady() && trappingAllowedForAttacking()) {
            enemyX /= BratVisionManager.enemies;
            enemyY /= BratVisionManager.enemies;
            Direction[] trapBuilding = Util.closeDirections(brat.myLoc.directionTo(new MapLocation(enemyX, enemyY)));
            MapLocation trapLoc;
            for (Direction dir : trapBuilding) {
                trapLoc = brat.myLoc.add(dir);
                if (rc.canPlaceRatTrap(trapLoc)) {
                    if (traps.isTrapClustered(trapLoc)) continue;
                    brat.tryPickupAdjacentCheese();
                    rc.placeRatTrap(trapLoc);
                    traps.noteTrapPlaced(trapLoc);
                    break;
                }
            }
        }

        // --- Attack micro (uses RatnapMicro.MotionPlan + ratnap.getEnemyAttackPlan) ---
        if (rc.isActionReady()) {
            MapLocation bestBratToAttack = null;
            int bestBratHealth = Integer.MAX_VALUE;
            RatnapMicro.MotionPlan bestBratMotionPlan = null;

            for (RobotInfo info : BratVisionManager.nearbyEnemies) {
                if (info == null) break;
                if (info.getType() == UnitType.BABY_RAT
                        && info.getHealth() < bestBratHealth
                        && Util.minMovesToReach(rc.getLocation(), info.getLocation()) <= 2) {

                    RatnapMicro.MotionPlan motionPlan = ratnap.getEnemyAttackPlan(info, false);
                    if (motionPlan != null) {
                        bestBratHealth = info.getHealth();
                        bestBratToAttack = info.getLocation();
                        bestBratMotionPlan = motionPlan;
                    }
                }
            }

            if (bestBratToAttack != null) {
                bestBratMotionPlan.executePlan(rc);
                if (rc.canAttack(bestBratToAttack)) {
                    rc.attack(bestBratToAttack);
                }
            }
        }

        // --- Approach logic (unchanged) ---
        if (BratVisionManager.enemies > 0 && rc.isActionReady() && rc.isMovementReady()) {
            if (tryApproachDistantEnemy(cs)) {
                return true;
            }
        }

        if (rc.isActionReady() && BratVisionManager.cats > 0) {
            MapLocation bestCatToAttack = null;
            int bestCatHealth = Integer.MAX_VALUE;
            for (RobotInfo info : BratVisionManager.nearbyCats) {
                if (info == null) break;
                else if (info.getHealth() < bestCatHealth && rc.canAttack(bestCatToAttack)) {
                    bestCatHealth = info.getHealth();
                    bestCatToAttack = info.getLocation();
                }
            }

            if (bestCatToAttack != null) {
                rc.attack(bestCatToAttack);
            }
        }

        return false;
    }

    private boolean tryApproachDistantEnemy(CombatSqueaking cs) throws GameActionException {
        MapLocation target = null;
        int bestMoves = Integer.MAX_VALUE;
        boolean targetIsKing = false;

        for (RobotInfo e : BratVisionManager.nearbyEnemies) {
            if (e == null) break;
            MapLocation el = e.getLocation();
            int mv = Util.minMovesToReach(brat.myLoc, el);
            if (mv < bestMoves) {
                bestMoves = mv;
                target = el;
                targetIsKing = (e.getType() == UnitType.RAT_KING);
            }
        }

        if (target == null) return false;
        if (bestMoves <= 2) return false;

        int rawCheese = rc.getRawCheese();
        int mineHint = (cs != null) ? cs.mineStateHint() : 0;

        int support = BratVisionManager.friendlies + 1;
        if (cs != null) support += cs.committedSupportCount();
        int enemyCnt = BratVisionManager.enemies;

        boolean cheeseHigh = rawCheese >= Constants.COMBAT_CHEESE_HIGH;
        boolean cheeseMed = rawCheese >= Constants.COMBAT_CHEESE_MED;

        boolean strong = support >= enemyCnt;
        boolean acceptableMineFight = (mineHint >= 2) && (support + 1 >= enemyCnt);

        if (cheeseHigh) {
            if (!(support >= enemyCnt + 1 && mineHint >= 2)) return false;
        } else if (cheeseMed) {
            if (!(strong || acceptableMineFight)) return false;
        } else {
            if (!(strong || acceptableMineFight)) return false;
        }

        int freeAdj = 0;
        for (Direction d : Direction.allDirections()) {
            if (d == Direction.CENTER) continue;
            if (rc.canMove(d)) freeAdj++;
        }
        if (!targetIsKing && freeAdj <= 1 && mineHint < 2) return false;

        Direction desired = brat.myLoc.directionTo(target);
        if (desired == null || desired == Direction.CENTER) return false;

        int cur = bestMoves;
        Direction best = null;
        int bestNew = cur;
        for (Direction d : Util.closeDirections(desired)) {
            if (!rc.canMove(d)) continue;
            MapLocation n = brat.myLoc.add(d);
            int nm = Util.minMovesToReach(n, target);
            if (nm < bestNew) {
                bestNew = nm;
                best = d;
            }
        }

        if (best != null && bestNew <= cur - 1) {
            return moveAndNote(best);
        }
        return false;
    }

    public boolean isEmptyPassable(MapLocation loc) throws GameActionException {
        if (!rc.canSenseLocation(loc)) return false;
        if (rc.senseRobotAtLocation(loc) != null) return false;
        MapInfo mi = rc.senseMapInfo(loc);
        return mi.isPassable();
    }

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
            if (evadeScanStep == 0) targetFacing = cur.rotateRight().rotateRight();
            else if (evadeScanStep == 1) targetFacing = cur.opposite();
            else targetFacing = cur.rotateLeft().rotateLeft();
        } else {
            if (evadeScanStep == 0) targetFacing = cur.rotateLeft().rotateLeft();
            else if (evadeScanStep == 1) targetFacing = cur.opposite();
            else targetFacing = cur.rotateRight().rotateRight();
        }

        if (rc.canTurn(targetFacing)) {
            rc.turn(targetFacing);
            evadeScanStep = (evadeScanStep + 1) % 3;
        }

        if (canSeeAnyEnemyBabyRatNow()) return true;

        Direction side = evadeClockwise ? targetFacing.rotateRight() : targetFacing.rotateLeft();
        if (rc.canMove(side)) {
            moveAndNote(side);
            brat.myLoc = rc.getLocation();
            return true;
        }

        Direction back = targetFacing.opposite();
        if (rc.canMove(back)) {
            moveAndNote(back);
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

        if (dmg == 20) {
            if (brat.catLogic.runningFromCat == null) {
                Direction[] possCatLocationDirs = Util.closeDirections(rc.getDirection().opposite());
                for (Direction dir : possCatLocationDirs) {
                    MapLocation possCatLocation = rc.getLocation().add(dir);
                    Direction facingMe = dir.opposite();
                    if (!rc.onTheMap(possCatLocation)) continue;
                    brat.catLogic.runningFromCat =
                            new RunningFromCatInfo(
                                    new RobotInfo(-1, Team.NEUTRAL, UnitType.CAT, 10000, possCatLocation, facingMe, 0, 0, null),
                                    rc.getRoundNum(),
                                    brat.mode
                            );
                    brat.mode = Mode.RUN_AWAY_FROM_CAT;
                    break;
                }
            }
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

    private void tryTurnTowardEnemies(CombatSqueaking cs) throws GameActionException {
        if (BratVisionManager.enemies <= 0) return;

        if (cs != null && cs.shouldUseLocalFocusOverride() && cs.focusDistBucket() == 0) return;

        MapLocation closest = null;
        int best = Integer.MAX_VALUE;
        for (RobotInfo e : BratVisionManager.nearbyEnemies) {
            if (e == null) break;
            int mv = Util.minMovesToReach(brat.myLoc, e.getLocation());
            if (mv < best) {
                best = mv;
                closest = e.getLocation();
            }
        }
        if (closest == null) return;

        Direction want = brat.myLoc.directionTo(closest);
        if (want == null || want == Direction.CENTER) return;

        Direction cur = rc.getDirection();
        if (cur == want) return;

        boolean roughly = false;
        for (Direction d : Util.closeDirections(want)) {
            if (d == cur) {
                roughly = true;
                break;
            }
        }
        if (roughly) return;

        if (rc.canTurn(want)) rc.turn(want);
    }
}