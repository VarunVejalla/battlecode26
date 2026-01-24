package dirt_trapping_squeak_gpt14;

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

    // Post-mine trap placement throttling (per Brat).
    int lastPostMineTrapRound = -9999;
    int lastPostMineTrapSector = -1;

    Brat brat;
    public CombatController(Brat brat) {
        this.rc = brat.rc;
        this.brat = brat;
    }

    /**
     * Cheap proxy for "could I get hit soon?".
     * BABY_RAT attacks are adjacent; we treat enemies within a small radius as imminent melee danger.
     */
    public boolean isMeleeDangerSoon() {
        for (int i = 0; i < brat.enemies; i++) {
            RobotInfo e = brat.nearbyEnemies[i];
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;
            int d = brat.myLoc.distanceSquaredTo(e.getLocation());
            if (d <= Constants.COMBAT_MELEE_DANGER_DIST_SQ) return true;
        }
        return false;
    }

public boolean isEconomyReticent() {
    // Units carrying meaningful cheese (or depositors) should avoid initiating fights.
    // This is separate from self-defense (adjacent threats), which is handled elsewhere.
    if (brat.mode == Mode.DEPOSITING) return true;
    int c = rc.getRawCheese();
    return c >= Constants.COMBAT_ECON_RETICENT_CHEESE;
}

public boolean isEconomyPanic() {
    if (brat.mode == Mode.DEPOSITING) return true;
    int c = rc.getRawCheese();
    return c >= Constants.COMBAT_ECON_PANIC_CHEESE || c >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT;
}

    public CombatSqueaking cs() { return brat.combatSqueaking; }

    // public boolean moveAndNote(Direction d) throws GameActionException {
    //     if (d == null) return false;
    //     if (rc.canMove(d)) {
    //         rc.move(d);
    //         CombatSqueaking cs = cs();
    //         if (cs != null) cs.noteMoved(d);
    //         return true;
    //     }
    //     return false;
    // }
    
    public boolean strafeBackIfThreatAdjacent() throws GameActionException {
        if (!rc.isMovementReady()) return false;

        // Find adjacent enemy BABY_RAT threats using already-sensed arrays (bytecode-light).
        boolean hasAdjThreat = false;
        RobotInfo closest = null;
        int bestD = Integer.MAX_VALUE;

        for (int i = 0; i < brat.enemies; i++) {
            RobotInfo e = brat.nearbyEnemies[i];
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;
            int d = brat.myLoc.distanceSquaredTo(e.getLocation());
            if (d <= 2 && d < bestD) {
                hasAdjThreat = true;
                bestD = d;
                closest = e;
            }
        }
        if (!hasAdjThreat || closest == null) return false;

        // Anchor: move generally toward friendlies / our nearest krat while still staying safe.
        MapLocation anchor = null;
        int bestFriendD = Integer.MAX_VALUE;
        for (int i = 0; i < brat.friendlies; i++) {
            RobotInfo f = brat.nearbyFriendlies[i];
            if (f == null) break;
            if (f.getID() == rc.getID()) continue;
            if (f.getType() != UnitType.BABY_RAT && f.getType() != UnitType.RAT_KING) continue;
            int d = brat.myLoc.distanceSquaredTo(f.getLocation());
            if (d < bestFriendD) { bestFriendD = d; anchor = f.getLocation(); }
        }
        if (anchor == null) {
            anchor = brat.getCachedNearestKrat();
        }

        // Evaluate moves: primary constraint is "do not be in attack range next turn"
        // (i.e., avoid adjacency to any enemy BABY_RAT after moving).
        Direction bestMove = null;
        int bestScore = Integer.MAX_VALUE;

        for (Direction d : Direction.allDirections()) {
            if (!rc.canMove(d)) continue;
            MapLocation n = brat.myLoc.add(d);

            // Safety: avoid being adjacent to any enemy baby rat after moving.
            boolean safe = true;
            int nearestEnemyAfter = Integer.MAX_VALUE;
            for (int i = 0; i < brat.enemies; i++) {
                RobotInfo e = brat.nearbyEnemies[i];
                if (e == null) break;
                if (e.getType() != UnitType.BABY_RAT) continue;
                int nd = n.distanceSquaredTo(e.getLocation());
                if (nd <= 2) { safe = false; break; }
                if (nd < nearestEnemyAfter) nearestEnemyAfter = nd;
            }
            if (!safe) continue;

            // Score: (1) prefer closer to anchor, (2) prefer farther from nearest enemy.
            int anchorDist = (anchor == null) ? 0 : Util.minMovesToReach(n, anchor);
            int score = Constants.COMBAT_STRAFE_ANCHOR_WEIGHT * anchorDist - nearestEnemyAfter;

            if (score < bestScore) {
                bestScore = score;
                bestMove = d;
            }
        }

        if (bestMove != null) {
            rc.move(bestMove);
            brat.myLoc = rc.getLocation();
            Util.addToIndicatorString("STRAFE_BACK_ANCHOR");
            return true;
        }

        // Fallback: any move that increases distance from the closest threat
        int cur = brat.myLoc.distanceSquaredTo(closest.getLocation());
        bestMove = null;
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
            Util.addToIndicatorString("STRAFE_BACK_FALLBACK");
            return true;
        }

        return false;
    }

    /**
     * Used in MINING/DEPOSITING: if enemies are nearby, take one cautious step that
     * (a) avoids immediate adjacency to enemy baby rats, and (b) trends toward friendlies/krat.
     */
    public boolean economyCautiousStep() throws GameActionException {
        if (!rc.isMovementReady()) return false;

        // Find closest enemy baby rat.
        RobotInfo closestEnemy = null;
        int closestD = Integer.MAX_VALUE;
        for (int i = 0; i < brat.enemies; i++) {
            RobotInfo e = brat.nearbyEnemies[i];
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;
            int d = brat.myLoc.distanceSquaredTo(e.getLocation());
            if (d < closestD) { closestD = d; closestEnemy = e; }
        }
        if (closestEnemy == null) return false;

        // Anchor: nearest friendly rat/krat.
        MapLocation anchor = null;
        int bestFriendD = Integer.MAX_VALUE;
        for (int i = 0; i < brat.friendlies; i++) {
            RobotInfo f = brat.nearbyFriendlies[i];
            if (f == null) break;
            if (f.getID() == rc.getID()) continue;
            if (f.getType() != UnitType.BABY_RAT && f.getType() != UnitType.RAT_KING) continue;
            int d = brat.myLoc.distanceSquaredTo(f.getLocation());
            if (d < bestFriendD) { bestFriendD = d; anchor = f.getLocation(); }
        }
        if (anchor == null) {
            anchor = brat.getCachedNearestKrat();
        }

        Direction bestMove = null;
        int bestScore = Integer.MAX_VALUE;

        for (Direction d : Direction.allDirections()) {
            if (!rc.canMove(d)) continue;
            MapLocation n = brat.myLoc.add(d);

            // Avoid stepping into adjacency with any enemy baby rat.
            boolean safe = true;
            int nearestEnemyAfter = Integer.MAX_VALUE;
            for (int i = 0; i < brat.enemies; i++) {
                RobotInfo e = brat.nearbyEnemies[i];
                if (e == null) break;
                if (e.getType() != UnitType.BABY_RAT) continue;
                int nd = n.distanceSquaredTo(e.getLocation());
                if (nd <= 2) { safe = false; break; }
                if (nd < nearestEnemyAfter) nearestEnemyAfter = nd;
            }
            if (!safe) continue;

            int anchorDist = (anchor == null) ? 0 : Util.minMovesToReach(n, anchor);
            // Prefer closer to anchor and farther from enemy.
            int score = Constants.COMBAT_STRAFE_ANCHOR_WEIGHT * anchorDist - nearestEnemyAfter;
            if (score < bestScore) {
                bestScore = score;
                bestMove = d;
            }
        }

        if (bestMove != null) {
            rc.move(bestMove);
            brat.myLoc = rc.getLocation();
            Util.addToIndicatorString("ECON_STEP");
            return true;
        }
        return false;
    }

    // public boolean otherRatCanSenseMe(RobotInfo other) {
    //     Direction od = other.getDirection();
    //     if (od == null || od == Direction.CENTER) return true; // be conservative

    //     Direction toMe = other.getLocation().directionTo(brat.myLoc);
    //     return (toMe == od) || (toMe == od.rotateLeft()) || (toMe == od.rotateRight());
    // }

    // public boolean targetFacingAway(RobotInfo other) {
    //     return !otherRatCanSenseMe(other);
    // }

    // public boolean checkPossibleRatNap(RobotInfo other) throws GameActionException {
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

    public boolean isThrowDir8(Direction d) {
        return d != null && d != Direction.CENTER;
    }

    public boolean canDirectlyHitWithThrow(MapLocation from, Direction dir, MapLocation targetLoc)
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

    public boolean faceAndThrow(Direction desiredDir) throws GameActionException {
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

    public boolean tryThrowAtEnemyBabyRatWithOneStepReposition() throws GameActionException {
        // Need action to throw. Movement may also be needed if we do 1-step reposition.
        // Gather visible enemy BABY_RAT targets
        RobotInfo bestTarget = null;
        int bestScore = Integer.MAX_VALUE;

        // Focus-fire hint from nearby allied CONTACT squeaks (low 3 bits of enemy ID).
        int focusHash = brat.combatSqueaking.getRecentFocusHash();
        MapLocation focusAnchor = brat.combatSqueaking.getRecentFocusAnchor();

        for (int i = 0; i < brat.enemies; i++) {
            RobotInfo e = brat.nearbyEnemies[i];
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;

            int dist = brat.myLoc.distanceSquaredTo(e.getLocation());
            int score = dist;

            // If there is a focus hint, strongly prefer matching enemies (prevents split 1v1s).
            if (focusHash >= 0) {
                if ((e.getID() & 7) == (focusHash & 7)) {
                    score -= Constants.COMBAT_FOCUS_MATCH_BONUS;
                } else {
                    score += Constants.COMBAT_FOCUS_NONMATCH_PENALTY;
                }
                // If we have an anchor (sender location), slightly prefer enemies closer to that anchor.
                if (focusAnchor != null) {
                    score += focusAnchor.distanceSquaredTo(e.getLocation()) / 4;
                }
            }

            // Tie-break by lower HP.
            score = score * 10 + e.getHealth();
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
        rc.move(bestMove);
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
        // Base affordability gate.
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
    
    /**
     * Returns true if there is an enemy BABY_RAT adjacent (including diagonals).
     * In this state, turning away is extremely dangerous due to ratnap risk.
     * We conservatively assume any adjacent enemy baby rat is a ratnap threat.
     */
    public boolean hasAdjacentRatnapThreat() {
        for (RobotInfo info : brat.nearbyEnemies) {
            if (info == null) break;
            if (info.getType() == UnitType.BABY_RAT) {
                if (brat.myLoc.distanceSquaredTo(info.getLocation()) <= Constants.COMBAT_FACE_LOCK_DIST_SQ) {
                    return true;
                }
            }
        }
        return false;
    }

public boolean attackLogic() throws GameActionException {

        // If we are in a losing fight without meaningful support, give ground
        // while still facing enemies (conservative, avoids deep retreats).
        if (brat.combatSqueaking != null && brat.combatSqueaking.shouldStrafeBack()) {
            if (strafeBackIfThreatAdjacent()) return true;
        }
        
        // If an ally CONTACT indicates an adjacent threat we cannot currently see,
        // re-orient toward it and try to attack. This prevents split-focus in tight melee.
        if (brat.combatSqueaking != null && rc.isActionReady() && !hasAdjacentRatnapThreat()) {
            MapLocation pred = brat.combatSqueaking.getPredictedFocusEnemyLocation();
            if (pred != null && brat.myLoc.distanceSquaredTo(pred) <= 2) {
                Direction face = brat.myLoc.directionTo(pred);
                if (face != null && face != Direction.CENTER && rc.canTurn(face)) {
                    rc.turn(face);
                }
                if (rc.canAttack(pred)) {
                    rc.attack(pred);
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
        MapLocation bestBratToAttack = null;
        int bestBratScore = Integer.MAX_VALUE;

        // In adjacent-only combat, chasing enemies 2+ moves away is often inferior to
        // taking space (especially if we have backup via squeaks). Keep a fallback
        // far target for cases where nothing is closer.
        MapLocation bestFarBratToAttack = null;
        int bestFarBratScore = Integer.MAX_VALUE;
        int worstBratHealth = 0;
        MapLocation bestBratToRatnap = null;
        RatnapPlan bestPlan = null;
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
                if (Util.minMovesToReach(rc.getLocation(), info.getLocation()) <= 2) {
                    int moves = Util.minMovesToReach(rc.getLocation(), info.getLocation());
                    int score = info.getHealth();
                    // Adjacent-only attacks -> strongly prefer targets we can reach in <= 1 move.
                    score += 5 * moves;
                    // Strongly prefer the CONTACT focus hash when present.
                    if (brat.combatSqueaking != null && brat.combatSqueaking.getRecentFocusHash() >= 0) {
                        int fh = brat.combatSqueaking.getRecentFocusHash() & 7;
                        if ( (info.getID() & 7) == fh) score -= Constants.COMBAT_FOCUS_MATCH_BONUS;
                        else score += Constants.COMBAT_FOCUS_NONMATCH_PENALTY;
                    }
                    // Separate near vs far targets.
                    if (moves <= Constants.COMBAT_MAX_TARGET_MOVES_TO_CHASE) {
                        if (score < bestBratScore) {
                            bestBratScore = score;
                            bestBratToAttack = info.getLocation();
                        }
                    } else {
                        // Far targets are only used when nothing closer exists.
                        if (score < bestFarBratScore) {
                            bestFarBratScore = score;
                            bestFarBratToAttack = info.getLocation();
                        }
                    }
                }
                // see if we can move and turn to ratnap another rat
                RatnapPlan ratnapPlan = checkPossibleRatNapWithOneStepReposition(info);
                if(ratnapPlan != null){
                    if(info.getHealth() > worstBratHealth){
                        worstBratHealth = info.getHealth();
                        bestBratToRatnap = info.getLocation();
                        bestPlan = ratnapPlan;
                    }
                }
            }
        }

        if (bestBratToRatnap != null) {
            if (rc.isMovementReady()) {
                rc.move(bestPlan.moveDir);
            }
            if (rc.isTurningReady()) {
                rc.turn(bestPlan.faceDir);
            }
            
            if (rc.canCarryRat(bestBratToRatnap)) {
                rc.carryRat(bestBratToRatnap);
                ratnapStart = rc.getRoundNum();
                return true;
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

        // If we found no near target, keep a far fallback for rare cases.
        if (bestBratToAttack == null) {
            bestBratToAttack = bestFarBratToAttack;
        }

        if(rc.isActionReady() && bestBratToAttack != null){
            Util.addToIndicatorString("Attack Mode: " + bestBratToAttack);
            if(rc.canAttack(bestBratToAttack)){
    rc.attack(bestBratToAttack);

    // If we're carrying cheese / depositing, avoid getting stuck adjacent and ratnapped after trading.
    // Attempt a single safe kite step after attacking if threats remain.
    if (Constants.COMBAT_ECON_KITE_AFTER_ATTACK && rc.isMovementReady()
            && (isEconomyReticent() || isEconomyPanic())
            && hasAdjacentRatnapThreat()) {
        // Prefer the existing strafe primitive which avoids immediate hits and trends toward allies/krat.
        strafeBackIfThreatAdjacent();
    }
    return false;
} else {
                // Micro is local (adjacent attacks). Default behavior should be to take space
                // when we have backup, and only hold in genuinely dangerous melee losing states.
                boolean pushed = false;
                if (brat.combatSqueaking != null) {
                    int need = brat.combatSqueaking.getNeedHelp();
                    boolean meleeDanger = brat.combat.isMeleeDangerSoon();

                    // Push only when contextual gating says so.
                    boolean econReticent = isEconomyReticent();
boolean econPanic = isEconomyPanic();

int distSq = rc.getLocation().distanceSquaredTo(bestBratToAttack);

// Push only when contextual gating says so AND we are not cheese-reticent.
if (!econReticent && brat.combatSqueaking.shouldPushForward()) {
    Util.tryMove(rc.getLocation().directionTo(bestBratToAttack));
    pushed = true;
} else {
    // Without a push signal, do NOT "auto-advance" into distant fights.
    // Adjacent-only combat: advancing from 3-4 tiles away without support often causes suicide charges.
    // Allow small approach only when we are not heavily losing and the target is very close.
    int maxAdvanceMoves = econPanic ? 0 : (econReticent ? Constants.COMBAT_ECON_MAX_ADVANCE_MOVES : 1);

    // Approximate "moves" by distance^2 buckets (cheap).
    boolean targetVeryClose = (distSq <= 2);      // adjacent-ish
    boolean targetClose = (distSq <= 5);          // within ~1 move
    boolean allowAdvance = false;

    if (maxAdvanceMoves <= 0) {
        allowAdvance = false;
    } else if (targetVeryClose) {
        // If they are already adjacent/diagonal, stepping is micro and often necessary.
        allowAdvance = true;
    } else if (targetClose) {
        // Only approach a close target if we're not in a clearly losing state.
        allowAdvance = (need <= 3);
    } else {
        // Do not advance toward far targets unless we have a real push signal (handled above).
        allowAdvance = false;
    }

    if (allowAdvance && (!meleeDanger || need <= 3)) {
        Util.tryMove(rc.getLocation().directionTo(bestBratToAttack));
        pushed = true;
    }
}} else {
                    // No squeak model: default conservative pressure only if not in melee danger.
                    if (!brat.combat.isMeleeDangerSoon()) {
                        Util.tryMove(rc.getLocation().directionTo(bestBratToAttack));
                        pushed = true;
                    }
                }
                if(rc.canAttack(bestBratToAttack)){
                    rc.attack(bestBratToAttack);
                }
                return true;
            }
        }

        // If we cannot currently attack and no reasonable near target exists, still avoid "holding"
        // when we have backup: take space toward the fight so that we can establish adjacency
        // on future turns. This is especially important with small vision + adjacent attacks.
        if (brat.enemies > 0 && rc.isMovementReady() && (bestBratToAttack == null || !rc.isActionReady())) {
            if (brat.combatSqueaking != null && brat.combatSqueaking.shouldPushForward()) {
                Direction d = null;
                MapLocation anchor = brat.combatSqueaking.getRecentFocusAnchor();
                if (anchor != null) {
                    d = rc.getLocation().directionTo(anchor);
                } else if (brat.enemies > 0) {
                    // Use centroid direction (computed above) as a cheap push heuristic.
                    int cx = enemyX / brat.enemies;
                    int cy = enemyY / brat.enemies;
                    d = rc.getLocation().directionTo(new MapLocation(cx, cy));
                }
                if (d != null && d != Direction.CENTER) {
                    Util.tryMove(d);
                }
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

     public Direction choosePanicThrowDirOppositeKing() throws GameActionException {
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

// If there is an adjacent enemy that can ratnap us, do not turn away to line up throws.
// We may still throw if already facing a good direction, but we avoid risky turns.
boolean faceLocked = hasAdjacentRatnapThreat();

        int heldRounds = (ratnapStart >= 0) ? (rc.getRoundNum() - ratnapStart) : 0;
        Util.addToIndicatorString("throwing rat");
        if(actionReady){
            Direction[] candidates = Direction.values();
            for(Direction candDirection: candidates){

                if(rc.getDirection() == candDirection || rc.canTurn(candDirection)){
                    if(wouldThrowHitUseful(candDirection)){
                        if(rc.getDirection() != candDirection) { if(!faceLocked) rc.turn(candDirection); else continue; }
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
                } else if (!faceLocked && moveReady && rc.canTurn(panicDir)) {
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
    public boolean wouldThrowHitUseful(Direction dir) throws GameActionException {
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

    public boolean canSeeAnyEnemyBabyRatNow() throws GameActionException {
        RobotInfo[] rs = rc.senseNearbyRobots();
        for (RobotInfo r : rs) {
            if (r.getType() == UnitType.BABY_RAT && r.getTeam() != rc.getTeam()) {
                return true;
            }
        }
        return false;
    }

    public boolean doEvadeScanThenOrbit() throws GameActionException {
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
            rc.move(side);
            brat.myLoc = rc.getLocation();
            return true;
        }

        // fallback: back or any legal move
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

/**
 * Low-frequency trap placement after we secure a mine to retain control when units rotate away.
 * Intended to be called by the active miner (standing on/near mine center) when mine was contested recently.
 */
public boolean tryPlacePostMineTrap(MapLocation mineCenter, int mineSector, int enemyDirCode) throws GameActionException {
    int now = rc.getRoundNum();
    if (now - lastPostMineTrapRound < Constants.POST_MINE_TRAP_COOLDOWN) return false;
    if (lastPostMineTrapSector == mineSector && now - lastPostMineTrapRound < Constants.POST_MINE_TRAP_COOLDOWN * 2) return false;

    // Affordability gate.
    if (rc.getAllCheese() < Constants.POST_MINE_TRAP_MIN_ALL_CHEESE) return false;

    // Only place when standing near the mine (avoid remote trap spam).
    if (brat.myLoc.distanceSquaredTo(mineCenter) > Constants.COMBAT_MINING_ACTIVE_RADIUS_SQ) return false;

    // Prefer building one tile outward in the direction enemies last came from.
    Direction primary = Util.intToDirection(enemyDirCode);
    Direction[] dirs = Util.closeDirections(primary);

    for (Direction d : dirs) {
        if (d == Direction.CENTER) continue;
        MapLocation t = mineCenter.add(d);
        // Avoid blocking the mine center ring excessively: only place on passable.
        if (!rc.onTheMap(t)) continue;
        if (!rc.canSenseLocation(t)) {
            continue;
        }
        MapInfo mi = rc.senseMapInfo(t);
        if (!mi.isPassable()) continue;
        if (rc.canPlaceRatTrap(t)) {
            rc.placeRatTrap(t);
            lastPostMineTrapRound = now;
            lastPostMineTrapSector = mineSector;
            return true;
        }
    }
    return false;
}
}
