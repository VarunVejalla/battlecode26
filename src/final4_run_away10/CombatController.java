package final4_run_away10;

import battlecode.common.*;

public class CombatController {

    static class RatnapPlan {
        final Direction moveDir;   // Direction.CENTER means “no move”
        final Direction faceDir;   // direction we must face at the end (from final pos to target)
        RatnapPlan(Direction moveDir, Direction faceDir) {
            this.moveDir = moveDir;
            this.faceDir = faceDir;
        }
    }

    static class MotionPlan {
        final Direction initialTurnDir; // Direction we must face before the turn.
        final Direction moveDir; // Null means no move.
        final Direction finalFaceDir; // Direction we must face at the end (from final pos to target)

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
            // Util.log("Executing plan: " + this.toString());
            if(rc.getDirection() != initialTurnDir) {
                if(rc.canTurn(initialTurnDir)) {
                    rc.turn(initialTurnDir);
                } else {
                    // Util.logError("WTF??");
                }
            }

            if(this.moveDir != null) {
                if(rc.getDirection() == moveDir) {
                    if(rc.canMoveForward()) {
                        rc.moveForward();
                    } else {
                        // Util.logError("WTF 2??");
                    }
                } else {
                    if(rc.canMove(moveDir)) {
                        rc.move(moveDir);
                    } else {
                        // Util.logError("WTF 3??");
                    }
                }
            }

            if(rc.getDirection() != finalFaceDir) {
                if(rc.canTurn(finalFaceDir)) {
                    rc.turn(finalFaceDir);
                } else {
                    // Util.logError("WTF 4??");
                }
            }
        }

        @Override
        public String toString() {
            return "MotionPlan[turn to " + initialTurnDir + ", move " + moveDir + ", face " + finalFaceDir + "]";
        }
    }

    RobotController rc;
    int prevHealth = -1;
    int evadeTicks = 0;    
    int evadeScanStep = 0;              // how many steps left in the evade routine

    private final MapLocation[] recentTrapLocs = new MapLocation[Constants.COMBAT_TRAP_MEMORY];
    private final int[] recentTrapRounds = new int[Constants.COMBAT_TRAP_MEMORY];
    private int recentTrapIdx = 0;
    boolean evadeClockwise = true;      // pick a direction so we don't jitter

    MapLocation[] scannedRatTraps = new MapLocation[23];
    int numScannedRatTraps = 0;

    int throwScanStartRound = -1;   // when we started scanning
    int throwScanStep = 0;                 // 0..3 for 90-deg scan (or 0..7 for 45-deg scan)
    Direction plannedThrowDir = null;      // if we turned last round, this is the dir we planned to evaluate
    int ratnapStart = -1;  

    Brat brat;
    public CombatController(Brat brat) {
        this.rc = brat.rc;
        this.brat = brat;
    }

    private CombatSqueaking cs() { return brat.combatSqueaking; }

    private boolean moveAndNote(Direction d) throws GameActionException {
        if (d == null) return false;
        if (rc.canMove(d)) {
            rc.move(d);
            CombatSqueaking cs = cs();
            if (cs != null) cs.noteMoved(d);
            return true;
        }
        return false;
    }

    private boolean strafeBackIfThreatAdjacent() throws GameActionException {
        if (!rc.isMovementReady()) return false;

        RobotInfo closest = null;
        int bestD = Integer.MAX_VALUE;

        for (RobotInfo e : rc.senseNearbyRobots()) {
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;
            if(e.getTeam() != brat.oppTeam) continue;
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
                return true;
            }
        }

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

    private boolean isThrowDir8(Direction d) {
        return d != null && d != Direction.CENTER;
    }

    private boolean canDirectlyHitWithThrow(MapLocation from, Direction dir, MapLocation targetLoc)
        throws GameActionException {

        if (!isThrowDir8(dir)) return false;

        MapLocation cur = from.add(dir);

        while (!cur.equals(targetLoc)) {
            if (!rc.canSenseLocation(cur)) return false;

            MapInfo mi = rc.senseMapInfo(cur);

            // TODO: replace these with your engine’s actual blockers.
            // Keep it conservative if unsure.
            if (mi.isWall() || mi.isDirt()) {
                return false;
            }

            cur = cur.add(dir);
        }

        return true;
    }

    private boolean faceAndThrow(Direction desiredDir) throws GameActionException {
        Direction cur = rc.getDirection();
        if (cur != desiredDir) {
            if (!rc.isTurningReady()) return false;
            if (rc.canTurn(desiredDir)) rc.turn(desiredDir);
            else return false;
        }

        if (!rc.canThrowRat()) return false;
        rc.throwRat(); // throws along current facing
        return true;
    }

    private boolean tryThrowAtEnemyBabyRatWithOneStepReposition() throws GameActionException {
        // Need action to throw. Movement may also be needed if we do 1-step reposition.
        // Gather visible enemy BABY_RAT targets
        RobotInfo bestTarget = null;
        int bestScore = Integer.MAX_VALUE;

        for (int i = 0; i < BratVisionManager.enemies; i++) {
            RobotInfo e = BratVisionManager.nearbyEnemies[i];
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;

            int score = brat.myLoc.distanceSquaredTo(e.getLocation());
            if (score < bestScore) {
                bestScore = score;
                bestTarget = e;
            }
        }

        if (bestTarget == null) return false;

        MapLocation targetLoc = bestTarget.getLocation();

        Direction dir0 = Util.dirToHit(brat.myLoc, targetLoc);
        if (dir0 != null && canDirectlyHitWithThrow(brat.myLoc, dir0, targetLoc)) {
            return faceAndThrow(dir0);
        }

        if (!rc.isMovementReady()) return false;

        Direction bestMove = null;
        Direction bestThrowDir = null;
        boolean bestNeedsTurn = true;


        for (Direction moveDir : Direction.allDirections()) {
            if (moveDir == Direction.CENTER) continue;
            if (!rc.canMove(moveDir)) continue;

            MapLocation newLoc = brat.myLoc.add(moveDir);

            Direction throwDir = Util.dirToHit(newLoc, targetLoc);
            if (throwDir == null) continue;
            if (!canDirectlyHitWithThrow(newLoc, throwDir, targetLoc)) continue;

            boolean needsTurn = (throwDir != rc.getDirection());

            bestMove = moveDir;
            bestThrowDir = throwDir;
            bestNeedsTurn = needsTurn;

            if (!needsTurn) break;
        }

        if (bestMove == null) return false;
        moveAndNote(bestMove);
        brat.myLoc = rc.getLocation();

        if (bestNeedsTurn) {
            if (!rc.canTurn(bestThrowDir)) return false;
            rc.turn(bestThrowDir);
        }
        return faceAndThrow(bestThrowDir);

    }

    public int[] numHitsToDie(boolean isOurTeam) {
        // true if it's us
        RobotInfo[] visibleTeam;
        int[] hits = new int[10];
        if (isOurTeam) {
            hits[(rc.getHealth()-1)/10] += 1;
            visibleTeam = BratVisionManager.nearbyFriendlies;
        } else {
            visibleTeam = BratVisionManager.nearbyEnemies;
        }
        
        for (RobotInfo ri : visibleTeam) {
            if (ri == null) {
                break;
            }
            if (ri.type == UnitType.BABY_RAT) {
                hits[(ri.getHealth()-1)/10] += 1;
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
        while (cF[kF] == 0) {
            kF += 1;
        }
        int kE = 0;
        while (cE[kE] == 0) {
            kE += 1;
        }
        int remHitsF = (kF+1) * cF[kF];
        int remHitsE = (kE+1) * cE[kE];

        int friens = BratVisionManager.friendlies + 1;
        int ens = BratVisionManager.enemies;

        while(true) {
            if (friens <= 0) {
                return true;
            } else if (BratVisionManager.enemies <= 0) {
                return false;
            }
            int rateF = friens;
            int rateE = ens;

            if (remHitsE*rateE < remHitsF*rateF) {
                remHitsE = 0;
                remHitsF -= rateE*remHitsE/rateF;
            } else {
                remHitsE -= rateF*remHitsF/rateE;
                remHitsF = 0;
            }
            
            if (remHitsF == 0) {
                friens -= cF[kF];
                if (friens <= 0) {
                    return true;
                }
                kF += 1;
                while (kF < 10 && cF[kF] == 0) {
                   kF += 1;
                }
                if (kF == 10) {
                    return true;
                }
                remHitsF = (kF+1)*cF[kF];

            }

            if (remHitsE == 0) {
                BratVisionManager.enemies -= cE[kE];
                if (BratVisionManager.enemies <= 0) {
                    return false;
                }
                kE += 1;
                while (kE < 10 && cE[kE] == 0) {
                   kE += 1;
                }
                if (kE == 10) {
                    return false;
                }
                remHitsE = (kE+1)*cE[kE];
            }

        }
    }

    public boolean trappingAllowedForAttacking() throws GameActionException {
        if (rc.getAllCheese() < 30) {
            return false;
        }
        if (rc.senseNearbyRobots(8,brat.oppTeam).length == 0) {
            return false;
        }
        if (BratVisionManager.friendlyKratNearby) {// || rc.getHealth() <= 10) {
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

    public boolean isRatnappable(MapLocation currLoc, Direction facingDir, RobotInfo enemy) {
        // If you can't act, you can't ratnap.
        if(!rc.isActionReady()) {
            return false;
        }

        // If you aren't close enough.
        if(!currLoc.isWithinDistanceSquared(enemy.getLocation(), 2, facingDir, UnitType.BABY_RAT.visionConeAngle)) {
            return false;
        }

        // If enemy has lower health, you're good.
        if(enemy.getHealth() < rc.getHealth()) {
            return true;
        }

        // If enemy is facing away from you, you're good.
        if(!enemy.getLocation().isWithinDistanceSquared(currLoc, 2, enemy.getDirection(), UnitType.BABY_RAT.visionConeAngle)) {
            return true;
        }

        return false;
    }
    
    // 6 options: Do nothing, Move forward, move forward and then turn, turn then move forward, just strafe, strafe then turn (prioritize in that order).
    public MotionPlan getEnemyAttackPlan(RobotInfo enemy, boolean trynaRatnap) throws GameActionException {
        if(!rc.isActionReady()) {
            return null;
        }

        // Can only ratnap baby rats.
        if(trynaRatnap && (enemy.getType() != UnitType.BABY_RAT || rc.getCarrying() != null)) {
            return null;
        }

        // Case 1: We can attack them by doing nothing.
        Direction forwardDir = rc.getDirection();
        if (rc.canAttack(enemy.getLocation()) && 
                (!trynaRatnap || isRatnappable(rc.getLocation(), forwardDir, enemy))) {
            return new MotionPlan(forwardDir, null, forwardDir);
        }

        if(!rc.isMovementReady()) {
            return null;
        }

        // Case 2: We can attack them by moving forward.
        MapLocation forwardLoc = rc.getLocation().add(forwardDir);
        if (rc.canMoveForward() && forwardLoc.isWithinDistanceSquared(enemy.getLocation(), 2, forwardDir, UnitType.BABY_RAT.visionConeAngle) && 
                (!trynaRatnap || isRatnappable(forwardLoc, forwardDir, enemy))) {
            return new MotionPlan(forwardDir, forwardDir, forwardDir);
        }

        // Case 3: We can attack them by moving forward and then turning.
        if (rc.isTurningReady() && rc.canMoveForward() && forwardLoc.isWithinDistanceSquared(enemy.getLocation(), 2) &&
                (!trynaRatnap || isRatnappable(forwardLoc, forwardLoc.directionTo(enemy.getLocation()), enemy))) {
            return new MotionPlan(forwardDir, forwardDir, forwardLoc.directionTo(enemy.getLocation()));
        }

        MotionPlan bestMotionPlan = null;
        MapLocation[] adjLocs = Util.getLocationsAdjacentToBoth(rc.getLocation(), enemy.getLocation());
        for(MapLocation adjLoc : adjLocs) {
            if(adjLoc == null) {
                break;
            }

            Direction adjDir = rc.getLocation().directionTo(adjLoc);
            if(!rc.canMove(adjDir)) {
                continue;
            }

            // Case 4: We can attack them by turning and then moving forward. Best of these cases so just break.
            if (rc.isTurningReady() && adjLoc.isWithinDistanceSquared(enemy.getLocation(), 2, adjDir, UnitType.BABY_RAT.visionConeAngle) &&
                    (!trynaRatnap || isRatnappable(adjLoc, adjDir, enemy))) {
                bestMotionPlan = new MotionPlan(adjDir, adjDir, adjDir);
                break;
            }

            // Case 5: Just strafe.
            if(adjLoc.isWithinDistanceSquared(enemy.getLocation(), 2, forwardDir, UnitType.BABY_RAT.visionConeAngle) &&
                    (!trynaRatnap || isRatnappable(adjLoc, forwardDir, enemy))) {
                bestMotionPlan = new MotionPlan(forwardDir, adjDir, forwardDir);
            } else if(bestMotionPlan != null && rc.isTurningReady() &&
                    (!trynaRatnap || isRatnappable(adjLoc, adjLoc.directionTo(enemy.getLocation()), enemy))) {
                // Case 6: Strafe then turn.
                bestMotionPlan = new MotionPlan(forwardDir, adjDir, adjLoc.directionTo(enemy.getLocation()));
            }
        }

        return bestMotionPlan;
    }

    // 6 options: 1) Do nothing and pick them up, 2) Move forward and pick them up, 3) Move forward and turn then pick them up, 4) Turn then move forward and pick them up, 5) Strafe then pick them up, 6) Strafe then turn then pick them up (prioritize in that order).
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

            if (! (higherHealth || blindSpot)) continue;

            Direction neededFacing = newLoc.directionTo(tLoc);
            if (neededFacing == null || neededFacing == Direction.CENTER) continue;

            boolean needsTurn = (curFacing != neededFacing && curFacing != neededFacing.rotateLeft() && curFacing != neededFacing.rotateRight());

            // If we need to turn, ensure we can turn THIS TURN
            // (If your engine allows turn after moving, this is fine.
            //  If it doesn't, then only allow needsTurn when moveDir==CENTER.)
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

    public boolean attackLogic() throws GameActionException {
        // --- Squeak-based local adjacent attack hint ---
        // If a very nearby ally indicates an adjacent threat (even outside our vision cone),
        // prefer turning toward that direction and attempting an attack before other micro.
        CombatSqueaking cs = cs();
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
                    // Continue with remaining logic (movement/throw) as needed.
                }
            }
        }

        if (BratVisionManager.enemies > 0) {
            tryTurnTowardEnemies(cs);
        }

        
        // TODO: Run away (i.e. strafe backwards)?
        if(!rc.isActionReady()) {
            return strafeBackIfThreatAdjacent();
        }
        if (rc.canThrowRat()) {
            if (tryThrowAtEnemyBabyRatWithOneStepReposition()) {
                return true;                      
            }

        }
        // MapLocation bestBratToPickUp = null;
        int worstBratHealth = 0;
        MapLocation bestBratToRatnap = null;
        // RatnapPlan bestPlan = null;
        boolean checkCarrying = false; // checks if we can ratnap a rat who is carrying someone else
        MotionPlan bestRatnapPlan = null;
        int enemyX = 0;
        int enemyY = 0;
        for(RobotInfo info : BratVisionManager.nearbyEnemies) {
            if (info == null) {
                break;
            }
            enemyX += info.getLocation().x;
            enemyY += info.getLocation().y;
            if(info.getType() == UnitType.RAT_KING){
                Util.tryMove(rc.getLocation().directionTo(info.getLocation()));
                MapLocation attackLoc = rc.getLocation().add(rc.getLocation().directionTo(info.getLocation()));
                if(rc.canAttack(attackLoc)){
                    rc.attack(attackLoc);
                }
                return true;
            } else if(info.getType() == UnitType.BABY_RAT){
                // RatnapPlan ratnapPlan = checkPossibleRatNapWithOneStepReposition(info);
                if(info.getHealth() > worstBratHealth || (info.getCarryingRobot() != null && !checkCarrying)){
                    MotionPlan ratnapPlan = getEnemyAttackPlan(info, true);
                    if(ratnapPlan != null){
                        worstBratHealth = info.getHealth();
                        bestBratToRatnap = info.getLocation();
                        bestRatnapPlan = ratnapPlan;
                        if(info.getCarryingRobot() != null) checkCarrying = true;
                    }
                }
            }
        }

        // TODO: Check if we just ratnapped them T_T.
        if (bestBratToRatnap != null) {
            bestRatnapPlan.executePlan(rc);
            if (rc.canCarryRat(bestBratToRatnap)) {
                rc.carryRat(bestBratToRatnap);
                ratnapStart = rc.getRoundNum();
            } //else if(isRatnappable(rc.getLocation(), rc.getDirection(), rc.senseRobotAtLocation(bestBratToRatnap))) {
            //     rc.carryRat(bestBratToRatnap);
            //     // Util.logError("HOW CAN I NOT CARRY TF??");
            // }
        }
        if (BratVisionManager.enemies > 0) {
            if (rc.isActionReady()) {
                if (tryValueTrapAndMaybeRetreat()) {
                    return true;
                }
            }
            if (rc.isActionReady() && rc.isMovementReady()) {
                if (tryMoveThenValueTrap()) {
                    return true;
                }
            }
        }

        if (BratVisionManager.enemies > 0 && rc.isActionReady() && trappingAllowedForAttacking()) {
            enemyX /= BratVisionManager.enemies;
            enemyY /= BratVisionManager.enemies;
            Direction[] trapBuilding = Util.closeDirections(brat.myLoc.directionTo(new MapLocation(enemyX, enemyY)));
            MapLocation trapLoc;
            for (Direction dir : trapBuilding) {
                trapLoc = brat.myLoc.add(dir);
                if (rc.canPlaceRatTrap(trapLoc)) {
                    if (isTrapClustered(trapLoc)) continue;
                    brat.tryPickupAdjacentCheese();
                    rc.placeRatTrap(trapLoc);
                    noteTrapPlaced(trapLoc);
                    break;
                }
            }
        }

        // TODO: Also check if enemy brat is a threat (i.e. are we under attack??)
        if(rc.isActionReady()) {
            MapLocation bestBratToAttack = null;
            int bestBratHealth = Integer.MAX_VALUE;
            MotionPlan bestBratMotionPlan = null;
            for(RobotInfo info : BratVisionManager.nearbyEnemies) {
                if (info == null) {
                    break;
                }
                if(info.getType() == UnitType.BABY_RAT && info.getHealth() < bestBratHealth && Util.minMovesToReach(rc.getLocation(), info.getLocation()) <= 2){
                    MotionPlan motionPlan = getEnemyAttackPlan(info, false);
                    if(motionPlan != null){
                        bestBratHealth = info.getHealth();
                        bestBratToAttack = info.getLocation();
                        bestBratMotionPlan = motionPlan;
                    }
                }
            }

            if(bestBratToAttack != null){
                bestBratMotionPlan.executePlan(rc);
                if(rc.canAttack(bestBratToAttack)) {
                    rc.attack(bestBratToAttack);
                } else {
                    // Util.logError("HOW CAN I NOT ATTACK TF??");
                }
            }
        }

        if (BratVisionManager.enemies > 0 && rc.isActionReady() && rc.isMovementReady()) {
            if (tryApproachDistantEnemy(cs)) {
                return true;
            }
        }

        if (rc.isActionReady() && BratVisionManager.cats > 0) {
            MapLocation bestCatToAttack = null;
            int bestCatHealth = Integer.MAX_VALUE;
            for(RobotInfo info : BratVisionManager.nearbyCats) {
                if (info == null) {
                    break;
                } else if(info.getHealth() < bestCatHealth && rc.canAttack(bestCatToAttack)){
                    bestCatHealth = info.getHealth();
                    bestCatToAttack = info.getLocation();
                }
            }

            if(bestCatToAttack != null) {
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
        if (bestMoves <= 2) return false; // close-range logic handles this

        int rawCheese = rc.getRawCheese();
        int mineHint = (cs != null) ? cs.mineStateHint() : 0;

        int support = BratVisionManager.friendlies + 1; // include self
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

    private boolean isNearRelevantCheeseMine() {
        return brat.targetCheeseMine != null && Util.minMovesToReach(brat.myLoc, brat.targetCheeseMine) <= 3;
    }

    public boolean isEmptyPassable(MapLocation loc) throws GameActionException {
        if (!rc.canSenseLocation(loc)) return false;
        if (rc.senseRobotAtLocation(loc) != null) return false;
        MapInfo mi = rc.senseMapInfo(loc);
        return mi.isPassable();
    }

    private Direction choosePanicThrowDirOppositeKing() throws GameActionException {
        MapLocation king = Util.findNearestKrat(rc.getLocation()); // you already have this helper
        Direction away = king.directionTo(rc.getLocation());  // direction from king to me (i.e., away)
        if (away == null || away == Direction.CENTER) away = rc.getDirection();

        Direction[] prefs = Util.closeDirections(away); // assumes returns array like [away, slight left/right, ...]
        for (Direction d : prefs) {
            if (d == Direction.CENTER) continue;
            MapLocation first = rc.getLocation().add(d);
            if (rc.canSenseLocation(first) && isEmptyPassable(first)) return d;
        }

        for (Direction d : Direction.allDirections()) {
            if (d == Direction.CENTER) continue;
            MapLocation first = rc.getLocation().add(d);
            if (rc.canSenseLocation(first) && isEmptyPassable(first)) return d;
        }
        return null;
    }


    public boolean tryThrowCarriedRat() throws GameActionException {
        if (rc.getCarrying() == null) return false;
        
        boolean actionReady = rc.isActionReady();
        boolean moveReady = rc.isMovementReady();

        int heldRounds = (ratnapStart >= 0) ? (rc.getRoundNum() - ratnapStart) : 0;
        if(actionReady){
            Direction[] candidates = Direction.values();
            for(Direction candDirection: candidates){

                if(rc.getDirection() == candDirection || rc.canTurn(candDirection)){
                    if(wouldThrowHitUseful(candDirection)){
                        if(rc.getDirection() != candDirection) rc.turn(candDirection);
                        rc.throwRat();
                        ratnapStart = -1;
                        return true;
                    }
                }
                // if(wouldThrowHitUseful(candDirection) && rc)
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

        if (!isEmptyPassable(first)) return false;

        MapLocation cur = start;
        LocalMapInfo info;
        for (int step = 1; step <= 8; step++) {
            cur = cur.add(dir);

            if (rc.canSenseLocation(cur)){
                RobotInfo ri = rc.senseRobotAtLocation(cur);
                if (ri != null) {
                    if (ri.getTeam() == Team.NEUTRAL && ri.getType() == UnitType.CAT) return true;
                    if (ri.getTeam() == brat.oppTeam && ri.getType() == UnitType.BABY_RAT) return true;
                    if (ri.getTeam() == brat.oppTeam && ri.getType() == UnitType.RAT_KING) return true; // if allowed/wanted
                    return false; // don't throw into friendlies/other junk
                }

                MapInfo mi = rc.senseMapInfo(cur);
                if (!mi.isPassable()) {
                    // if (mi.hasDirt()) return true;
                    return true;
                }
            }

            info = brat.localMapInfos.getLocalMapInfo(MapManager.getMapLocationAsInt(cur));
            if(rc.onTheMap(cur) && info != null && info.mapInfo != null && !info.mapInfo.isPassable()){
                return true;
            }
        }
        return false;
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
            if (evadeScanStep == 0) targetFacing = cur.rotateRight().rotateRight(); // +90
            else if (evadeScanStep == 1) targetFacing = cur.opposite();             // 180
            else targetFacing = cur.rotateLeft().rotateLeft();                      // -90
        } else {
            if (evadeScanStep == 0) targetFacing = cur.rotateLeft().rotateLeft();   // -90
            else if (evadeScanStep == 1) targetFacing = cur.opposite();             // 180
            else targetFacing = cur.rotateRight().rotateRight();                    // +90
        }

        if(rc.canTurn(targetFacing)){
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

        return true; // we at least turned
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
            // TODO: Check if this was a rat trap or a cat attack.
            if(brat.catLogic.runningFromCat == null) {
                // Construct an imaginary cat based on where we think the cat is.
                // Assume it is behind us, facing us.
                Direction[] possCatLocationDirs = Util.closeDirections(rc.getDirection().opposite());
                for(Direction dir : possCatLocationDirs) {
                    MapLocation possCatLocation = rc.getLocation().add(dir);
                    Direction facingMe = dir.opposite();
                    if(!rc.onTheMap(possCatLocation)) {
                        continue;
                    }
                    brat.catLogic.runningFromCat = new RunningFromCatInfo(new RobotInfo(-1, Team.NEUTRAL, UnitType.CAT, 10000, possCatLocation, facingMe, 0, 0, null), rc.getRoundNum(), brat.mode);
                    brat.mode = Mode.RUN_AWAY_FROM_CAT;
                    break;
                }
            }
            return false;
        }

        if (!canSeeAnyEnemyBabyRatNow()) {
            evadeTicks = 3; // 3 turns of scan/orbit usually enough
            evadeScanStep = 0;
            evadeClockwise = (((rc.getRoundNum() ^ rc.getID()) & 1) == 0);

            boolean acted = doEvadeScanThenOrbit();
            evadeTicks--;
            return acted;
        }

        return false;
    }


    private boolean tryValueTrapAndMaybeRetreat() throws GameActionException {
        if (!rc.isActionReady()) return false;
        if (BratVisionManager.enemies <= 0) return false;

        final int trapCost = Constants.RAT_TRAP_COST;
        if (rc.getAllCheese() < trapCost) return false;
        if (rc.getActionCooldownTurns() >= 10) return false;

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

        brat.tryPickupAdjacentCheese();

        if (!rc.canPlaceRatTrap(bestLoc)) return false;
        rc.placeRatTrap(bestLoc);
        noteTrapPlaced(bestLoc);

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

    private boolean tryMoveThenValueTrap() throws GameActionException {
        if (!rc.isActionReady() || !rc.isMovementReady()) return false;
        if (BratVisionManager.enemies <= 0) return false;

        int closestMoves = getClosestEnemyMoves();
        if (closestMoves <= 2) return false; // we already have direct micro / trap options
        if (closestMoves > Constants.TRAP_MOVE_THEN_TRAP_MAX_ENEMY_MOVES) return false;

        if (rc.getRawCheese() >= Constants.TRAP_CHEESE_RESTICENCE_RAW && !isNearRelevantCheeseMine()) {
            return false;
        }

        Direction step = pickAdvanceStepForTrap();
        if (step == null || step == Direction.CENTER) return false;

        if (rc.canMove(step)) {
            rc.move(step);
            brat.myLoc = rc.getLocation();
            brat.tryPickupAdjacentCheese();
            return tryValueTrapAndMaybeRetreat();
        }
        return false;
    }

    private int getClosestEnemyMoves() {
        int best = Constants.INF;
        for (int i = 0; i < BratVisionManager.nearbyEnemies.length; i++) {
            RobotInfo ri = BratVisionManager.nearbyEnemies[i];
            if (ri == null) break;
            if (ri.getType() != UnitType.BABY_RAT && ri.getType() != UnitType.RAT_KING) continue;
            int mv = Util.minMovesToReach(brat.myLoc, ri.getLocation());
            if (mv < best) best = mv;
        }
        return best == Constants.INF ? 99 : best;
    }



    private Direction pickAdvanceStepForTrap() {
        RobotInfo closest = null;
        int best = Constants.INF;
        for (int i = 0; i < BratVisionManager.nearbyEnemies.length; i++) {
            RobotInfo ri = BratVisionManager.nearbyEnemies[i];
            if (ri == null) break;
            int mv = Util.minMovesToReach(brat.myLoc, ri.getLocation());
            if (mv < best) { best = mv; closest = ri; }
        }
        if (closest == null) return null;

        Direction toward = brat.myLoc.directionTo(closest.getLocation());
        Direction[] dirs = Util.closeDirections(toward);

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

        for (Direction d : dirs) {
            if (rc.canMove(d)) return d;
        }
        return null;
    }

    private boolean shouldRetreatAfterTrap() {
        int hp = rc.getHealth();
        if (hp <= Constants.TRAP_RETREAT_HP) return true;
        int nearEnemy = 0;
        for (int i = 0; i < BratVisionManager.nearbyEnemies.length; i++) {
            RobotInfo ri = BratVisionManager.nearbyEnemies[i];
            if (ri == null) break;
            if (Util.minMovesToReach(brat.myLoc, ri.getLocation()) <= 2) nearEnemy++;
        }
        return nearEnemy >= 2 && BratVisionManager.friendlies == 0;
    }

    private Direction retreatDirFromEnemies() {
        int ex = 0, ey = 0, cnt = 0;
        for (int i = 0; i < BratVisionManager.nearbyEnemies.length; i++) {
            RobotInfo ri = BratVisionManager.nearbyEnemies[i];
            if (ri == null) break;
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

    private double evaluateTrapNetValue(MapLocation trapLoc) {
        final int trapCost = Constants.RAT_TRAP_COST;
        final double ratCost = rc.getCurrentRatCost(); // treat as cheese-equivalent value
        final int myHp = rc.getHealth();
        final int myRaw = rc.getRawCheese();

        boolean likelyDieSoon = (myHp <= Constants.TRAP_DENY_HP)
                && (BratVisionManager.enemies >= Constants.TRAP_DENY_MIN_ENEMIES)
                && (BratVisionManager.friendlies == 0);

        double enemyDamageValue = 0.0;
        double enemyCheeseSwing = 0.0;

        for (int i = 0; i < BratVisionManager.nearbyEnemies.length; i++) {
            RobotInfo e = BratVisionManager.nearbyEnemies[i];
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT && e.getType() != UnitType.RAT_KING) continue;

            int mv = Util.minMovesToReach(e.getLocation(), trapLoc);
            if (mv > Constants.TRAP_EXPECT_MAX_MOVES) continue;

            double p = (mv <= 1) ? 1.0 : (mv == 2 ? 0.55 : 0.25);
            int dmg = Math.min(50, e.getHealth());
            enemyDamageValue += p * (ratCost * (dmg / 100.0));

            if (e.getHealth() <= 50) {
                double pkill = p * Constants.TRAP_KILL_PROB_FACTOR;
                if (pkill > 1.0) pkill = 1.0;
                enemyCheeseSwing += pkill * e.cheeseAmount * Constants.TRAP_ENEMY_CHEESE_SWING_FACTOR;
            }
        }

        int near = 0;
        for (int i = 0; i < BratVisionManager.nearbyEnemies.length; i++) {
            RobotInfo e = BratVisionManager.nearbyEnemies[i];
            if (e == null) break;
            int mv = Util.minMovesToReach(e.getLocation(), trapLoc);
            if (mv <= 2) near++;
        }
        double multiBonus = (near >= 2) ? Constants.TRAP_MULTI_ENEMY_BONUS : 0.0;
        double deny = likelyDieSoon ? (myRaw * Constants.TRAP_CHEESE_DENY_FACTOR) : 0.0;
        double mineBonus = isNearRelevantCheeseMine() ? Constants.TRAP_NEAR_MINE_BONUS : 0.0;
        double cost = trapCost * Constants.TRAP_COST_WEIGHT;

        return enemyDamageValue + enemyCheeseSwing + multiBonus + deny + mineBonus - cost;
    }

    private void noteTrapPlaced(MapLocation loc) {
        if (loc == null) return;
        recentTrapLocs[recentTrapIdx] = loc;
        recentTrapRounds[recentTrapIdx] = rc.getRoundNum();
        recentTrapIdx++;
        if (recentTrapIdx >= recentTrapLocs.length) recentTrapIdx = 0;
    }

    private void tryTurnTowardEnemies(CombatSqueaking cs) throws GameActionException {
        if (BratVisionManager.enemies <= 0) return;

        if (cs != null && cs.shouldUseLocalFocusOverride() && cs.focusDistBucket() == 0) return;

        MapLocation closest = null;
        int best = Integer.MAX_VALUE;
        for (RobotInfo e : BratVisionManager.nearbyEnemies) {
            if (e == null) break;
            int mv = Util.minMovesToReach(brat.myLoc, e.getLocation());
            if (mv < best) { best = mv; closest = e.getLocation(); }
        }
        if (closest == null) return;

        Direction want = brat.myLoc.directionTo(closest);
        if (want == null || want == Direction.CENTER) return;

        Direction cur = rc.getDirection();
        if (cur == want) return;

        boolean roughly = false;
        for (Direction d : Util.closeDirections(want)) {
            if (d == cur) { roughly = true; break; }
        }
        if (roughly) return;

        if (rc.canTurn(want)) rc.turn(want);
    }

    private boolean isTrapClustered(MapLocation loc) {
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
}
