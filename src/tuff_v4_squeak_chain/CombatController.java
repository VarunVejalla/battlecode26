package tuff_v4_squeak_chain;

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
            System.out.println("Executing plan: " + this.toString());
            if(rc.getDirection() != initialTurnDir) {
                if(rc.canTurn(initialTurnDir)) {
                    rc.turn(initialTurnDir);
                } else {
                    Util.logError("WTF??");
                }
            }

            if(this.moveDir != null) {
                if(rc.getDirection() == moveDir) {
                    if(rc.canMoveForward()) {
                        rc.moveForward();
                    } else {
                        Util.logError("WTF 2??");
                    }
                } else {
                    if(rc.canMove(moveDir)) {
                        rc.move(moveDir);
                    } else {
                        Util.logError("WTF 3??");
                    }
                }
            }

            if(rc.getDirection() != finalFaceDir) {
                if(rc.canTurn(finalFaceDir)) {
                    rc.turn(finalFaceDir);
                } else {
                    Util.logError("WTF 4??");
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
// evasion state when hit by an unseen baby rat
    int evadeTicks = 0;    
    int evadeScanStep = 0;              // how many steps left in the evade routine
    boolean evadeClockwise = true;      // pick a direction so we don't jitter

// --- throwing scan state ---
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

        // Only care about enemy BABY_RAT adjacent (distanceSquared <= 2 in BC grids)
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

        // "Opposite of enemy direction" (move away from enemy)
        Direction away = brat.myLoc.directionTo(closest.getLocation()).opposite();

        // Try closest directions around "away" first (strafe-ish but still away)
        Direction[] opts = Util.closeDirections(away);
        for (Direction d : opts) {
            if (rc.canMove(d)) {
                rc.move(d);
                brat.myLoc = rc.getLocation();
                Util.addToIndicatorString("STRAFE_BACK");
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
            Util.addToIndicatorString("STRAFE_BACK_FALLBACK");
            return true;
        }

        return false;
    }

    // private boolean otherRatCanSenseMe(RobotInfo other) {
    //     Direction od = other.getDirection();
    //     if (od == null || od == Direction.CENTER) return true; // be conservative

    //     Direction toMe = other.getLocation().directionTo(brat.myLoc);
    //     return (toMe == od) || (toMe == od.rotateLeft()) || (toMe == od.rotateRight());
    // }

    // private boolean targetFacingAway(RobotInfo other) {
    //     return !otherRatCanSenseMe(other);
    // }

    // private boolean checkPossibleRatNap(RobotInfo other) throws GameActionException {
    //     if (other == null) return false;
    //     if (other.getType() != UnitType.BABY_RAT) return false;

    //     // Must be adjacent (including diagonals) and visible (you have RobotInfo so it is visible)
    //     MapLocation loc = other.getLocation();
    //     if (brat.myLoc.distanceSquaredTo(loc) > 2) return false;

    //     // Must be able to perform the carry action
    //     if (!rc.canCarryRat(loc)) return false;

    //     // --- eligibility criteria (ANY of these) ---
    //     boolean sameTeam = (other.getTeam() == brat.myTeam);
    //     boolean lessHealth = other.getHealth() < rc.getHealth();
    //     boolean facingAway = targetFacingAway(other);

    //     return sameTeam || lessHealth || facingAway;
    // }

    // TODO: Use up cheese if about to die. If attacking king, use up all of local cheese based on how many rounds we expect to survive.
    // Returns true if attacking a rat king.

    private boolean isThrowDir8(Direction d) {
        return d != null && d != Direction.CENTER;
    }

    private boolean canDirectlyHitWithThrow(MapLocation from, Direction dir, MapLocation targetLoc)
        throws GameActionException {

        if (!isThrowDir8(dir)) return false;

        // Step along the ray until we reach target; fail if blocked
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

        for (int i = 0; i < brat.enemies; i++) {
            RobotInfo e = brat.nearbyEnemies[i];
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;

            // Must be in vision by construction; still okay.
            int score = brat.myLoc.distanceSquaredTo(e.getLocation());
            if (score < bestScore) {
                bestScore = score;
                bestTarget = e;
            }
        }

        if (bestTarget == null) return false;

        MapLocation targetLoc = bestTarget.getLocation();

        // 0-step attempt: can we throw right now and hit it?
        Direction dir0 = Util.dirToHit(brat.myLoc, targetLoc);
        if (dir0 != null && canDirectlyHitWithThrow(brat.myLoc, dir0, targetLoc)) {
            return faceAndThrow(dir0);
        }

        // 1-step attempt: can we move to ANY adjacent square then throw to hit?
        if (!rc.isMovementReady()) return false;

        Direction bestMove = null;
        Direction bestThrowDir = null;
        boolean bestNeedsTurn = true;


        // Pick a move+throw plan: prefer no-turn, otherwise keep last turn-needed fallback
        for (Direction moveDir : Direction.allDirections()) {
            if (moveDir == Direction.CENTER) continue;
            if (!rc.canMove(moveDir)) continue;

            MapLocation newLoc = brat.myLoc.add(moveDir);

            Direction throwDir = Util.dirToHit(newLoc, targetLoc);
            if (throwDir == null) continue;
            if (!canDirectlyHitWithThrow(newLoc, throwDir, targetLoc)) continue;

            boolean needsTurn = (throwDir != rc.getDirection());

            // remember this valid option
            bestMove = moveDir;
            bestThrowDir = throwDir;
            bestNeedsTurn = needsTurn;

            // prefer the no-turn option immediately
            if (!needsTurn) break;
        }

        if (bestMove == null) return false;
        // Execute move
        moveAndNote(bestMove);
        brat.myLoc = rc.getLocation();

        // If we need to turn, do it now (only if allowed by your rules)
        if (bestNeedsTurn) {
            // If your turn requires movement readiness, this will now be false after moving.
            if (!rc.canTurn(bestThrowDir)) return false;
            rc.turn(bestThrowDir);
        }
        // If faceAndThrow internally turns, remove that behavior; at this point we're either already facing
        // or we've turned explicitly.
        return faceAndThrow(bestThrowDir);

    }

    public int[] numHitsToDie(boolean isOurTeam) {
        // true if it's us
        RobotInfo[] visibleTeam;
        int[] hits = new int[10];
        if (isOurTeam) {
            hits[(rc.getHealth()-1)/10] += 1;
            visibleTeam = brat.nearbyFriendlies;
        } else {
            visibleTeam = brat.nearbyEnemies;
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
        if (brat.enemies <= 0) {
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

        int friens = brat.friendlies+1;
        int ens = brat.enemies;

        while(true) {
            if (friens <= 0) {
                return true;
            } else if (brat.enemies <= 0) {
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
                brat.enemies -= cE[kE];
                if (brat.enemies <= 0) {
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
        if (brat.friendlyKratNearby) {// || rc.getHealth() <= 10) {
            return true;
        } else if (brat.enemyKratNearby) {
            if (rc.getRawCheese() >= 30 || !brat.kratNeedsCheese()) {
                return true;
            }
        } else if ((rc.getRawCheese() >= 30 || !brat.kratNeedsCheese()) && inLosingFight()) {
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
            System.out.println("Case 1");
            return new MotionPlan(forwardDir, null, forwardDir);
        }

        if(!rc.isMovementReady()) {
            return null;
        }

        // Case 2: We can attack them by moving forward.
        MapLocation forwardLoc = rc.getLocation().add(forwardDir);
        if (rc.canMoveForward() && forwardLoc.isWithinDistanceSquared(enemy.getLocation(), 2, forwardDir, UnitType.BABY_RAT.visionConeAngle) && 
                (!trynaRatnap || isRatnappable(forwardLoc, forwardDir, enemy))) {
            System.out.println("Case 2");
            return new MotionPlan(forwardDir, forwardDir, forwardDir);
        }

        // Case 3: We can attack them by moving forward and then turning.
        if (rc.isTurningReady() && rc.canMoveForward() && forwardLoc.isWithinDistanceSquared(enemy.getLocation(), 2) &&
                (!trynaRatnap || isRatnappable(forwardLoc, forwardLoc.directionTo(enemy.getLocation()), enemy))) {
            System.out.println("Case 3");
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

            System.out.println("Can move in adjDir: " + adjDir);
            // Case 4: We can attack them by turning and then moving forward. Best of these cases so just break.
            if (rc.isTurningReady() && adjLoc.isWithinDistanceSquared(enemy.getLocation(), 2, adjDir, UnitType.BABY_RAT.visionConeAngle) &&
                    (!trynaRatnap || isRatnappable(adjLoc, adjDir, enemy))) {
                System.out.println("Case 4");
                bestMotionPlan = new MotionPlan(adjDir, adjDir, adjDir);
                break;
            }

            // Case 5: Just strafe.
            if(adjLoc.isWithinDistanceSquared(enemy.getLocation(), 2, forwardDir, UnitType.BABY_RAT.visionConeAngle) &&
                    (!trynaRatnap || isRatnappable(adjLoc, forwardDir, enemy))) {
                System.out.println("Case 5");
                bestMotionPlan = new MotionPlan(forwardDir, adjDir, forwardDir);
            } else if(bestMotionPlan != null && rc.isTurningReady() &&
                    (!trynaRatnap || isRatnappable(adjLoc, adjLoc.directionTo(enemy.getLocation()), enemy))) {
                // Case 6: Strafe then turn.
                System.out.println("Case 6");
                bestMotionPlan = new MotionPlan(forwardDir, adjDir, adjLoc.directionTo(enemy.getLocation()));
            }
        }

        return bestMotionPlan;
    }

    // 6 options: 1) Do nothing and pick them up, 2) Move forward and pick them up, 3) Move forward and turn then pick them up, 4) Turn then move forward and pick them up, 5) Strafe then pick them up, 6) Strafe then turn then pick them up (prioritize in that order).
    public RatnapPlan checkPossibleRatNapWithOneStepReposition(RobotInfo other) throws GameActionException {
        // Carry is an action, so must be action-ready now

        MapLocation tLoc = other.getLocation();
        Direction curFacing = rc.getDirection();
        if (curFacing == null || curFacing == Direction.CENTER) curFacing = Direction.NORTH;

        RatnapPlan best = null;
        int bestScore = Integer.MIN_VALUE;

        // Consider "no move" plus all 8 moves
        for (Direction moveDir : Direction.allDirections()) {
            boolean needsMove = false;
            if (moveDir != Direction.CENTER) {
                if (!rc.isMovementReady()) continue;
                if (!rc.canMove(moveDir)) continue;
                needsMove = true;
            } 
            MapLocation newLoc = brat.myLoc.add(moveDir);

            // Must end adjacent
            if (newLoc.distanceSquaredTo(tLoc) > 2) continue;

            // Eligibility from the FINAL position
            boolean higherHealth = (rc.getHealth() > other.getHealth());   
            boolean blindSpot = Util.targetFacingAwayFromPos(other, newLoc);  

            if (! (higherHealth || blindSpot)) continue;

            // Must be facing the rat at the end
            Direction neededFacing = newLoc.directionTo(tLoc);
            if (neededFacing == null || neededFacing == Direction.CENTER) continue;

            boolean needsTurn = (curFacing != neededFacing && curFacing != neededFacing.rotateLeft() && curFacing != neededFacing.rotateRight());

            // If we need to turn, ensure we can turn THIS TURN
            // (If your engine allows turn after moving, this is fine.
            //  If it doesn't, then only allow needsTurn when moveDir==CENTER.)
            if (needsTurn) {
                if (!rc.canTurn(neededFacing)) continue;
            }

            // Also require that carry will be possible from newLoc.
            // We can’t truly "canCarryRat" from newLoc without moving, but we can approximate:
            // If moveDir == CENTER, check now; if moveDir != CENTER we check later during execution.
            if (moveDir == Direction.CENTER && !rc.canCarryRat(tLoc)) continue;

            // Score: prefer plans that require no turn, then blind spot, then higher health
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

            // Do not turn needlessly if we already have a visible adjacent attack.
            boolean hasVisibleAdjAttack = false;
            for (RobotInfo e : brat.nearbyEnemies) {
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

                // Important: many engines make canAttack depend on current facing.
                // So: turn first (if possible), then re-check canAttack.
                if (rc.getDirection() != hinted && rc.canTurn(hinted)) {
                    rc.turn(hinted);
                }
                if (rc.canAttack(attackLoc)) {
                    rc.attack(attackLoc);
                    // Continue with remaining logic (movement/throw) as needed.
                }
            }
        }

        
        // TODO: Run away (i.e. strafe backwards)?
        if(!rc.isActionReady()) {
            return strafeBackIfThreatAdjacent();
        }
        if (rc.canThrowRat()) {
            if (tryThrowAtEnemyBabyRatWithOneStepReposition()) {
                return true;                      // if your attackLogic expects “I used my action”
            }

        }

        // MapLocation bestBratToPickUp = null;
        int worstBratHealth = 0;
        MapLocation bestBratToRatnap = null;
        // RatnapPlan bestPlan = null;
        MotionPlan bestRatnapPlan = null;
        int enemyX = 0;
        int enemyY = 0;

        for(RobotInfo info : brat.nearbyEnemies) {
            if (info == null) {
                break;
            }
            enemyX += info.getLocation().x;
            enemyY += info.getLocation().y;
            if(info.getType() == UnitType.RAT_KING){
                Util.addToIndicatorString("Attack Mode: " + info.getLocation());
                Util.tryMove(rc.getLocation().directionTo(info.getLocation()));
                MapLocation attackLoc = rc.getLocation().add(rc.getLocation().directionTo(info.getLocation()));
                if(rc.canAttack(attackLoc)){
                    rc.attack(attackLoc);
                }
                return true;
            } else if(info.getType() == UnitType.BABY_RAT){
                // see if we can move and turn to ratnap another rat
                // RatnapPlan ratnapPlan = checkPossibleRatNapWithOneStepReposition(info);
                if(info.getHealth() > worstBratHealth){
                    MotionPlan ratnapPlan = getEnemyAttackPlan(info, true);
                    if(ratnapPlan != null){
                        worstBratHealth = info.getHealth();
                        bestBratToRatnap = info.getLocation();
                        bestRatnapPlan = ratnapPlan;
                    }
                }
            }
        }

        // TODO: Check if we just ratnapped them T_T.
        if (bestBratToRatnap != null) {
            Util.addToIndicatorString("Ratnap Mode: " + bestBratToRatnap);
            bestRatnapPlan.executePlan(rc);
            Util.log("Finished movement execution");
            if (rc.canCarryRat(bestBratToRatnap)) {
                rc.carryRat(bestBratToRatnap);
                ratnapStart = rc.getRoundNum();
            } else if(isRatnappable(rc.getLocation(), rc.getDirection(), rc.senseRobotAtLocation(bestBratToRatnap))) {
                rc.carryRat(bestBratToRatnap);
                Util.logError("HOW CAN I NOT CARRY TF??");
            }
        }

        if (brat.enemies > 0 && rc.isActionReady() && trappingAllowedForAttacking()) {
            enemyX /= brat.enemies;
            enemyY /= brat.enemies;
            Direction[] trapBuilding = Util.closeDirections(brat.myLoc.directionTo(new MapLocation(enemyX, enemyY)));
            MapLocation trapLoc;
            for (Direction dir : trapBuilding) {
                trapLoc = brat.myLoc.add(dir);
                if (rc.canPlaceRatTrap(trapLoc)) {
                    rc.placeRatTrap(trapLoc);
                    break;
                }
            }
        }

        // Try attacking.
        // TODO: Also check if enemy brat is a threat (i.e. are we under attack??)
        if(rc.isActionReady()) {
            MapLocation bestBratToAttack = null;
            int bestBratHealth = Integer.MAX_VALUE;
            MotionPlan bestBratMotionPlan = null;
            for(RobotInfo info : brat.nearbyEnemies) {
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
                Util.addToIndicatorString("Attack Mode: " + bestBratToAttack);
                System.out.println("Attack Mode: " + bestBratToAttack);
                bestBratMotionPlan.executePlan(rc);
                if(rc.canAttack(bestBratToAttack)) {
                    rc.attack(bestBratToAttack);
                } else {
                    Util.logError("HOW CAN I NOT ATTACK TF??");
                }
            }
        }

        // If enemies are visible but all are still "far" (>=3 moves), we still need to take space
        // when the situation is favorable (otherwise we standoff and lose mines / initiative).
        // Only do this if we have NOT used our action yet (no attack/throw/ratnap/trap this round).
        if (brat.enemies > 0 && rc.isActionReady() && rc.isMovementReady()) {
            if (tryApproachDistantEnemy(cs)) {
                return true;
            }
        }

        if (rc.isActionReady() && brat.cats > 0) {
            // nearbyRobots = rc.senseNearbyRobots(rc.getType().getVisionRadiusSquared(), Team.NEUTRAL);
            MapLocation bestCatToAttack = null;
            int bestCatHealth = Integer.MAX_VALUE;
            for(RobotInfo info : brat.nearbyCats) {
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

    /**
     * Close distance to the nearest enemy when all enemies are still >= 3 moves away.
     * This prevents the "do nothing" bug where we only act when enemies are within 2 moves.
     *
     * We only step in when:
     *  - we have credible nearby support (vision + STATUS squeaks), OR
     *  - this is likely a mine fight (CONTACT mine hint), and support isn't terrible.
     *
     * We also avoid pushing when carrying a lot of raw cheese unless we have strong backup.
     */
    private boolean tryApproachDistantEnemy(CombatSqueaking cs) throws GameActionException {
        // Pick closest enemy (prefer BABY_RAT) by move distance.
        MapLocation target = null;
        int bestMoves = Integer.MAX_VALUE;
        boolean targetIsKing = false;

        for (RobotInfo e : brat.nearbyEnemies) {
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

        // Credible support: visible friendlies + nearby STATUS commit pings.
        int support = brat.friendlies + 1; // include self
        if (cs != null) support += cs.committedSupportCount();
        int enemyCnt = brat.enemies;

        // Carrying cheese increases risk (dying gives enemy cheese). Be conservative.
        boolean cheeseHigh = rawCheese >= Constants.COMBAT_CHEESE_HIGH;
        boolean cheeseMed = rawCheese >= Constants.COMBAT_CHEESE_MED;

        // Decide whether to pressure-step.
        boolean strong = support >= enemyCnt;
        boolean acceptableMineFight = (mineHint >= 2) && (support + 1 >= enemyCnt);

        // If we are cheese-heavy, require strong support (or very strong mine incentive).
        if (cheeseHigh) {
            if (!(support >= enemyCnt + 1 && mineHint >= 2)) return false;
        } else if (cheeseMed) {
            if (!(strong || acceptableMineFight)) return false;
        } else {
            if (!(strong || acceptableMineFight)) return false;
        }

        // Do not step in if we are locally jammed against a wall (extra bodies are negative value).
        int freeAdj = 0;
        for (Direction d : Direction.allDirections()) {
            if (d == Direction.CENTER) continue;
            if (rc.canMove(d)) freeAdj++;
        }
        if (!targetIsKing && freeAdj <= 1 && mineHint < 2) return false;

        Direction desired = brat.myLoc.directionTo(target);
        if (desired == null || desired == Direction.CENTER) return false;

        // Prefer moves that reduce minMovesToReach by >= 1.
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

    private Direction choosePanicThrowDirOppositeKing() throws GameActionException {
        MapLocation king = brat.findNearestKrat(rc.getLocation()); // you already have this helper
        Direction away = king.directionTo(rc.getLocation());  // direction from king to me (i.e., away)
        if (away == null || away == Direction.CENTER) away = rc.getDirection();

        // Try directions closest to "away" first
        Direction[] prefs = Util.closeDirections(away); // assumes returns array like [away, slight left/right, ...]
        for (Direction d : prefs) {
            if (d == Direction.CENTER) continue;
            MapLocation first = rc.getLocation().add(d);
            if (rc.canSenseLocation(first) && brat.isEmptyPassable(first)) return d;
        }

        // Fallback: any direction with valid first landing tile
        for (Direction d : Direction.allDirections()) {
            if (d == Direction.CENTER) continue;
            MapLocation first = rc.getLocation().add(d);
            if (rc.canSenseLocation(first) && brat.isEmptyPassable(first)) return d;
        }
        return null;
    }


    public boolean tryThrowCarriedRat() throws GameActionException {
        // Only do anything if we are carrying a rat
        
        if (rc.getCarrying() == null) return false;
        
        // If we are NOT action ready, we can't throw anyway. But we *can* turn to line up future throw.
        // Your engine: turning is separate from throwing and consumes the turn's "movement readiness" usually.
        // We'll only turn if movementReady; throwing requires actionReady.
        boolean actionReady = rc.isActionReady();
        boolean moveReady = rc.isMovementReady();

        int heldRounds = (ratnapStart >= 0) ? (rc.getRoundNum() - ratnapStart) : 0;
        Util.addToIndicatorString("throwing rat");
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
        
        // 3) Panic rule: if held > 7 rounds, throw "somewhere" away from our king rat.
        //    Prefer a direction that is as close as possible to opposite-from-king AND has a valid landing lane.
        if (heldRounds >= 9 && actionReady && rc.canThrowRat()) {
            Direction panicDir = choosePanicThrowDirOppositeKing();
            if (panicDir != null) {
                // If not facing, we cannot both turn+throw in same round (per your constraint).
                // So: if facing already, throw now. Else: turn now, plan to evaluate/throw next round.
                if (rc.getDirection() == panicDir) {
                    rc.throwRat();
                    ratnapStart = -1;
                    return true;
                } else if (moveReady && rc.canTurn(panicDir)) {
                    rc.turn(panicDir);
                    plannedThrowDir = panicDir; // next round, we’ll just throw (even if not “useful”)
                    // mark a special behavior: next round if plannedThrowDir came from panic, you might throw anyway.
                    // simplest: we’ll allow plannedThrowDir to throw if heldRounds still > 7 even if not useful.
                    return true;
                }
            }
        }

        return false;
    }
    private boolean wouldThrowHitUseful(Direction dir) throws GameActionException {
        MapLocation start = rc.getLocation();
        MapLocation first = start.add(dir);

        // must have at least 1 empty passable non-occupied tile in front
        if (!brat.isEmptyPassable(first)) return false;

        // simulate up to 8 tiles along the ray (2 tiles per turn * 4 turns)
        MapLocation cur = start;
        for (int step = 1; step <= 8; step++) {
            cur = cur.add(dir);

            // If out of sense range, we can't be sure; stop early (conservative).
            if (rc.canSenseLocation(cur)){
            // If there's a robot there, it's an obstacle => would hit.
                RobotInfo ri = rc.senseRobotAtLocation(cur);
                if (ri != null) {
                    // hitting a cat is great; hitting an enemy baby rat is good; hitting friendly is bad.
                    if (ri.getTeam() == Team.NEUTRAL && ri.getType() == UnitType.CAT) return true;
                    if (ri.getTeam() == brat.oppTeam && ri.getType() == UnitType.BABY_RAT) return true;
                    if (ri.getTeam() == brat.oppTeam && ri.getType() == UnitType.RAT_KING) return true; // if allowed/wanted
                    return false; // don't throw into friendlies/other junk
                }

                // If tile is impassable, that's a wall/obstacle => would hit.
                // If tile has dirt (impassable) and you want to clear it, that's useful.
                MapInfo mi = rc.senseMapInfo(cur);
                if (!mi.isPassable()) {
                    // useful if it is dirt or a wall (both stop travel). Adjust if you can distinguish.
                    // If you can distinguish dirt vs wall:
                    // if (mi.hasDirt()) return true;
                    return true;
                }
            }
            if(rc.onTheMap(cur) && brat.localMapInfos[Util.getMapLocationAsInt(cur)] != null && brat.localMapInfos[Util.getMapLocationAsInt(cur)].mapInfo != null && !brat.localMapInfos[Util.getMapLocationAsInt(cur)].mapInfo.isPassable()){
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
        // IMPORTANT: In many Battlecode engines, turning consumes movement readiness.
        // So we gate on rc.isMovementReady() for both turning/moving.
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

        // Prefer turning first to reveal the adjacent attacker in your 90° cone
        // If your API has rc.canTurn(dir), use it. If not, just call rc.turn(dir).
        if(rc.canTurn(targetFacing)){
            rc.turn(targetFacing);
            evadeScanStep = (evadeScanStep + 1) % 3;
        } 
        // After turning, if we now see the enemy baby rat, don’t move — let attackLogic handle next.
        if (canSeeAnyEnemyBabyRatNow()) return true;

        // If still unseen, break adjacency + orbit:
        // sidestep relative to facing (tight circle)
        Direction side = evadeClockwise ? targetFacing.rotateRight() : targetFacing.rotateLeft();
        if (rc.canMove(side)) {
            moveAndNote(side);
            brat.myLoc = rc.getLocation();
            return true;
        }

        // fallback: back or any legal move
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
            
            brat.mode = Mode.RUN_AWAY_FROM_CAT;
            brat.last_seen_cat = 0;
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
}
