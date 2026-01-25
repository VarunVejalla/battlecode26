package rat_follow_throw;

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

    // --- follow thrown rat state ---
    MapLocation followThrownRatLoc = null;
    int followThrownRatUntilRound = -1;


    private enum HitKind { NONE, ROBOT, WALL, DIRT, UNKNOWN_IMPASSABLE }

    private static class ThrowEval {
        final boolean useful;
        final HitKind hitKind;
        final int hitStep;              // 1..8, -1 if none
        final MapLocation landingLoc;   // last empty passable tile before hit (best follow target)
        ThrowEval(boolean useful, HitKind hitKind, int hitStep, MapLocation landingLoc) {
            this.useful = useful;
            this.hitKind = hitKind;
            this.hitStep = hitStep;
            this.landingLoc = landingLoc;
        }
    }


    Brat brat;
    public CombatController(Brat brat) {
        this.rc = brat.rc;
        this.brat = brat;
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
            rc.move(bestMove);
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


    public boolean attackLogic() throws GameActionException {
        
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
        int bestBratHealth = Integer.MAX_VALUE;
        int worstBratHealth = 0;
        MapLocation bestBratToRatnap = null;
        RatnapPlan bestPlan = null;
        int enemyX = 0;
        int enemyY = 0;

        for(RobotInfo info : brat.nearbyEnemies) {
            if (info == null) {
                break;
            } else {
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
                    if(info.getHealth() < bestBratHealth && Util.minMovesToReach(rc.getLocation(), info.getLocation()) <= 2){
                        bestBratHealth = info.getHealth();
                        bestBratToAttack = info.getLocation();
                    }
                    // if(checkPossibleRatNap(info)){
                    //     if(info.getHealth() > worstBratHealth) {
                    //         worstBratHealth = info.getHealth();
                    //         bestBratToRatnap = info.getLocation();
                    //     }
                    // }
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
        }

        if (bestBratToRatnap != null) {
            rc.move(bestPlan.moveDir);
            rc.turn(bestPlan.faceDir);
            if (rc.canCarryRat(bestBratToRatnap)) {
                rc.carryRat(bestBratToRatnap);
                ratnapStart = rc.getRoundNum();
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

        if(rc.isActionReady() && bestBratToAttack != null){
            Util.addToIndicatorString("Attack Mode: " + bestBratToAttack);
            if(rc.canAttack(bestBratToAttack)){
                rc.attack(bestBratToAttack);
                return false;
            } else {
                Util.tryMove(rc.getLocation().directionTo(bestBratToAttack));
                if(rc.canAttack(bestBratToAttack)){
                    rc.attack(bestBratToAttack);
                }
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
    public boolean followThrownRatLogic() throws GameActionException {
        if (followThrownRatLoc == null) return false;

        int now = rc.getRoundNum();
        if (followThrownRatUntilRound >= 0 && now > followThrownRatUntilRound) {
            followThrownRatLoc = null;
            followThrownRatUntilRound = -1;
            if (brat.mode == Mode.FOLLOW_THROWN_RAT) brat.mode = Mode.EXPLORING;
            return false;
        }

        // If we can see an enemy baby rat near the landing spot, try to ratnap it
        if (rc.isActionReady()) {
            if (rc.canSenseLocation(followThrownRatLoc)) {
                RobotInfo ri = rc.senseRobotAtLocation(followThrownRatLoc);
                if (ri != null && ri.getTeam() == brat.oppTeam && ri.getType() == UnitType.BABY_RAT) {
                    RatnapPlan plan = checkPossibleRatNapWithOneStepReposition(ri);
                    if (plan != null) {
                        if (plan.moveDir != Direction.CENTER && rc.isMovementReady() && rc.canMove(plan.moveDir)) {
                            rc.move(plan.moveDir);
                            brat.myLoc = rc.getLocation();
                        }
                        if (rc.canTurn(plan.faceDir)) rc.turn(plan.faceDir);
                        if (rc.canCarryRat(ri.getLocation())) {
                            rc.carryRat(ri.getLocation());
                            ratnapStart = rc.getRoundNum();
                            // stop following once we have it again
                            followThrownRatLoc = null;
                            followThrownRatUntilRound = -1;
                            return true;
                        }
                    }
                }
            }
        }

        // Otherwise, move toward the landing location
        if (rc.isMovementReady()) {
            rc.moveForward();;
            return true;
        }

        return false;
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

        final int FOLLOW_CD_THRESHOLD = 20;
        final int HOLD_MAX_ROUNDS = 10;

        // You might need to rename this depending on your API:
        int moveCd = rc.getMovementCooldownTurns(); // <-- adjust if your method name differs

        // If movement cooldown is too high, consider waiting (do NOTHING this turn)
        if (moveCd >= FOLLOW_CD_THRESHOLD) {
            int waitRoundsNeeded = (moveCd - (FOLLOW_CD_THRESHOLD - 1) + 9)/10; // rounds to get below 20

            // If waiting would NOT push us past 10 held rounds, wait in place
            if (heldRounds + waitRoundsNeeded <= HOLD_MAX_ROUNDS) {
                Util.addToIndicatorString("WAIT_FOR_MOVECD " + moveCd + " held=" + heldRounds);
                return false; // important: don't throw yet, let rest of bot run
            }

            // Otherwise: throw now, but DO NOT follow
            Util.addToIndicatorString("NO_WAIT_THROW_NOW held=" + heldRounds + " moveCd=" + moveCd);
        }

        boolean allowFollow =
            (moveCd < FOLLOW_CD_THRESHOLD) &&
            (heldRounds < HOLD_MAX_ROUNDS); // if held too long, don't follow
        if(actionReady){
            Direction[] candidates = Direction.values();
            for(Direction candDirection: candidates){

                if(rc.getDirection() == candDirection || rc.canTurn(candDirection)){
                    ThrowEval ev = evalThrow(candDirection);
                    if (!ev.useful) continue;

                    if (rc.getDirection() != candDirection) rc.turn(candDirection);
                    faceAndThrow(candDirection);

                    // ONLY follow if hit was wall or dirt AND it was 2/3/4 tiles away AND following is allowed
                    boolean hitWallOrDirt = (ev.hitKind == HitKind.WALL || ev.hitKind == HitKind.DIRT);
                    boolean closeEnough = (ev.hitStep >= 2 && ev.hitStep <= 4);

                    if (allowFollow && hitWallOrDirt && closeEnough && ev.landingLoc != null) {
                        followThrownRatLoc = ev.landingLoc;
                        followThrownRatUntilRound = rc.getRoundNum() + 6; // tune
                        brat.mode = Mode.FOLLOW_THROWN_RAT;
                        Util.addToIndicatorString("FOLLOW " + ev.hitKind + " step=" + ev.hitStep);
                    }

                    ratnapStart = -1;
                    return true;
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
    

    private ThrowEval evalThrow(Direction dir) throws GameActionException {
        MapLocation start = rc.getLocation();
        MapLocation first = start.add(dir);

        // must have at least 1 empty passable non-occupied tile in front
        if (!brat.isEmptyPassable(first)) {
            return new ThrowEval(false, HitKind.NONE, -1, null);
        }

        MapLocation prev = start;   // last good tile
        MapLocation cur = start;

        for (int step = 1; step <= 8; step++) {
            cur = cur.add(dir);

            // Prefer real sensing when possible
            if (rc.canSenseLocation(cur)) {
                RobotInfo ri = rc.senseRobotAtLocation(cur);
                if (ri != null) {
                    // useful robots (same logic as your wouldThrowHitUseful)
                    boolean useful =
                        (ri.getTeam() == Team.NEUTRAL && ri.getType() == UnitType.CAT) ||
                        (ri.getTeam() == brat.oppTeam && ri.getType() == UnitType.BABY_RAT) ||
                        (ri.getTeam() == brat.oppTeam && ri.getType() == UnitType.RAT_KING);

                    if (!useful) return new ThrowEval(false, HitKind.ROBOT, step, prev);
                    return new ThrowEval(true, HitKind.ROBOT, step, prev);
                }

                MapInfo mi = rc.senseMapInfo(cur);
                if (!mi.isPassable()) {
                    // distinguish wall vs dirt (you already use these elsewhere)
                    if (mi.isDirt()) return new ThrowEval(true, HitKind.DIRT, step, prev);
                    if (mi.isWall()) return new ThrowEval(true, HitKind.WALL, step, prev);
                    return new ThrowEval(true, HitKind.UNKNOWN_IMPASSABLE, step, prev);
                }
            } else {
                // fallback to your cached localMapInfos when not in sense range
                if (rc.onTheMap(cur)) {
                    int idx = Util.getMapLocationAsInt(cur);
                    LocalMapInfo lmi = brat.localMapInfos[idx];
                    if (lmi != null && lmi.mapInfo != null && !lmi.mapInfo.isPassable()) {
                        // if cache supports isDirt/isWall, use it; else treat unknown
                        if (lmi.mapInfo.isDirt()) return new ThrowEval(true, HitKind.DIRT, step, prev);
                        if (lmi.mapInfo.isWall()) return new ThrowEval(true, HitKind.WALL, step, prev);
                        return new ThrowEval(true, HitKind.UNKNOWN_IMPASSABLE, step, prev);
                    }
                }
            }

            // no hit; update prev to this free tile
            prev = cur;
        }

        return new ThrowEval(false, HitKind.NONE, -1, null);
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
}
