package explore1_trapping;

import battlecode.common.*;

enum Mode {
    EXPLORING,
    MINING,
    ATTACKING_CAT,
    ATTACKING_RAT,
    DEPOSITING,
    RETURNING_WITH_INFO,
    RUN_AWAY_FROM_CAT,
    WAITING_FOR_ASSIGNMENT
}

enum Carrying {
    NONE,
    FRIENDLY, // if we ever decide to pick up our own rats lol
    ENEMY
}

enum LocationType {
    EXPLORE,
    CHEESE_MINE,
    FRIENDLY_KRAT
}

public class Brat extends Robot {

    // MapLocation[] targetLocations;

    MapLocation targetLocation;
    LocationType targetLocationType;
    Mode mode;
    int lastRequestSentRound;

    MapLocation[] targetLocations = new MapLocation[10];
    LocationType[] targetLocTypes = new LocationType[10];

    int targetPointer = 0;

    MapLocation targetCheeseMine = null;
    MapLocation closestCheese;
    
    int last_seen_cat; // the number of rounds it has been since the last cat has been seen (default: -1)
    MapLocation last_seen_cat_Location;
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

    boolean friendlyKratNearby;
    boolean enemyKratNearby;

    int[] ignoringCheeseMines; // round that we decided to ignore that cheese mine on
    ArrayList newSectorInfos;

    RobotInfo[] nearbyRobots;
    RobotInfo[] nearbyFriendlies = new RobotInfo[23]; // 22 is maximum number of sensed infos
    RobotInfo[] nearbyEnemies = new RobotInfo[23];
    RobotInfo[] nearbyCats = new RobotInfo[23];

    int friendlies, enemies, cats;

    MapLocation bestCheese;

    int[] lastRoundDirectionSeen = new int[9];

    // --- Exploration / patrol planner state (local, bytecode-light) ---
    // Commitment prevents thrash; adjustment cooldown prevents repeated re-targeting
    // on the same visible-friendly conflict.
    int exploreCommitUntilRound = 0;
    int lastExploreAdjustRound = -9999;

    // Simple mine-patrol detour support.
    boolean detouringToMine = false;
    int detourMineSector = -1;
    MapLocation resumeExploreTarget = null;
    int resumeExploreSector = -1;

    // Small local cache: last time *this* Brat had a mine center in vision.
    // (We do not attempt a global per-mine timestamp table to stay bytecode-cheap.)
    static final int LOCAL_MINE_CACHE = 8;
    int[] localMineSectors = new int[LOCAL_MINE_CACHE];
    int[] localMineLastCheckedRound = new int[LOCAL_MINE_CACHE];

    // 550 bytecode.
    public Brat(RobotController rc) throws GameActionException {
        super(rc);
        // mode = Mode.EXPLORING;
        mode = Mode.WAITING_FOR_ASSIGNMENT;
        ignoringCheeseMines = new int[numSectors]; // 500 bytecode.
        newSectorInfos = new ArrayList(10); // 50 bytecode.
        lastRequestSentRound = rc.getRoundNum();

        // Init local mine check cache.
        for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
            localMineSectors[i] = -1;
            localMineLastCheckedRound[i] = -9999;
        }
    }

    // if it has been 10 rounds since you have last seen a cat, 
    public void run_away_from_cat() throws GameActionException{   
        Util.addToIndicatorString("hi my boi chicken");     
        // TODO: should this block be here?
        if(last_seen_cat_Location == null){
            mode = Mode.EXPLORING;
        }   
        else if(last_seen_cat <= Constants.TIME_RUNNING_AWAY_FROM_CATS && last_seen_cat >= 0){ 
            // move away in opposite direction of the cat 
            // System.out.println(last_seen_cat_Location);
            this.nav.moveAwayFrom(last_seen_cat_Location);
            last_seen_cat += 1;
        }
        else if(last_seen_cat > Constants.TIME_RUNNING_AWAY_FROM_CATS){
            last_seen_cat = -1;
            mode = Mode.EXPLORING;
        }
    }


    // If queryLocation is a krat, returns it, otherwise finds nearest krat.
    public MapLocation findNearestKrat(MapLocation queryLocation) throws GameActionException {
        int minDist = 61;
        MapLocation bestLoc = null;
        for (int i = 0; i < Constants.MAX_POSSIBLE_KRATS; i++) {
            AllyKratInfo kratInfo = sharedComms.getAllyKratLoc(i);
            if (kratInfo == null) continue;
            if(kratInfo.location.equals(queryLocation)) return kratInfo.location;
            int dist = Util.minMovesToReach(rc.getLocation(), kratInfo.location);
            if (dist < minDist) {
                minDist = dist;
                bestLoc = kratInfo.location;
            }
        }
        if (bestLoc == null) rc.resign(); //shouldn't happen
        return bestLoc;
    }

    // Update this to only test new info.
    // Uses 3k bytecode on spawn round, ~1k bytecode on average.
    public void testSymmetries(MapInfo[] nearLocInfos, boolean[] newInfos) {
        // System.out.print("Bytecode before testing: " + Clock.getBytecodesLeft());
        int feature, symFeature;
        MapLocation loc, symLoc;
        SymmetryType sym;
        LocalMapInfo symMapInfo;
        for (int j = 0; j < nearLocInfos.length; j++) { //3*22*
            if (!newInfos[j]) continue;

            loc = nearLocInfos[j].getMapLocation();
            int mapIdx = Util.getMapLocationAsInt(loc);
            feature = localMapInfos[mapIdx].symInfo;

            for (int i = 0; i < possibleSymmetries.length; i++) {
                sym = possibleSymmetries[i];
                if (sym == null) continue;

                symLoc = Util.applySymmetry(loc, sym);
                symMapInfo = localMapInfos[Util.getMapLocationAsInt(symLoc)];
                if(symMapInfo == null) {
                    continue;
                }
                symFeature = symMapInfo.symInfo;

                if (symFeature != -1 && feature != symFeature) {
                    // System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                    possibleSymmetries[i] = null;
                    mode = Mode.RETURNING_WITH_INFO;
                    break;
                }
            }
        }
        // System.out.print("Bytecode after testing: " + Clock.getBytecodesLeft());
    }

    private boolean strafeBackIfThreatAdjacent() throws GameActionException {
        if (!rc.isMovementReady()) return false;

        RobotInfo closest = null;
        int bestD = Integer.MAX_VALUE;

        // Only care about enemy BABY_RAT adjacent (distanceSquared <= 2 in BC grids)
        for (RobotInfo e : nearbyEnemies) {
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;

            int d = myLoc.distanceSquaredTo(e.getLocation());
            if (d <= 2 && d < bestD) {
                bestD = d;
                closest = e;
            }
        }

        if (closest == null) return false;

        // "Opposite of enemy direction" (move away from enemy)
        Direction away = myLoc.directionTo(closest.getLocation()).opposite();

        // Try closest directions around "away" first (strafe-ish but still away)
        Direction[] opts = Util.closeDirections(away);
        for (Direction d : opts) {
            if (rc.canMove(d)) {
                rc.move(d);
                Util.addToIndicatorString("STRAFE_BACK");
                return true;
            }
        }

        // Fallback: any move that increases distance from the closest threat
        int cur = myLoc.distanceSquaredTo(closest.getLocation());
        Direction bestMove = null;
        int bestNew = cur;

        for (Direction d : Direction.allDirections()) {
            if (!rc.canMove(d)) continue;
            MapLocation n = myLoc.add(d);
            int nd = n.distanceSquaredTo(closest.getLocation());
            if (nd > bestNew) {
                bestNew = nd;
                bestMove = d;
            }
        }

        if (bestMove != null) {
            rc.move(bestMove);
            Util.addToIndicatorString("STRAFE_BACK_FALLBACK");
            return true;
        }

        return false;
    }
    // TODO: Use up cheese if about to die. If attacking king, use up all of local cheese based on how many rounds we expect to survive.
    // Returns true if attacking a rat king.

    // For baby rats: treat "can sense me" as being inside their forward 90° cone (dir, left, right).
    private boolean otherRatCanSenseMe(RobotInfo other) {
        Direction od = other.getDirection();
        if (od == null || od == Direction.CENTER) return true; // be conservative

        Direction toMe = other.getLocation().directionTo(myLoc);
        return (toMe == od) || (toMe == od.rotateLeft()) || (toMe == od.rotateRight());
    }

    // True if the target is "facing away" from us (i.e., cannot sense us).
    private boolean targetFacingAway(RobotInfo other) {
        return !otherRatCanSenseMe(other);
    }

    private boolean checkPossibleRatNap(RobotInfo other) throws GameActionException {
        if (other == null) return false;
        if (other.getType() != UnitType.BABY_RAT) return false;

        // Must be adjacent (including diagonals) and visible (you have RobotInfo so it is visible)
        MapLocation loc = other.getLocation();
        if (myLoc.distanceSquaredTo(loc) > 2) return false;

        // Must be able to perform the carry action
        if (!rc.canCarryRat(loc)) return false;

        // --- eligibility criteria (ANY of these) ---
        boolean sameTeam = (other.getTeam() == myTeam);
        boolean lessHealth = other.getHealth() < rc.getHealth();
        boolean facingAway = targetFacingAway(other);

        return sameTeam || lessHealth || facingAway;
    }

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

        for (int i = 0; i < enemies; i++) {
            RobotInfo e = nearbyEnemies[i];
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;

            // Must be in vision by construction; still okay.
            int score = myLoc.distanceSquaredTo(e.getLocation());
            if (score < bestScore) {
                bestScore = score;
                bestTarget = e;
            }
        }

        if (bestTarget == null) return false;

        MapLocation targetLoc = bestTarget.getLocation();

        // 0-step attempt: can we throw right now and hit it?
        Direction dir0 = Util.dirToHit(myLoc, targetLoc);
        if (dir0 != null && canDirectlyHitWithThrow(myLoc, dir0, targetLoc)) {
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

            MapLocation newLoc = myLoc.add(moveDir);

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
        myLoc = rc.getLocation();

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

    private RobotInfo findHighestHpEnemyBabyRatInRadiusSq(int radiusSq) throws GameActionException {
        RobotInfo best = null;
        int bestHp = -1;
        int bestDist = Integer.MAX_VALUE;

        for (RobotInfo e : nearbyEnemies) {
            if (e == null) break;
            if (e.getType() != UnitType.BABY_RAT) continue;

            int d = myLoc.distanceSquaredTo(e.getLocation());
            if (d > radiusSq) continue;

            int hp = e.getHealth();
            if (hp > bestHp || (hp == bestHp && d < bestDist)) {
                bestHp = hp;
                bestDist = d;
                best = e;
            }
        }
        return best;
    }

    private MapLocation pickTrapLocationNearTarget(MapLocation tLoc) throws GameActionException {
        int d = myLoc.distanceSquaredTo(tLoc);

        // Case 1: exactly 2 away cardinal -> "square in between"
        if (d == 4) {
            Direction to = myLoc.directionTo(tLoc);
            if (to == Direction.NORTH || to == Direction.SOUTH || to == Direction.EAST || to == Direction.WEST) {
                MapLocation mid = myLoc.add(to);
                if (rc.canPlaceRatTrap(mid)) return mid;
            }
        }

        // Case 2: adjacent -> can't place on them; pick tile adjacent to me that is also within trigger range of them
        // Case 3: general -> pick adjacent-to-me tile that best "covers" them (prefer cand distSq <= 2)
        MapLocation best = null;
        int bestScore = Integer.MAX_VALUE;

        for (Direction dir : Direction.allDirections()) {
            if (dir == Direction.CENTER) continue;

            MapLocation cand = myLoc.add(dir);
            if (!rc.canPlaceRatTrap(cand)) continue;

            int candToTarget = cand.distanceSquaredTo(tLoc);

            // strong preference: cand within sqrt(2) of target => trap triggers if they step/land nearby
            int score = (candToTarget <= 2) ? candToTarget : (100 + candToTarget);

            if (score < bestScore) {
                bestScore = score;
                best = cand;
            }
        }
        return best;
    }

    private void tryPlaceTrapOnHighHPEnemyInRadius8() throws GameActionException {
        // only attempt if we have a visible enemy in radiusSq 8 (matches your earlier gating)
        // you can remove this check if trappingAllowedForAttacking already implies it.
        if (rc.senseNearbyRobots(8, oppTeam).length == 0) return;

        RobotInfo target = findHighestHpEnemyBabyRatInRadiusSq(8);
        if (target == null) return;

        MapLocation trapLoc = pickTrapLocationNearTarget(target.getLocation());
        if (trapLoc != null && rc.canPlaceRatTrap(trapLoc)) {
            rc.placeRatTrap(trapLoc);
        }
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

        int enemyX = 0;
        int enemyY = 0;
       
        for(RobotInfo info : nearbyEnemies) {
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
                    if(checkPossibleRatNap(info)){
                        if(info.getHealth() > worstBratHealth) {
                            worstBratHealth = info.getHealth();
                            bestBratToRatnap = info.getLocation();
                        }
                    }
                }
            }
        }

        myLoc = rc.getLocation();

        if (bestBratToRatnap != null) {
            if (rc.canCarryRat(bestBratToRatnap)) {
                rc.carryRat(bestBratToRatnap);
                ratnapStart = rc.getRoundNum();
                
            }
        }

         /*
            I want to place traps and then strafe back. 
         */
        if (enemies > 0 && rc.isActionReady() && trappingAllowedForAttacking()) {
            tryPlaceTrapOnHighHPEnemyInRadius8();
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
        if (rc.isActionReady() && cats > 0) {
            // nearbyRobots = rc.senseNearbyRobots(rc.getType().getVisionRadiusSquared(), Team.NEUTRAL);
            MapLocation bestCatToAttack = null;
            int bestCatHealth = Integer.MAX_VALUE;
            for(RobotInfo info : nearbyCats) {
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

    private boolean tryThrowCarriedRat() throws GameActionException {
        // Only do anything if we are carrying a rat
        
        if (rc.getCarrying() == null) return false;
        
        // If we are NOT action ready, we can't throw anyway. But we *can* turn to line up future throw.
        // Your engine: turning is separate from throwing and consumes the turn's "movement readiness" usually.
        // We'll only turn if movementReady; throwing requires actionReady.
        boolean actionReady = rc.isActionReady();
        boolean moveReady = rc.isMovementReady();

        int heldRounds = (ratnapStart >= 0) ? (rc.getRoundNum() - ratnapStart) : 0;
        Util.addToIndicatorString("throwing rat");
        //Util.addToIndicatorString(ratnapCarrying.name());
        // 1) If we turned last round and planned a direction, now we're presumably facing it.
        //    If actionReady, evaluate and throw if useful.
        if (plannedThrowDir != null) {
            Direction d = plannedThrowDir;
            plannedThrowDir = null; // clear no matter what

            if (actionReady && rc.canThrowRat() && wouldThrowHitUseful(d)) {
                rc.throwRat();
                ratnapStart = -1;
                return true;
            }
            // If not useful (or can't throw), fall through and continue scan / panic.
        }

        // 2) "Useful throw scan": rotate 90 degrees over 4 rounds, checking ONE dir per round.
        //    If already facing candidate, evaluate+throw now. If not, turn toward it and evaluate next round.
        //    IMPORTANT: only one turn per round.
        Direction candidate = pickQuarterDirFromFacing(throwScanStep);
        throwScanStep = (throwScanStep + 1) & 3;

        if (rc.getDirection() == candidate) {
            if (actionReady && rc.canThrowRat() && wouldThrowHitUseful(candidate)) {
                rc.throwRat();
                ratnapStart = -1;
                return true;
            }
        } else {
            // Not facing candidate: turn now (if possible) and remember to evaluate next round.
            if (moveReady && rc.canTurn(candidate)) {
                rc.turn(candidate);
                plannedThrowDir = candidate;
                return true;
            }
        }

        // 3) Panic rule: if held > 7 rounds, throw "somewhere" away from our king rat.
        //    Prefer a direction that is as close as possible to opposite-from-king AND has a valid landing lane.
        if (heldRounds > 7 && actionReady && rc.canThrowRat()) {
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

    // ======= SUPPORT: direction stepping =======
    private static Direction rotate90(Direction d) {
        return d.rotateRight().rotateRight();
    }

    private Direction pickQuarterDirFromFacing(int step) throws GameActionException {
        Direction d = rc.getDirection();
        if (d == null || d == Direction.CENTER) d = Direction.NORTH;
        for (int i = 0; i < step; i++) d = rotate90(d);
        return d;
    }

    // ======= SUPPORT: "useful" throw test =======
    // You said: thrown rat moves 2 tiles/turn for 4 turns (so up to 8 tiles),
    // stops early if it hits an obstacle (impassable tile or another rat).
    // Thrown rat requires at least 1 empty/passable/non-occupied space in front to land.
    //
    // This function checks: in the chosen direction, is there at least one empty tile first,
    // and does the ray encounter (in range <=8) a cat, enemy rat, dirt, or wall such that
    // hitting that obstacle is worthwhile.
    //
    // IMPORTANT: implement sensing calls to match your engine API.
    // - rc.canSenseLocation(loc)
    // - rc.senseMapInfo(loc) or rc.sensePassability(loc) etc.
    // - rc.senseRobotAtLocation(loc)
    // If your API differs, adapt the internal checks accordingly.
    private boolean wouldThrowHitUseful(Direction dir) throws GameActionException {
        MapLocation start = rc.getLocation();
        MapLocation first = start.add(dir);

        // must have at least 1 empty passable non-occupied tile in front
        if (!isEmptyPassable(first)) return false;

        // simulate up to 8 tiles along the ray (2 tiles per turn * 4 turns)
        MapLocation cur = start;
        for (int step = 1; step <= 8; step++) {
            cur = cur.add(dir);

            // If out of sense range, we can't be sure; stop early (conservative).
            if (!rc.canSenseLocation(cur)) break;

            // If there's a robot there, it's an obstacle => would hit.
            RobotInfo ri = rc.senseRobotAtLocation(cur);
            if (ri != null) {
                // hitting a cat is great; hitting an enemy baby rat is good; hitting friendly is bad.
                if (ri.getTeam() == Team.NEUTRAL && ri.getType() == UnitType.CAT) return true;
                if (ri.getTeam() == oppTeam && ri.getType() == UnitType.BABY_RAT) return true;
                if (ri.getTeam() == oppTeam && ri.getType() == UnitType.RAT_KING) return true; // if allowed/wanted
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
        return false;
    }

    private boolean isEmptyPassable(MapLocation loc) throws GameActionException {
        if (!rc.canSenseLocation(loc)) return false;
        if (rc.senseRobotAtLocation(loc) != null) return false;
        MapInfo mi = rc.senseMapInfo(loc);
        return mi.isPassable();
    }

    // ======= SUPPORT: panic throw direction opposite king rat =======
    private Direction choosePanicThrowDirOppositeKing() throws GameActionException {
        MapLocation king = findNearestKrat(rc.getLocation()); // you already have this helper
        Direction away = king.directionTo(rc.getLocation());  // direction from king to me (i.e., away)
        if (away == null || away == Direction.CENTER) away = rc.getDirection();

        // Try directions closest to "away" first
        Direction[] prefs = Util.closeDirections(away); // assumes returns array like [away, slight left/right, ...]
        for (Direction d : prefs) {
            if (d == Direction.CENTER) continue;
            MapLocation first = rc.getLocation().add(d);
            if (rc.canSenseLocation(first) && isEmptyPassable(first)) return d;
        }

        // Fallback: any direction with valid first landing tile
        for (Direction d : Direction.allDirections()) {
            if (d == Direction.CENTER) continue;
            MapLocation first = rc.getLocation().add(d);
            if (rc.canSenseLocation(first) && isEmptyPassable(first)) return d;
        }
        return null;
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
            return true;
        }

        // fallback: back or any legal move
        Direction back = targetFacing.opposite();
        if (rc.canMove(back)) {
            rc.move(back);
            return true;
        }

        for (Direction d : Direction.allDirections()) {
            if (rc.canMove(d)) {
                rc.move(d);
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
            mode = Mode.RUN_AWAY_FROM_CAT;
            last_seen_cat = 0;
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

    public int getNewSectorInfo(boolean delete) {
        int sectorId;
        while(!newSectorInfos.isEmpty()) {
            sectorId = newSectorInfos.peek();
            if(!Util.sectorIsMarkedUnexploredGlobally(sectorId)) {
                newSectorInfos.pop();
            } else {
                if(delete) {
                    newSectorInfos.pop();
                    // Not technically needed but added for peace of mind.
                    if(Util.sectorIsMarkedExplored(sectorId)) {
                        Util.markSectorExploredGlobally(sectorId);
                    } else {
                        Util.markSectorCheeseMineGlobally(sectorId);
                    }
                }
                return sectorId;
            }
        }
        return -1;
    }

    public void run() throws GameActionException {
        super.run();

        if(mode == Mode.WAITING_FOR_ASSIGNMENT) {
            runWaitingForAssignmentLogic();
        }
        
        handleUnseenBabyRatDamage();

        tryPickupAdjacentCheese(); // 250 bytecode

        updateNearbyRobots(); // 200 bytecode

        boolean movedWhileAttacking = attackLogic();
        if (movedWhileAttacking) return;

        // If we didn't move, attempt a throw plan if we're carrying
        if (tryThrowCarriedRat()) return;

        // If still waiting for assignment, and its been 5 rounds since last request sent.
        if(mode == Mode.WAITING_FOR_ASSIGNMENT) {
            targetLocation = findNearestKrat(targetLocation);
            nav.goTo(targetLocation, NavigationMode.BUGNAV);
            if(rc.getRoundNum() - lastRequestSentRound > 5) {
                Util.addToIndicatorString("Sending assignment request, prev sent on round " + lastRequestSentRound);
                squeakingComms.sendAssignmentRequest();
                lastRequestSentRound = rc.getRoundNum();
            }
        }
        
        Util.addToIndicatorString("targetLoc: " + targetLocation);
        MapInfo[] nearLocInfos = rc.senseNearbyMapInfos();

        // We don't scan for symmetry on the spawn round cuz its too much bytecode (w/ constructors and initializations and shit).
        boolean scanForSymmetry = rc.getRoundNum() > roundSpawned && !symmetryDetermined;
        updateLocalMap(nearLocInfos, scanForSymmetry);

        for(RobotInfo cat: nearbyCats){
            if(cat == null) {
                break;
            }
            mode = Mode.RUN_AWAY_FROM_CAT;
            last_seen_cat_Location = cat.getLocation();
            last_seen_cat = 0;
        }
        Util.addToIndicatorString(mode.toString());


        if(!rc.isMovementReady()){
            return;
        }

        if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT) {
            mode = Mode.DEPOSITING;
            targetLocation = null;
        }
        if (mode == Mode.MINING) {
            runMiningLogic();
        }

        if (mode == Mode.DEPOSITING) {
            runDepositingLogic();
        }

        if(mode == Mode.RETURNING_WITH_INFO) {
            runReturningWithInfoLogic();

        }
        if(mode == Mode.RUN_AWAY_FROM_CAT){
            Util.addToIndicatorString(mode.toString());
            run_away_from_cat();
        }        

        if(mode == Mode.EXPLORING) {
            runExploringLogic();
        }
    }

    public void updateLocalMap(MapInfo[] nearLocInfos, boolean scanForSymmetry) throws GameActionException {
        bestCheese = null;
        int bestCheeseHeuristic = 0;
        MapInfo mi;
        LocalMapInfo symMapInfo;
        MapLocation mapLoc;
        MapLocation symLoc;
        int sectorId;
        int mapLocIdx;
        int feature;
        int symFeature;
        boolean is_new_info;
        for (int i = 0; i < nearLocInfos.length; i++) {
            mi = nearLocInfos[i];
            mapLoc = mi.getMapLocation();
            mapLocIdx = Util.getMapLocationAsInt(mapLoc);
            sectorId = Util.getSectorIdFromLocation(mapLoc);
            feature = Util.mapInfo2int(mi);

            if(localMapInfos[mapLocIdx] == null) {
                is_new_info = true;
                localMapInfos[mapLocIdx] = new LocalMapInfo(mi, feature, 0);
            } else if(localMapInfos[mapLocIdx].mapInfo == null) {
                localMapInfos[mapLocIdx].mapInfo = mi;
                localMapInfos[mapLocIdx].symInfo = feature;
                is_new_info = true;
            } else {
                localMapInfos[mapLocIdx].mapInfo = mi;
                is_new_info = false;
            }

            // Check for any new symmetry info.
            if(is_new_info && scanForSymmetry) {
                // symLoc = Util.applySymmetry(mapLoc, sym);
                // symFeature = Util.mapInfo2int(mapInfos[symLoc.x][symLoc.y]);
                if(possibleSymmetries[0] != null) {
                    symLoc = Util.applySymmetry(mapLoc, possibleSymmetries[0]);
                    symMapInfo = localMapInfos[Util.getMapLocationAsInt(symLoc)];
                    if(symMapInfo != null) {
                        symFeature = symMapInfo.symInfo;
                        if (symFeature != -1 && feature != symFeature) {
                            // System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                            possibleSymmetries[0] = null;
                            adjustKratTarget();
                            mode = Mode.RETURNING_WITH_INFO;
                        }
                    }
                }
                if(possibleSymmetries[1] != null) {
                    symLoc = Util.applySymmetry(mapLoc, possibleSymmetries[1]);
                    symMapInfo = localMapInfos[Util.getMapLocationAsInt(symLoc)];
                    if(symMapInfo != null) {
                        symFeature = symMapInfo.symInfo;
                        if (symFeature != -1 && feature != symFeature) {
                            // System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                            possibleSymmetries[1] = null;
                            adjustKratTarget();
                            mode = Mode.RETURNING_WITH_INFO;
                        }
                    }
                }
                if(possibleSymmetries[2] != null) {
                    symLoc = Util.applySymmetry(mapLoc, possibleSymmetries[2]);
                    symMapInfo = localMapInfos[Util.getMapLocationAsInt(symLoc)];
                    if(symMapInfo != null) {
                        symFeature = symMapInfo.symInfo;
                        if (symFeature != -1 && feature != symFeature) {
                            // System.out.println("GOT UPDATED SYMMETRY INFO: " + sym.toString() + " is invalid!");
                            possibleSymmetries[2] = null;
                            adjustKratTarget();
                            mode = Mode.RETURNING_WITH_INFO;
                        }
                    }
                }
            }

            if(is_new_info && Util.sectorIsMarkedUnexplored(sectorId)) {
                if(mi.hasCheeseMine()) {
                    newSectorInfos.push(sectorId);
                    Util.markSectorCheeseMine(sectorId);
                } else {
                    // TODO: temporary fix. want this to be 
                    if (sectorId < seenStatuses.length) {
                        int locIdx = Util.getSectorCellIndexFromLocation(mapLoc);
                        seenStatuses[sectorId] |= (1 << locIdx);
                        if(seenStatuses[sectorId] == Constants.SECTOR_FULLY_EXPLORED) {
                            newSectorInfos.push(sectorId);
                            Util.markSectorExplored(sectorId);
                        }
                    }
                }
            }

            // also want to adjust cheese mine if we already see enough friendlies there
            if (mi.hasCheeseMine() && shouldGoCheeseMineVisible(mapLoc)) { //targetCheeseMine == null && 
                Util.addToIndicatorString("FOUND CHEESE MINE AT " + mapLoc);
                targetCheeseMine = mapLoc;
                if (mode == Mode.EXPLORING) {
                    mode = Mode.MINING;
                    pushLocation(targetCheeseMine, LocationType.CHEESE_MINE);
                }
            } else if(mi.hasCheeseMine()) {
                Util.addToIndicatorString("IGNORING CHEESE MINE " + mapLoc);
            }
            if(mi.getCheeseAmount() == 0){
                continue;
            }
            int cheeseHeuristic = mi.getCheeseAmount() / Util.minMovesToReach(myLoc, mapLoc); // Cheese heuristic is cheese amount / moves to reach
            if (cheeseHeuristic > bestCheeseHeuristic || (cheeseHeuristic == bestCheeseHeuristic)) {
                bestCheese = mapLoc;
                bestCheeseHeuristic = cheeseHeuristic;
            }

        }
    }

    public void runWaitingForAssignmentLogic() {
        Message[] incomingSqueaks = rc.readSqueaks(-1);
        for (Message msg : incomingSqueaks) {
            int message = msg.getBytes();
            if(!squeakingComms.verifyMessage(message)) {
                continue;
            }
            message = squeakingComms.removeSqueakCode(message);
            switch(squeakingComms.getSqueakType(message)) {
                case SqueakingComms.ASSIGNMENT_RESPONSE_MESSAGE_TYPE:
                    int[] response = squeakingComms.processAssignmentResponse(message);
                    if(response != null) {
                        BratAssignmentType assignmentType = BratAssignmentType.fromCode(response[0]);
                        int sectorId = response[1];
                        mode = (assignmentType == BratAssignmentType.MINER) ? Mode.MINING : Mode.EXPLORING;
                        if(assignmentType == BratAssignmentType.MINER) {
                            targetLocation = Util.getSectorCenter(sectorId);
                            targetCheeseMine = targetLocation;
                        } else {
                            targetLocation = null;
                        }
                    }
                    break;
            }
        }
    }

    public void runMiningLogic() throws GameActionException {
        // If you can pick up any cheese, do so.
        if (rc.getRawCheese() >= Constants.CHEESE_THRESHOLD_TO_DEPOSIT) {
            mode = Mode.DEPOSITING;
            targetLocation = null;
        }
        else if (bestCheese != null) {
            nav.goTo(bestCheese, NavigationMode.BUGNAV);
            // squeakingComms.pickingUpCheese();
        }
        else if(!shouldGoCheeseMine(Util.getSectorIdFromLocation(targetCheeseMine))) {
            Util.addToIndicatorString("SHOULD LEAVE CHEESE MINE, SOMEONE ELSE TOOK OVER");
            MapLocation closestNewTarget = null;
            int closestNewTargetDist = Integer.MAX_VALUE;
            for(int i = 0; i < ignoringCheeseMines.length; i++) {
                if(Util.sectorIsMarkedCheeseMine(i) && shouldGoCheeseMine(i)) {
                    if(ignoringCheeseMines[i] < closestNewTargetDist) {
                        closestNewTargetDist = ignoringCheeseMines[i];
                        closestNewTarget = Util.getSectorCenter(i);
                    }
                }
            }
            if(closestNewTarget == null) {
                mode = Mode.EXPLORING;
                popLocation();
                return;
            } else {
                targetCheeseMine = closestNewTarget;
            }
        }
        else {
            myLoc = rc.getLocation();
            if (myLoc.equals(targetCheeseMine)) {
                if (rc.canTurn()) {
                    if(Util.isCardinalDirection(rc.getDirection())) {
                        rc.turn(rc.getDirection().rotateRight());
                    } else {
                        rc.turn(rc.getDirection().rotateRight().rotateRight());
                    }
                }
            } else {
                nav.goTo(targetCheeseMine, NavigationMode.BUGNAV);
            }
        }
    }
    
     public void adjustKratTarget() throws GameActionException {
        if (targetLocationType == LocationType.FRIENDLY_KRAT) {
            targetLocation = findNearestKrat(targetLocation);
        } else {
            pushLocation(findNearestKrat(targetLocation), LocationType.FRIENDLY_KRAT);
            targetLocationType = LocationType.FRIENDLY_KRAT;
        }
    }

    public void runDepositingLogic() throws GameActionException {
        adjustKratTarget();
        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        if (rc.canTransferCheese(targetLocation, rc.getRawCheese())) {
            rc.transferCheese(targetLocation, rc.getRawCheese());
            mode = Mode.EXPLORING;
            popLocation();

            // TODO: should this be here?
            if(targetLocationType == LocationType.CHEESE_MINE) {
                mode = Mode.MINING;
            }
            // targetLocation = null; // should we set it back to the old cheese mine location?
        }
    }
    
    public void runReturningWithInfoLogic() throws GameActionException {
        // If returning with symmetry info but that info is already known, switch back to exploring
        boolean newSymmetryInfo = Util.weHaveNewSymmetryInfo();
        int newSectorInfoIdx = getNewSectorInfo(false);
        if(!newSymmetryInfo && newSectorInfoIdx == -1) {
            mode = Mode.EXPLORING;
            popLocation();
            if(targetLocationType == LocationType.CHEESE_MINE) {
                mode = Mode.MINING;
            }
            Util.addToIndicatorString("NO NEW SYM INFO " + targetLocation + ", " + targetLocationType + ", " + mode);
        } else {
            targetLocation = findNearestKrat(targetLocation);
            Util.addToIndicatorString("RET TGT: " + targetLocation.toString());
            this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
            if(rc.getLocation().distanceSquaredTo(targetLocation) <= GameConstants.SQUEAK_RADIUS_SQUARED){
                if(newSymmetryInfo) {
                    squeakingComms.sendSymmetryInfo(possibleSymmetries);
                    Util.addToIndicatorString("Sent Sym Info, Tloc idx: " + targetPointer);
                } else {
                    int newSectorInfoIdx1 = getNewSectorInfo(true);
                    int newSectorInfoIdx2 = getNewSectorInfo(true);
                    squeakingComms.sendSectorExplorationInfo(newSectorInfoIdx1, newSectorInfoIdx2);                        
                }

                // Indicates that we're done sending symmetry info / sector info
                if(getNewSectorInfo(false) == -1) {
                    mode = Mode.EXPLORING;
                    popLocation();
                    if(targetLocationType == LocationType.CHEESE_MINE) {
                        mode = Mode.MINING;
                    }
                }

            }
        }
    }
    
    public void runExploringLogic() throws GameActionException {
        final int now = rc.getRoundNum();

        // -----------------------------------------
        // 0) If we are detouring to patrol a mine, finish that first.
        // -----------------------------------------
        if (detouringToMine && detourMineSector >= 0) {
            MapLocation mineCenter = Util.getSectorCenter(detourMineSector);

            // If we can see the center, we consider the mine "checked".
            if (rc.canSenseLocation(mineCenter)) {
                noteLocalMineChecked(detourMineSector, now);

                RobotInfo centerRobot = rc.senseRobotAtLocation(mineCenter);
                boolean claimedByFriendly = (centerRobot != null && centerRobot.team == myTeam && centerRobot.getID() != rc.getID());

                // We only need to "check"; if someone else is there, or we've arrived/seen it,
                // resume exploration.
                if (claimedByFriendly || rc.getLocation().equals(mineCenter)) {
                    detouringToMine = false;
                    detourMineSector = -1;
                    // Resume previous exploration target if still relevant.
                    targetLocation = resumeExploreTarget;
                    resumeExploreTarget = null;
                    resumeExploreSector = -1;
                    // Small commitment so we don't immediately thrash.
                    exploreCommitUntilRound = now + 20;
                }
            }

            if (detouringToMine) {
                targetLocation = mineCenter;
                this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
                return;
            }
        }

        // TODO: should all of this be commented in?
        // Check if we're done exploring whatever we were exploring.
        // TODO: Give up on sector exploration after some number of rounds (sector might be unreachable).
        int sectorToExplore = (targetLocation == null) ? -1 : Util.getSectorIdFromLocation(targetLocation);
        Util.addToIndicatorString("Sector at beginning: " + sectorToExplore);
        if(sectorToExplore != -1 && !Util.sectorIsMarkedUnexplored(sectorToExplore)){
            if(Util.sectorIsMarkedUnexploredGlobally(sectorToExplore)) { // Need to return new info to krat.
                Util.addToIndicatorString("Returning with new sector info");
                sectorToExplore = -1;
                mode = Mode.RETURNING_WITH_INFO;
                adjustKratTarget();
                return;
            }
            sectorToExplore = -1;
        }

        // -----------------------------------------
        // 1) Decide whether to replan exploration target.
        // We keep targets for a while (commitment), but allow event-driven replans.
        // -----------------------------------------
        boolean needNewSector = (sectorToExplore == -1);
        if (!needNewSector && now >= exploreCommitUntilRound) {
            needNewSector = true;
        }

        // If we are exploring and either have no target or our commitment expired, pick a new target.
        if (needNewSector) {
            if (now == roundSpawned) {
                // On spawn, do something cheap to avoid stalling.
                sectorToExplore = rng.nextInt(numSectors);
            } else {
                int[] guided = sharedComms.readGuidanceFrontierSectors();
                sectorToExplore = chooseExploreSectorWithLocalSpread(guided);
                if (sectorToExplore == -1) sectorToExplore = Util.getRandomUnexploredSector();
                if (sectorToExplore == -1) {
                    Util.addToIndicatorString("ALL SECTORS EXPLORED");
                    return;
                }
            }
            // Commit to the new sector for a bit.
            exploreCommitUntilRound = now + 40;
        } else {
            // Conflict-based adjustment: if a visible friendly is clearly closer to our target,
            // and we haven't adjusted recently, pick an alternate candidate.
            if (now - lastExploreAdjustRound >= 12 && friendlies > 1 && targetLocation != null) {
                if (isLocalExploreConflict(targetLocation)) {
                    int[] guided = sharedComms.readGuidanceFrontierSectors();
                    int alt = chooseExploreSectorWithLocalSpread(guided);
                    if (alt != -1 && alt != sectorToExplore) {
                        sectorToExplore = alt;
                        exploreCommitUntilRound = now + 40;
                        lastExploreAdjustRound = now;
                    }
                }
            }
        }

        // -----------------------------------------
        // 2) Before committing to a far exploration target, consider a mine patrol detour.
        // This is local: we only take detours that are cheap relative to current plan.
        // -----------------------------------------
        if (!detouringToMine && now > roundSpawned && sectorToExplore >= 0) {
            // Choose the actual exploration cell within the sector first.
            targetLocation = Util.getUnexploredCellInSector(sectorToExplore, targetLocation);
            // If target is far, see if there is a stale mine nearby that is a cheap detour.
            if (targetLocation != null) {
                maybeStartMineDetour(targetLocation, sectorToExplore, now);
                if (detouringToMine) {
                    // Detour started; navigation handled next turn by detour block.
                    return;
                }
            }
        }

        // Normal target selection when not detouring.
        if (now == roundSpawned) {
            targetLocation = Util.getSectorCenter(sectorToExplore);
        } else if (targetLocation == null) {
            targetLocation = Util.getSectorCenter(sectorToExplore);
        }

        // Setup scan
        if(targetLocation == null) {
            Util.logError("HOW IS IT STILL NULL?? " + sectorToExplore);
        }

    // if (targetLocation == null || mode == Mode.EXPLORING && rc.canSenseLocation(targetLocation)) {
    //     targetLocation = getRandomLocation();
    // }

        this.nav.goTo(targetLocation, NavigationMode.BUGNAV);
        Util.addToIndicatorString(targetLocation.toString());

        if(rc.canTurn()) {
            // Look around while moving.
            Direction leftDir = rc.getDirection().rotateLeft().rotateLeft();
            Direction rightDir = rc.getDirection().rotateRight().rotateRight();
            if(lastRoundDirectionSeen[leftDir.ordinal()] < lastRoundDirectionSeen[rightDir.ordinal()]) {
                rc.turn(leftDir);
            } else {
                rc.turn(rightDir);
            }
        }
        lastRoundDirectionSeen[rc.getDirection().ordinal()] = rc.getRoundNum();

        Util.logBytecode("Done");
    }

    /**
     * Pick an unexplored sector, using (optional) Krat guidance as candidates, but breaking ties
     * locally to avoid clustering with nearby friendlies.
     *
     * Heuristic (cheap): among a small candidate set, choose the sector whose center is farthest
     * (max-min distance) from visible friendly units (excluding self).
     */
    private int chooseExploreSectorWithLocalSpread(int[] guided) throws GameActionException {
        // Build a small candidate set: guided sectors plus a few random unexplored sectors.
        final int EXTRA_RANDOM = 4;
        int[] candidates = new int[guided.length + EXTRA_RANDOM];
        int candCount = 0;

        // 1) Add guided sectors first.
        for (int i = 0; i < guided.length; i++) {
            int s = guided[i];
            if (s < 0) continue;
            // Only consider sectors that are still unexplored locally.
            if (!Util.sectorIsMarkedUnexplored(s)) continue;
            boolean dup = false;
            for (int j = 0; j < candCount; j++) {
                if (candidates[j] == s) { dup = true; break; }
            }
            if (!dup) candidates[candCount++] = s;
        }

        // 2) Add a few random unexplored sectors as fallbacks.
        for (int t = 0; t < EXTRA_RANDOM; t++) {
            int s = Util.getRandomUnexploredSector();
            if (s < 0) break;
            boolean dup = false;
            for (int j = 0; j < candCount; j++) {
                if (candidates[j] == s) { dup = true; break; }
            }
            if (!dup) candidates[candCount++] = s;
        }

        if (candCount == 0) return -1;

        // If no visible friendlies (besides self), just take the first candidate.
        if (friendlies <= 1) return candidates[0];

        int bestSector = candidates[0];
        int bestScore = -1;

        for (int i = 0; i < candCount; i++) {
            int s = candidates[i];
            MapLocation center = Util.getSectorCenter(s);
            int minDistSq = Integer.MAX_VALUE;

            // Maximize distance from the closest visible friendly (exclude self).
            for (int k = 0; k < friendlies; k++) {
                RobotInfo ri = nearbyFriendlies[k];
                if (ri == null) break;
                if (ri.getID() == rc.getID()) continue;
                int d = center.distanceSquaredTo(ri.getLocation());
                if (d < minDistSq) minDistSq = d;
            }

            if (minDistSq > bestScore) {
                bestScore = minDistSq;
                bestSector = s;
            }
        }

        return bestSector;
    }

    // -----------------------------------------
    // Local planner helpers (bytecode-light)
    // -----------------------------------------

    private void noteLocalMineChecked(int mineSector, int now) {
        // Update an 8-entry linear cache; overwrite oldest.
        int oldestIdx = 0;
        int oldestRound = localMineLastCheckedRound[0];
        for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
            if (localMineSectors[i] == mineSector) {
                localMineLastCheckedRound[i] = now;
                return;
            }
            int r = localMineLastCheckedRound[i];
            if (r < oldestRound) {
                oldestRound = r;
                oldestIdx = i;
            }
        }
        localMineSectors[oldestIdx] = mineSector;
        localMineLastCheckedRound[oldestIdx] = now;
    }

    private int localMineAge(int mineSector, int now) {
        for (int i = 0; i < LOCAL_MINE_CACHE; i++) {
            if (localMineSectors[i] == mineSector) {
                return now - localMineLastCheckedRound[i];
            }
        }
        // Unknown mines are treated as very stale.
        return 9999;
    }

    private boolean isLocalExploreConflict(MapLocation target) {
        // Cheap heuristic: if any visible friendly is closer to our target than we are,
        // treat it as a potential conflict.
        int myDist = Util.minMovesToReach(rc.getLocation(), target);
        for (int i = 0; i < friendlies; i++) {
            RobotInfo ri = nearbyFriendlies[i];
            if (ri == null) break;
            if (ri.getID() == rc.getID()) continue;
            int d = Util.minMovesToReach(ri.getLocation(), target);
            if (d + 1 < myDist) return true;
        }
        return false;
    }

    private void maybeStartMineDetour(MapLocation exploreTarget, int exploreSector, int now) throws GameActionException {
        // Only consider detours when the exploration target is far enough to justify.
        
        
        int baseDist = Util.minMovesToReach(rc.getLocation(), exploreTarget);
        if (baseDist < Constants.FAR_TARGET_MIN_MOVES) return;

        int[] mineCandidates = sharedComms.readGuidanceMinePatrolSectors();
        if (mineCandidates == null || mineCandidates.length == 0) return;

        int bestMine = -1;
        int bestScore = -999999;

        for (int i = 0; i < mineCandidates.length; i++) {
            int mineSector = mineCandidates[i];
            // Guidance slots may be empty (-1) or contain stale/invalid values; ignore safely.
            if (mineSector < 0 || mineSector >= numSectors) continue;
            if (!Util.sectorIsMarkedCheeseMine(mineSector)) continue;

            MapLocation mineCenter = Util.getSectorCenter(mineSector);
            int dToMine = Util.minMovesToReach(rc.getLocation(), mineCenter);
            if (dToMine > Constants.MAX_MINE_MOVES) continue;

            int age = localMineAge(mineSector, now);
            if (age < Constants.MIN_MINE_AGE) continue;

            // Detour cost approximation.
            int mineToExplore = Util.minMovesToReach(mineCenter, exploreTarget);
            int detourExtra = dToMine + mineToExplore - baseDist;
            if (detourExtra > Constants.MAX_DETOUR_EXTRA) continue;

            // If we can sense center and it is already claimed by a friendly, skip.
            if (rc.canSenseLocation(mineCenter)) {
                RobotInfo centerRobot = rc.senseRobotAtLocation(mineCenter);
                if (centerRobot != null && centerRobot.team == myTeam && centerRobot.getID() != rc.getID()) {
                    continue;
                }
            }

            // Score: prefer older mines and cheaper detours.
            int score = age * Constants.MINE_AGE_MULTIPLIER - detourExtra * Constants.DETOUR_MULTIPLIER - dToMine * Constants.MINE_DISTANCE_MULTIPLIER;
            if (score > bestScore) {
                bestScore = score;
                bestMine = mineSector;
            }
        }

        if (bestMine != -1) {
            detouringToMine = true;
            detourMineSector = bestMine;
            resumeExploreTarget = exploreTarget;
            resumeExploreSector = exploreSector;
        }
    }
    
    public void updateNearbyRobots() {
        nearbyRobots = rc.senseNearbyRobots();
        friendlies = 0;
        enemies = 0;
        cats = 0;
        friendlyKratNearby = false;
        enemyKratNearby = false;
        for (RobotInfo ri : nearbyRobots) {
            if (ri.getTeam() == Team.NEUTRAL) {
                nearbyCats[cats] = ri;
                cats += 1;
            } else if (ri.getTeam() == myTeam) {
                if (ri.type == UnitType.RAT_KING) {
                    friendlyKratNearby = true;
                }
                nearbyFriendlies[friendlies] = ri;
                friendlies += 1;
            } else {
                if (ri.type == UnitType.RAT_KING) {
                    enemyKratNearby = true;
                }
                nearbyEnemies[enemies] = ri;
                enemies += 1;
            }
        }
        nearbyCats[cats] = null;
        nearbyFriendlies[friendlies] = null;
        nearbyEnemies[enemies] = null;
    }

    public boolean shouldGoCheeseMineVisible(MapLocation cheesemine) throws GameActionException {
        RobotInfo centerRobot = rc.senseRobotAtLocation(cheesemine);
        int sectorId = Util.getSectorIdFromLocation(cheesemine);
        if (centerRobot != null && centerRobot.team == myTeam && centerRobot.getID() != rc.getID()) {
            ignoringCheeseMines[sectorId] = rc.getRoundNum();
            return false;
        } else if (centerRobot != null && centerRobot.team == Team.NEUTRAL) { // cat!
            ignoringCheeseMines[sectorId] = rc.getRoundNum();
            return false;
        } else if (centerRobot != null && centerRobot.team == oppTeam) {
            ignoringCheeseMines[sectorId] = 0;
            return true;
        }

        return shouldGoCheeseMine(sectorId);
    }
    
    public boolean shouldGoCheeseMine(int sectorId) throws GameActionException {
        if(ignoringCheeseMines[sectorId] == 0 || (rc.getRoundNum() - ignoringCheeseMines[sectorId] >= Constants.NUM_ROUNDS_TO_IGNORE_CHEESE_MINE)){
            return true;
        }
        return false;
    }
    
    public void pushLocation(MapLocation newTarget, LocationType type) {
        // this makes the current target be the top of the stack and makes the arguments the new target
        targetPointer = (targetPointer+1)%10;
        targetLocations[targetPointer] = targetLocation;
        targetLocTypes[targetPointer] = targetLocationType;
        targetLocation = newTarget;
        targetLocationType = type;
    }

    public void popLocation() {
        // this makes the new target be the top element of the stack
        targetLocation = targetLocations[targetPointer];
        if (targetLocations[targetPointer] == null) {
            targetLocation = getRandomLocation();
            targetLocationType = LocationType.EXPLORE;
        } else {
            targetLocationType = targetLocTypes[targetPointer];
        }
        targetPointer = (targetPointer-1)%10;
    }

    public MapLocation getRandomLocation() {
        return new MapLocation(rng.nextInt((mapWidth/Constants.SECTOR_WIDTH) * Constants.SECTOR_WIDTH), rng.nextInt((mapHeight/Constants.SECTOR_HEIGHT) * Constants.SECTOR_HEIGHT));
    }

    public boolean kratNeedsCheese() {
        if (rc.getGlobalCheese() < 2*(2000-rc.getRoundNum())/4) {
            // can krat survive 1/4 of the remaining game as is
            return true;
        } else {
            return false;
        }
    }

    public int[] numHitsToDie(boolean isOurTeam) {
        // true if it's us
        RobotInfo[] visibleTeam;
        int[] hits = new int[10];
        if (isOurTeam) {
            hits[(rc.getHealth()-1)/10] += 1;
            visibleTeam = nearbyFriendlies;
        } else {
            visibleTeam = nearbyEnemies;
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
        if (enemies <= 0) {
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

        int friens = friendlies+1;
        int ens = enemies;

        while(true) {
            if (friens <= 0) {
                return true;
            } else if (enemies <= 0) {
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
                enemies -= cE[kE];
                if (enemies <= 0) {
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
        if (rc.senseNearbyRobots(8,oppTeam).length == 0) {
            return false;
        }
        if (friendlyKratNearby) {// || rc.getHealth() <= 10) {
            return true;
        } else if (enemyKratNearby) {
            if (rc.getRawCheese() >= 30 || !kratNeedsCheese()) {
                return true;
            }
        } else if ((rc.getRawCheese() >= 30 || !kratNeedsCheese()) && inLosingFight()) {
            return true;
        }

        return false;

    }
}
